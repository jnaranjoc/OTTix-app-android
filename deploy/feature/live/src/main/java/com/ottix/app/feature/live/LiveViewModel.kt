package com.ottix.app.feature.live

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.common.favoriteMutationErrorMessage
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.EpgEntry
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LiveUi(
    val channels: List<Channel>,
    val focusedChannelId: String,
    val playbackChannelId: String?,
    val epgByChannelId: Map<String, EpgEntry>,
    val categoryOptions: List<String>,
    val favoriteChannelIds: Set<String>,
) {
    fun focused(channels: List<Channel> = this.channels): Channel? =
        channels.firstOrNull { it.id == focusedChannelId }

    fun playback(channels: List<Channel> = this.channels): Channel? =
        playbackChannelId?.let { id -> channels.firstOrNull { it.id == id } }
}

class LiveViewModel(
    private val tenantRepository: TenantRepository,
    private val userLibraryRepository: UserLibraryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<LiveUi>>(UiState.Loading)
    val state: StateFlow<UiState<LiveUi>> = _state.asStateFlow()

    private val _selectedChannel = MutableStateFlow<Channel?>(null)
    val selectedChannel: StateFlow<Channel?> = _selectedChannel.asStateFlow()

    private val _openPlayerEvent = MutableSharedFlow<Channel>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val openPlayerEvent: SharedFlow<Channel> = _openPlayerEvent.asSharedFlow()

    private val _playbackState = MutableStateFlow(OttPlaybackState.IDLE)
    val playbackState: StateFlow<OttPlaybackState> = _playbackState.asStateFlow()

    private val _favoriteUserMessage = MutableStateFlow<String?>(null)
    val favoriteUserMessage: StateFlow<String?> = _favoriteUserMessage.asStateFlow()

    fun consumeFavoriteUserMessage() {
        _favoriteUserMessage.value = null
    }

    fun onPlayerPlaybackState(state: OttPlaybackState) {
        _playbackState.value = state
    }

    fun load(initialChannelId: String) {
        viewModelScope.launch {
            _playbackState.value = OttPlaybackState.IDLE
            _state.value = UiState.Loading
            _state.value = runCatching {
                val slug = tenantRepository.getActiveTenantSlug()
                    ?: error("No hay tenant activo. Vuelve a seleccionar un tenant.")
                val bundle = tenantRepository.getTenantBySlug(slug)
                val channels = bundle.channels
                val first = channels.firstOrNull()
                    ?: error("No hay canales disponibles.")
                val match = if (initialChannelId.isNotBlank()) {
                    channels.resolveChannelFromBannerKey(initialChannelId)
                } else {
                    null
                }
                val startFocus = match?.id ?: first.id
                // Solo marcar reproducción si el enlace del banner coincide con un canal real;
                // antes se caía al primero del catálogo y parecía «no abre Teleamazonas».
                val startPlayback = if (initialChannelId.isNotBlank()) {
                    match?.id
                } else {
                    null
                }
                if (startPlayback != null) {
                    channels.firstOrNull { it.id == startPlayback }?.let { ch ->
                        runCatching { userLibraryRepository.addRecent(ch.id, slug) }
                    }
                }
                val categoryOptions = buildCategoryOptions(bundle.tenant.categories, channels)
                val favoriteIds =
                    runCatching { userLibraryRepository.getFavoriteChannelIds(slug) }.getOrDefault(emptyList()).toSet()
                LiveUi(
                    channels = channels,
                    focusedChannelId = startFocus,
                    playbackChannelId = startPlayback,
                    epgByChannelId = bundle.epgByChannelId,
                    categoryOptions = categoryOptions,
                    favoriteChannelIds = favoriteIds,
                )
            }.fold(
                onSuccess = { data ->
                    val ch = data.focused() ?: data.channels.firstOrNull()
                    _selectedChannel.value = ch
                    if (ch != null) {
                        Log.d("DEBUG", "SELECTED: ${ch.id}")
                    }
                    UiState.Success(data)
                },
                onFailure = { e ->
                    UiState.Error(e.message ?: "Error cargando Live")
                },
            )
        }
    }

    /**
     * Única vía para cambiar selección (header + fila). Sin navegación ni reproducción.
     */
    fun selectChannel(channel: Channel) {
        val current = _state.value as? UiState.Success<LiveUi> ?: return
        if (current.data.channels.none { it.id == channel.id }) return
        if (_selectedChannel.value?.id == channel.id) return
        _selectedChannel.value = channel
        _state.value = UiState.Success(current.data.copy(focusedChannelId = channel.id))
        Log.d("DEBUG", "SELECTED: ${channel.id}")
    }

    /**
     * Tap en fila: primer tap selecciona; segundo tap sobre el mismo canal abre player (vía [openPlayerEvent]).
     */
    fun onChannelClicked(channel: Channel) {
        Log.d("DEBUG", "CLICK canal: ${channel.id}")
        val sel = _selectedChannel.value
        if (sel?.id != channel.id) {
            selectChannel(channel)
            return
        }
        openPlayerForChannel(channel)
    }

    /** Botón hero «Ver canal»: solo emite apertura de player (misma vía que segundo tap). */
    fun onWatchChannelButtonClicked() {
        val ch = _selectedChannel.value ?: return
        Log.d("DEBUG", "CLICK canal: ${ch.id}")
        openPlayerForChannel(ch)
    }

    /**
     * TV / teclado: mover foco a otra fila = seleccionar ese canal (sin abrir player).
     */
    fun onChannelFocused(channel: Channel) {
        selectChannel(channel)
    }

    /**
     * TV / teclado: Enter en fila enfocada = mismo contrato que tap (seleccionar o abrir si ya estaba seleccionado).
     */
    fun onChannelRowActivate(channel: Channel) {
        onChannelClicked(channel)
    }

    private fun openPlayerForChannel(channel: Channel) {
        if (channel.streamUrl.isBlank()) return
        viewModelScope.launch {
            Log.d("DEBUG", "NAVIGATE PLAYER")
            _openPlayerEvent.emit(channel)
            confirmPlaybackById(channel.id)
        }
    }

    fun syncSelectionToFilteredChannels(filteredChannels: List<Channel>) {
        if (filteredChannels.isEmpty()) return
        val sel = _selectedChannel.value
        if (sel == null || filteredChannels.none { it.id == sel.id }) {
            selectChannel(filteredChannels.first())
        }
    }

    private fun confirmPlaybackById(channelId: String) {
        val current = _state.value as? UiState.Success<LiveUi> ?: return
        val data = current.data
        val ch = data.channels.firstOrNull { it.id == channelId } ?: return
        if (ch.streamUrl.isBlank()) return
        viewModelScope.launch {
            val slug = tenantRepository.getActiveTenantSlug() ?: return@launch
            runCatching { userLibraryRepository.addRecent(ch.id, slug) }
        }
        _state.value = UiState.Success(
            data.copy(
                focusedChannelId = ch.id,
                playbackChannelId = ch.id,
            ),
        )
        _selectedChannel.value = ch
    }

    fun filterByCategory(category: String): List<Channel> {
        val data = (state.value as? UiState.Success)?.data ?: return emptyList()
        if (category == "ALL") return data.channels
        return data.channels.filter { it.category == category }
    }

    fun searchLocal(query: String): List<Channel> {
        val data = (state.value as? UiState.Success)?.data ?: return emptyList()
        if (query.isBlank()) return data.channels
        return data.channels.filter { it.name.contains(query, ignoreCase = true) }
    }

    fun epgLineFor(channelId: String): String? {
        val data = (state.value as? UiState.Success)?.data ?: return null
        val e = data.epgByChannelId[channelId] ?: return null
        return buildString {
            e.currentProgram?.let { append("Ahora: $it") }
            e.nextProgram?.let {
                if (isNotEmpty()) append(" · ")
                append("Siguiente: $it")
            }
        }.ifBlank { null }
    }

    fun epgEntryFor(channelId: String): EpgEntry? {
        val data = (state.value as? UiState.Success)?.data ?: return null
        return data.epgByChannelId[channelId]
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            val slug = tenantRepository.getActiveTenantSlug() ?: return@launch
            val data = (_state.value as? UiState.Success<LiveUi>)?.data ?: return@launch
            val nowFavorite = !data.favoriteChannelIds.contains(channelId)
            val nextIds = data.favoriteChannelIds.toMutableSet().apply {
                if (nowFavorite) add(channelId) else remove(channelId)
            }
            _state.value = UiState.Success(data.copy(favoriteChannelIds = nextIds))
            val result = userLibraryRepository.setFavorite(channelId, slug, nowFavorite)
            if (result.isFailure) {
                _state.value = UiState.Success(data)
                _favoriteUserMessage.value = favoriteMutationErrorMessage(result.exceptionOrNull())
                return@launch
            }
            val ids = runCatching { userLibraryRepository.getFavoriteChannelIds(slug) }.getOrDefault(emptyList())
            val current = _state.value as? UiState.Success<LiveUi> ?: return@launch
            _state.value = UiState.Success(current.data.copy(favoriteChannelIds = ids.toSet()))
        }
    }

    private fun refreshFavoriteChannelIds() {
        viewModelScope.launch {
            val current = _state.value as? UiState.Success<LiveUi> ?: return@launch
            val slug = tenantRepository.getActiveTenantSlug() ?: return@launch
            val ids = runCatching { userLibraryRepository.getFavoriteChannelIds(slug) }.getOrDefault(emptyList())
            _state.value = UiState.Success(current.data.copy(favoriteChannelIds = ids.toSet()))
        }
    }

    companion object {
        fun buildCategoryOptions(tenantCategories: List<String>, channels: List<Channel>): List<String> {
            val set = linkedSetOf<String>()
            set.add("ALL")
            tenantCategories.map { it.trim() }.filter { it.isNotEmpty() }.forEach { set.add(it) }
            channels.mapNotNull { it.category?.trim()?.takeIf { c -> c.isNotEmpty() } }
                .sorted()
                .forEach { set.add(it) }
            return set.toList()
        }

        fun factory(tenantRepository: TenantRepository, userLibraryRepository: UserLibraryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    LiveViewModel(tenantRepository, userLibraryRepository) as T
            }
    }
}
