package com.ottix.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.model.LoginRememberPrefs
import com.ottix.app.domain.model.User
import com.ottix.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<User>>(UiState.Error(""))
    val state: StateFlow<UiState<User>> = _state.asStateFlow()

    private val _rememberPrefs = MutableStateFlow(LoginRememberPrefs())
    val rememberPrefs: StateFlow<LoginRememberPrefs> = _rememberPrefs.asStateFlow()

    init {
        viewModelScope.launch {
            _rememberPrefs.value = authRepository.getLoginRememberPrefs()
        }
    }

    fun login(email: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = runCatching {
                authRepository.login(email, password, rememberMe)
                authRepository.me()
            }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { e ->
                    val msg = e.message?.trim().orEmpty().ifBlank { "Credenciales inválidas o red" }
                    UiState.Error(msg)
                },
            )
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(authRepository) as T
            }
    }
}
