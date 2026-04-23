package com.ottix.tv.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.model.User
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class TvAccountUiState {
    data object Loading : TvAccountUiState()
    data class Error(val message: String, val isSessionLikelyExpired: Boolean) : TvAccountUiState()
    data class Content(val user: User) : TvAccountUiState()
}

class TvAccountViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvAccountUiState>(TvAccountUiState.Loading)
    val state: StateFlow<TvAccountUiState> = _state.asStateFlow()

    private val _logoutDone = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val logoutDone: SharedFlow<Unit> = _logoutDone.asSharedFlow()

    fun load() {
        viewModelScope.launch {
            if (!dependencies.authRepository.isAuthenticated()) {
                _state.value =
                    TvAccountUiState.Error(
                        message = "Sesión no iniciada",
                        isSessionLikelyExpired = true,
                    )
                return@launch
            }
            _state.value = TvAccountUiState.Loading
            try {
                val user = dependencies.authRepository.me()
                _state.value = TvAccountUiState.Content(user)
            } catch (e: Exception) {
                val raw = e.message?.takeIf { it.isNotBlank() }.orEmpty()
                val expired = isSessionExpiredOrUnauthorizedMessage(raw)
                _state.value =
                    TvAccountUiState.Error(
                        message = raw.ifBlank { "No se pudo cargar la cuenta" },
                        isSessionLikelyExpired = expired,
                    )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching { dependencies.authRepository.logout() }
            _logoutDone.emit(Unit)
        }
    }

    /**
     * Solo errores claramente de autenticación. Evita tratar como “sesión expirada” fallos de red
     * o mensajes genéricos que contengan la palabra “sesión” por casualidad.
     */
    private fun isSessionExpiredOrUnauthorizedMessage(message: String): Boolean {
        val m = message.lowercase()
        if (m.contains("401") || m.contains("unauthorized")) return true
        if (m.contains("403") && m.contains("forbidden")) return true
        if ((m.contains("jwt") || m.contains("token")) &&
            (m.contains("expir") || m.contains("invalid") || m.contains("inválid"))
        ) {
            return true
        }
        if (m.contains("sesión no iniciada")) return true
        if (m.contains("session") && (m.contains("expired") || m.contains("invalid"))) return true
        return false
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvAccountViewModel(dependencies) as T
            }
    }
}
