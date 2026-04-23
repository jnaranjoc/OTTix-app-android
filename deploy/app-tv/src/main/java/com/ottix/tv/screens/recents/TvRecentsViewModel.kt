package com.ottix.tv.screens.recents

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

sealed class TvRecentsUiState {
    data object Loading : TvRecentsUiState()
    data class Error(val message: String) : TvRecentsUiState()
    data class Content(
        val channels: List<Channel>,
        val favoriteChannelIds: Set<String>,
        val isAuthenticated: Boolean,
    ) : TvRecentsUiState()
}

class TvRecentsViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvRecentsUiState>(TvRecentsUiState.Loading)
    val state: StateFlow<TvRecentsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = TvRecentsUiState.Loading
            try {
                val slug =
                    dependencies.configStore.getActiveTenantSlug()?.trim().orEmpty()
                        .ifBlank { BuildConfig.DEFAULT_TENANT_SLUG.trim() }
                require(slug.isNotEmpty()) { "Tenant no configurado" }
                val authed = dependencies.authRepository.isAuthenticated()
                if (!authed) {
                    _state.value =
                        TvRecentsUiState.Content(
                            channels = emptyList(),
                            favoriteChannelIds = emptySet(),
                            isAuthenticated = false,
                        )
                    return@launch
                }
                val recents =
                    runCatching { dependencies.userLibraryRepository.getRecents(slug) }
                        .getOrDefault(emptyList())
                        .filter { it.streamUrl.isNotBlank() }
                val favIds =
                    runCatching { dependencies.userLibraryRepository.getFavoriteChannelIds(slug) }
                        .getOrDefault(emptyList())
                        .toSet()
                _state.value =
                    TvRecentsUiState.Content(
                        channels = recents,
                        favoriteChannelIds = favIds,
                        isAuthenticated = true,
                    )
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "No se pudieron cargar recientes"
                _state.value = TvRecentsUiState.Error(msg)
            }
        }
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvRecentsViewModel(dependencies) as T
            }
    }
}
