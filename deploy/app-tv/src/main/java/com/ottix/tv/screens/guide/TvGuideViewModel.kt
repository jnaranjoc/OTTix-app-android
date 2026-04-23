package com.ottix.tv.screens.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.model.VideoGuideChannel
import com.ottix.tv.BuildConfig
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

sealed class TvGuideUiState {
    data object Loading : TvGuideUiState()
    data class Error(val message: String) : TvGuideUiState()
    data class Content(
        val isoDate: String,
        val channels: List<VideoGuideChannel>,
        val nowMs: Long,
        val favoriteChannelIds: Set<String>,
        val isAuthenticated: Boolean,
    ) : TvGuideUiState()
}

class TvGuideViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvGuideUiState>(TvGuideUiState.Loading)
    val state: StateFlow<TvGuideUiState> = _state.asStateFlow()

    private var currentIso: String = todayIso()

    fun loadInitial() {
        loadForDate(currentIso)
    }

    fun shiftDay(delta: Int) {
        currentIso = shiftIsoDate(currentIso, delta)
        loadForDate(currentIso)
    }

    fun retry() {
        loadForDate(currentIso)
    }

    fun toggleFavorite(channelId: String, favorited: Boolean) {
        viewModelScope.launch {
            val slug =
                withContext(Dispatchers.IO) {
                    dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                        .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
                }
            if (slug.isEmpty()) return@launch
            val cur = _state.value
            if (cur !is TvGuideUiState.Content) return@launch
            val result =
                withContext(Dispatchers.IO) {
                    dependencies.userLibraryRepository.setFavorite(channelId, slug, favorited)
                }
            result.fold(
                onSuccess = {
                    val nextIds =
                        if (favorited) {
                            cur.favoriteChannelIds + channelId
                        } else {
                            cur.favoriteChannelIds - channelId
                        }
                    _state.value = cur.copy(favoriteChannelIds = nextIds)
                },
                onFailure = { loadForDate(currentIso) },
            )
        }
    }

    private fun loadForDate(iso: String) {
        viewModelScope.launch {
            _state.value = TvGuideUiState.Loading
            try {
                val content =
                    withContext(Dispatchers.IO) {
                        val slug =
                            dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                                .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
                        require(slug.isNotEmpty()) { "Tenant no configurado" }
                        val guide = dependencies.tenantRepository.getTenantEpgByDate(slug, iso)
                        val nowMs = System.currentTimeMillis()
                        val authed = dependencies.authRepository.isAuthenticated()
                        val favIds =
                            if (authed) {
                                runCatching { dependencies.userLibraryRepository.getFavoriteChannelIds(slug) }
                                    .getOrDefault(emptyList())
                                    .toSet()
                            } else {
                                emptySet()
                            }
                        val channels =
                            if (guide.channels.isEmpty()) {
                                emptyList()
                            } else {
                                guide.channels.sortedBy { it.name.lowercase(Locale.getDefault()) }
                            }
                        TvGuideUiState.Content(
                            isoDate = iso,
                            channels = channels,
                            nowMs = nowMs,
                            favoriteChannelIds = favIds,
                            isAuthenticated = authed,
                        )
                    }
                _state.value =
                    content
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Guía no disponible"
                _state.value = TvGuideUiState.Error(msg)
            }
        }
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvGuideViewModel(dependencies) as T
            }

        private fun todayIso(): String {
            val c = Calendar.getInstance()
            return formatCal(c)
        }

        private fun shiftIsoDate(iso: String, deltaDays: Int): String {
            val parts = iso.split("-").mapNotNull { it.toIntOrNull() }
            if (parts.size != 3) return todayIso()
            val c = Calendar.getInstance()
            c.set(Calendar.YEAR, parts[0])
            c.set(Calendar.MONTH, parts[1] - 1)
            c.set(Calendar.DAY_OF_MONTH, parts[2])
            c.add(Calendar.DAY_OF_MONTH, deltaDays)
            return formatCal(c)
        }

        private fun formatCal(c: Calendar): String =
            String.format(
                Locale.US,
                "%04d-%02d-%02d",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH),
            )
    }
}
