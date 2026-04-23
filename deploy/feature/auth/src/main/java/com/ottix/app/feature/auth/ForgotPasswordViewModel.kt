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

class ForgotPasswordViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Error(""))
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    fun submit(email: String) {
        viewModelScope.launch {
            val e = email.trim()
            if (e.isEmpty()) {
                _state.value = UiState.Error("Indica tu correo")
                return@launch
            }
            _state.value = UiState.Loading
            _state.value =
                runCatching {
                    authRepository.requestPasswordReset(e)
                }.fold(
                    onSuccess = { UiState.Success(Unit) },
                    onFailure = { ex ->
                        UiState.Error(ex.message?.takeIf { it.isNotBlank() } ?: "No se pudo enviar la solicitud")
                    },
                )
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ForgotPasswordViewModel(authRepository) as T
            }
    }
}
