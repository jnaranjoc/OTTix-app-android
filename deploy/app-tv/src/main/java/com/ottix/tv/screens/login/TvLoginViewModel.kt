package com.ottix.tv.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.model.LoginRememberPrefs
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class TvLoginUiState {
    data object Idle : TvLoginUiState()
    data object Loading : TvLoginUiState()
    data class Error(val message: String) : TvLoginUiState()
    /** Límite de dispositivos: mensaje fijo en UI; no reutilizar el JSON del backend. */
    data object DeviceLimitReached : TvLoginUiState()
    data object Success : TvLoginUiState()
}

class TvLoginViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvLoginUiState>(TvLoginUiState.Idle)
    val state: StateFlow<TvLoginUiState> = _state.asStateFlow()
    private val _rememberPrefs = MutableStateFlow(LoginRememberPrefs())
    val rememberPrefs: StateFlow<LoginRememberPrefs> = _rememberPrefs.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { dependencies.authRepository.getLoginRememberPrefs() }
            }.onSuccess { _rememberPrefs.value = it }
        }
    }

    fun login(email: String, password: String, rememberMe: Boolean) {
        if (_state.value is TvLoginUiState.Loading) return
        viewModelScope.launch {
            _state.value = TvLoginUiState.Loading
            runCatching {
                withContext(Dispatchers.IO) {
                    dependencies.authRepository.login(email, password, rememberMe)
                    dependencies.authRepository.me()
                }
            }.fold(
                onSuccess = { _state.value = TvLoginUiState.Success },
                onFailure = { e ->
                    if (isDeviceLimitReached(e)) {
                        _state.value = TvLoginUiState.DeviceLimitReached
                    } else {
                        val message =
                            e.message?.takeIf { it.isNotBlank() } ?: "Credenciales inválidas o problema de red"
                        _state.value = TvLoginUiState.Error(message)
                    }
                },
            )
        }
    }

    fun dismissDeviceLimit() {
        if (_state.value is TvLoginUiState.DeviceLimitReached) {
            _state.value = TvLoginUiState.Idle
        }
    }

    fun retry() {
        _state.value = TvLoginUiState.Idle
    }

    private fun isDeviceLimitReached(t: Throwable): Boolean {
        var cur: Throwable? = t
        while (cur != null) {
            val msg = cur.message.orEmpty()
            if (msg.contains("DEVICE_LIMIT_REACHED", ignoreCase = true)) return true
            cur = cur.cause
        }
        return false
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvLoginViewModel(dependencies) as T
            }
    }
}
