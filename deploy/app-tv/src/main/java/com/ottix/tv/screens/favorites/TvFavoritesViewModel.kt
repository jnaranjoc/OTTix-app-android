package com.ottix.tv.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.model.Channel
import com.ottix.tv.BuildConfig
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class TvFavoritesUiState {
    data object Loading : TvFavoritesUiState()
    data class Error(val message: String) : TvFavoritesUiState()
    data class Content(
        val channels: List<Channel>,
        val favoriteChannelIds: Set<String>,
        val isAuthenticated: Boolean,
    ) : TvFavoritesUiState()
}

class TvFavoritesViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvFavoritesUiState>(TvFavoritesUiState.Loading)
    val state: StateFlow<TvFavoritesUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = TvFavoritesUiState.Loading
            try {
                val slug =
                    dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                        .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
                require(slug.isNotEmpty()) { "Tenant no configurado" }
                val authed = dependencies.authRepository.isAuthenticated()
                if (!authed) {
                    _state.value =
                        TvFavoritesUiState.Content(
                            channels = emptyList(),
                            favoriteChannelIds = emptySet(),
                            isAuthenticated = false,
                        )
                    return@launch
                }
                val channels =
                    runCatching { dependencies.userLibraryRepository.getFavorites(slug) }
                        .getOrDefault(emptyList())
                        .filter { it.streamUrl.isNotBlank() }
                val ids = channels.map { it.id }.toSet()
                _state.value =
                    TvFavoritesUiState.Content(
                        channels = channels,
                        favoriteChannelIds = ids,
                        isAuthenticated = true,
                    )
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "No se pudieron cargar favoritos"
                _state.value = TvFavoritesUiState.Error(msg)
            }
        }
    }

    fun toggleFavorite(channel: Channel, favorited: Boolean) {
        viewModelScope.launch {
            val slug =
                dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                    .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
            if (slug.isEmpty()) return@launch
            val cur = _state.value
            if (cur !is TvFavoritesUiState.Content) return@launch
            dependencies.userLibraryRepository.setFavorite(channel.id, slug, favorited).fold(
                onSuccess = {
                    if (!favorited) {
                        val next = cur.channels.filter { it.id != channel.id }
                        _state.value =
                            cur.copy(
                                channels = next,
                                favoriteChannelIds = next.map { it.id }.toSet(),
                            )
                    } else {
                        load()
                    }
                },
                onFailure = { load() },
            )
        }
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvFavoritesViewModel(dependencies) as T
            }
    }
}
