package com.ottix.app.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

abstract class BaseViewModel : ViewModel() {
    protected fun launchSafe(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}

data class LoadingState(
    val loading: Boolean = false,
    val error: String? = null,
)
