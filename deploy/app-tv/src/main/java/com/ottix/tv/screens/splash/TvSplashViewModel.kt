package com.ottix.tv.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.core.network.TenantBrandingPersisted
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class TvSplashState {
    data object Loading : TvSplashState()
    data class Error(val message: String) : TvSplashState()
}

class TvSplashViewModel(
    private val dependencies: TvDependencies,
) : ViewModel() {
    private val _state = MutableStateFlow<TvSplashState>(TvSplashState.Loading)
    val state: StateFlow<TvSplashState> = _state.asStateFlow()

    private val _branding = MutableStateFlow<TenantBrandingPersisted?>(null)
    val branding: StateFlow<TenantBrandingPersisted?> = _branding.asStateFlow()

    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo.asStateFlow()

    fun start() {
        viewModelScope.launch {
            _state.value = TvSplashState.Loading
            val result = dependencies.bootstrapTenantAndBranding()
            result.fold(
                onSuccess = {
                    _branding.value = it
                    val rememberPrefs =
                        runCatching {
                            withContext(Dispatchers.IO) { dependencies.authRepository.getLoginRememberPrefs() }
                        }.getOrNull()
                    val canAutoLogin = dependencies.isAuthenticated() && (rememberPrefs?.rememberMe == true)
                    _navigateTo.value = if (canAutoLogin) "main" else "login"
                },
                onFailure = { err ->
                    val message = err.message?.takeIf { it.isNotBlank() } ?: "No se pudo iniciar VelooxPlus"
                    _state.value = TvSplashState.Error(message)
                },
            )
        }
    }

    fun consumeNavigation() {
        _navigateTo.value = null
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvSplashViewModel(dependencies) as T
            }
    }
}
