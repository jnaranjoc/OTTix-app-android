package com.ottix.app.feature.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.favoriteMutationErrorMessage
import com.ottix.app.domain.model.VideoGuide
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface VideoGuideUiState {
    data object Loading : VideoGuideUiState
    data class Error(val message: String) : VideoGuideUiState
    data object Empty : VideoGuideUiState
    data class Content(
        val selectedDate: String,
        val channels: List<VideoGuideChannelUi>,
        val focusedChannelId: String?,
        val selectedChannelId: String?,
        val nowMs: Long,
        val favoriteChannelIds: Set<String>,
    ) : VideoGuideUiState
}

class VideoGuideViewModel(
    private val tenantRepository: TenantRepository,
    private val userLibraryRepository: UserLibraryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<VideoGuideUiState>(VideoGuideUiState.Loading)
    val state: StateFlow<VideoGuideUiState> = _state.asStateFlow()

    private val _playbackState = MutableStateFlow(OttPlaybackState.IDLE)
    val playbackState: StateFlow<OttPlaybackState> = _playbackState.asStateFlow()

    private val _favoriteUserMessage = MutableStateFlow<String?>(null)
    val favoriteUserMessage: StateFlow<String?> = _favoriteUserMessage.asStateFlow()

    fun consumeFavoriteUserMessage() {
        _favoriteUserMessage.value = null
    }

    fun onGuidePlaybackState(state: OttPlaybackState) {
        _playbackState.value = state
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private var selectedDate: String = dateFormat.format(Date())
    private var tickJob: Job? = null

    fun load() {
        loadForDate(selectedDate)
    }

    fun loadForDayOffset(offset: Int) {
        val c = Calendar.getInstance().apply { time = parseDate(selectedDate) }
        c.add(Calendar.DAY_OF_MONTH, offset)
        selectedDate = dateFormat.format(c.time)
        loadForDate(selectedDate)
    }

    /** Solo mueve el foco del carrusel: actualiza preview superior, no abre reproductor. */
    fun onChannelFocused(channelId: String) {
        val content = _state.value as? VideoGuideUiState.Content ?: return
        if (content.focusedChannelId == channelId) return
        _state.value = content.copy(focusedChannelId = channelId)
    }

    /**
     * Último canal confirmado para reproducción (tap en Reproducir, Enter en tarjeta, etc.).
     * No cambia el foco del carrusel; sirve para un acento visual opcional “última reproducción”.
     */
    fun onPlaybackConfirmed(channelId: String) {
        val content = _state.value as? VideoGuideUiState.Content ?: return
        _state.value = content.copy(selectedChannelId = channelId)
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            val content = _state.value as? VideoGuideUiState.Content ?: return@launch
            val slug = tenantRepository.getActiveTenantSlug() ?: return@launch
            val nowFavorite = !content.favoriteChannelIds.contains(channelId)
            val nextIds = content.favoriteChannelIds.toMutableSet().apply {
                if (nowFavorite) add(channelId) else remove(channelId)
            }
            _state.value = content.copy(favoriteChannelIds = nextIds)
            val result = userLibraryRepository.setFavorite(channelId, slug, nowFavorite)
            if (result.isFailure) {
                _state.value = content
                _favoriteUserMessage.value = favoriteMutationErrorMessage(result.exceptionOrNull())
                return@launch
            }
            val ids = runCatching { userLibraryRepository.getFavoriteChannelIds(slug) }.getOrDefault(emptyList())
            val latest = _state.value as? VideoGuideUiState.Content ?: return@launch
            _state.value = latest.copy(favoriteChannelIds = ids.toSet())
        }
    }

    private fun loadForDate(date: String) {
        viewModelScope.launch {
            tickJob?.cancel()
            _playbackState.value = OttPlaybackState.IDLE
            _state.value = VideoGuideUiState.Loading
            val next = runCatching {
                val slug = tenantRepository.getActiveTenantSlug()
                    ?: error("No hay tenant activo. Vuelve a seleccionar un tenant.")
                val guide = tenantRepository.getTenantEpgByDate(slug, date)
                val favoriteIds =
                    runCatching { userLibraryRepository.getFavoriteChannelIds(slug) }.getOrDefault(emptyList()).toSet()
                toContentState(date, guide, favoriteIds)
            }.getOrElse { e ->
                VideoGuideUiState.Error(e.message ?: "Error cargando Guía Video")
            }
            _state.value = next
            if (_state.value is VideoGuideUiState.Content) {
                startNowTicker()
            }
        }
    }

    private fun startNowTicker() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                val c = _state.value as? VideoGuideUiState.Content ?: return@launch
                val now = System.currentTimeMillis()
                _state.value = c.withNow(now)
            }
        }
    }

    private fun toContentState(date: String, guide: VideoGuide, favoriteChannelIds: Set<String>): VideoGuideUiState {
        val nowMs = System.currentTimeMillis()
        val channels = guide.channels
            .map { it.toUi(nowMs) }
            .sortedBy { it.name }
        if (channels.isEmpty()) return VideoGuideUiState.Empty
        val firstId = channels.first().id
        return VideoGuideUiState.Content(
            selectedDate = date,
            channels = channels,
            focusedChannelId = firstId,
            selectedChannelId = null,
            nowMs = nowMs,
            favoriteChannelIds = favoriteChannelIds,
        )
    }

    private fun VideoGuideUiState.Content.withNow(nowMs: Long): VideoGuideUiState.Content {
        val chs = channels.map { ch ->
            ch.copy(
                currentProgramme = VideoGuideLogic.resolveCurrentProgramme(ch.programmes, nowMs),
                nextProgramme = VideoGuideLogic.resolveNextProgramme(ch.programmes, nowMs),
            )
        }
        return copy(nowMs = nowMs, channels = chs)
    }

    private fun parseDate(value: String): Date = runCatching { dateFormat.parse(value) }.getOrNull() ?: Date()

    override fun onCleared() {
        tickJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(
            tenantRepository: TenantRepository,
            userLibraryRepository: UserLibraryRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    VideoGuideViewModel(tenantRepository, userLibraryRepository) as T
            }
    }
}
