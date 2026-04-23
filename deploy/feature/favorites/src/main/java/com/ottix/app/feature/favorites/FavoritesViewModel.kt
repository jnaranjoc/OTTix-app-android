package com.ottix.app.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.favoriteMutationErrorMessage
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.repository.AuthRepository
import com.ottix.app.domain.repository.TenantRepository
import com.ottix.app.domain.repository.UserLibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class FavoritesUiState {
    data object Loading : FavoritesUiState()
    /** Sin token: no llamamos a /api/me/favorites (evita 401 crudo). */
    data object NeedsLogin : FavoritesUiState()
    data class Error(val message: String) : FavoritesUiState()
    data class Ready(val channels: List<Channel>) : FavoritesUiState()
}

class FavoritesViewModel(
    private val authRepository: AuthRepository,
    private val userLibraryRepository: UserLibraryRepository,
    private val tenantRepository: TenantRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<FavoritesUiState>(FavoritesUiState.Loading)
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    private val _favoriteUserMessage = MutableStateFlow<String?>(null)
    val favoriteUserMessage: StateFlow<String?> = _favoriteUserMessage.asStateFlow()

    fun consumeFavoriteUserMessage() {
        _favoriteUserMessage.value = null
    }

    fun load() {
        viewModelScope.launch {
            _state.value = FavoritesUiState.Loading
            _state.value = runCatching {
                val slug = requireNotNull(tenantRepository.getActiveTenantSlug())
                userLibraryRepository.getFavorites(slug)
            }.fold(
                onSuccess = { FavoritesUiState.Ready(it) },
                onFailure = { e ->
                    if (isUnauthorized(e)) {
                        if (authRepository.isAuthenticated()) {
                            FavoritesUiState.Error(mapFavoritesLoadError(e))
                        } else {
                            FavoritesUiState.NeedsLogin
                        }
                    } else {
                        FavoritesUiState.Error(mapFavoritesLoadError(e))
                    }
                },
            )
        }
    }

    fun removeFavorite(channelId: String) {
        viewModelScope.launch {
            val ready = _state.value as? FavoritesUiState.Ready ?: return@launch
            val slug = tenantRepository.getActiveTenantSlug() ?: return@launch
            val previous = ready.channels
            _state.value = FavoritesUiState.Ready(previous.filter { it.id != channelId })
            val result = userLibraryRepository.setFavorite(channelId, slug, favorited = false)
            if (result.isFailure) {
                _state.value = FavoritesUiState.Ready(previous)
                _favoriteUserMessage.value = favoriteMutationErrorMessage(result.exceptionOrNull())
                return@launch
            }
            load()
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            userLibraryRepository: UserLibraryRepository,
            tenantRepository: TenantRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    FavoritesViewModel(authRepository, userLibraryRepository, tenantRepository) as T
            }
    }
}

private fun isUnauthorized(e: Throwable): Boolean {
    val m = e.message.orEmpty()
    return m.contains("401", ignoreCase = true) ||
        m.contains("403", ignoreCase = true) ||
        m.contains("Unauthorized", ignoreCase = true)
}

private fun mapFavoritesLoadError(e: Throwable): String {
    val m = e.message.orEmpty()
    return if (isUnauthorized(e)) {
        "Tu sesión no es válida o expiró. Entra de nuevo desde Cuenta para ver tus favoritos."
    } else {
        m.ifBlank { "No se pudo cargar favoritos" }
    }
}
