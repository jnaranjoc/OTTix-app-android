package com.ottix.app.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.model.User
import com.ottix.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AccountViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow<UiState<User>>(UiState.Loading)
    val state: StateFlow<UiState<User>> = _state.asStateFlow()

    fun loadProfile() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = runCatching { authRepository.me() }.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { e ->
                    UiState.Error(
                        e.message?.trim()?.takeIf { it.isNotEmpty() } ?: "No se pudo cargar la cuenta",
                    )
                },
            )
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { authRepository.logout() }
            onDone()
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T = AccountViewModel(authRepository) as T
            }
    }
}
