package com.ottix.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ResetPasswordViewModel(
    private val authRepository: AuthRepository,
    private val resetToken: String,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Error(""))
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    fun submit(newPassword: String, confirmPassword: String) {
        viewModelScope.launch {
            if (resetToken.isBlank()) {
                _state.value = UiState.Error("Enlace inválido o incompleto")
                return@launch
            }
            if (newPassword.length < 6) {
                _state.value = UiState.Error("La contraseña debe tener al menos 6 caracteres")
                return@launch
            }
            if (newPassword != confirmPassword) {
                _state.value = UiState.Error("Las contraseñas no coinciden")
                return@launch
            }
            _state.value = UiState.Loading
            _state.value =
                runCatching {
                    authRepository.resetPasswordWithToken(resetToken, newPassword)
                }.fold(
                    onSuccess = { UiState.Success(Unit) },
                    onFailure = { ex ->
                        UiState.Error(ex.message?.takeIf { it.isNotBlank() } ?: "No se pudo actualizar la contraseña")
                    },
                )
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository, resetToken: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ResetPasswordViewModel(authRepository, resetToken) as T
            }
    }
}
