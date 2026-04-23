package com.ottix.tv.screens.devicemgmt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ottix.app.domain.model.DeviceManagementQuota
import com.ottix.app.domain.model.DeviceManagementSession
import com.ottix.app.domain.repository.DeviceManagementRepository
import com.ottix.tv.di.TvDependencies
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TvDeviceManagementUi(
    val identifier: String = "",
    val code: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val feedback: String? = null,
    val managementAuth: String = "",
    val quota: DeviceManagementQuota? = null,
    val sessions: List<DeviceManagementSession> = emptyList(),
    val showRevokeAllConfirm: Boolean = false,
) {
    fun clearTransient(): TvDeviceManagementUi =
        copy(
            isLoading = false,
            error = null,
            feedback = null,
            showRevokeAllConfirm = false,
        )
}

class TvDeviceManagementViewModel(
    private val repository: DeviceManagementRepository,
) : ViewModel() {
    private val _ui = MutableStateFlow(TvDeviceManagementUi())
    val ui: StateFlow<TvDeviceManagementUi> = _ui.asStateFlow()

    fun resetAll() {
        _ui.value = TvDeviceManagementUi()
    }

    fun setIdentifier(value: String) {
        _ui.update { it.copy(identifier = value) }
    }

    fun setCode(value: String) {
        _ui.update { it.copy(code = value) }
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }

    fun clearFeedback() {
        _ui.update { it.copy(feedback = null) }
    }

    fun setRevokeAllConfirm(show: Boolean) {
        _ui.update { it.copy(showRevokeAllConfirm = show) }
    }

    fun requestCode(onSuccess: () -> Unit) {
        val id = _ui.value.identifier.trim()
        if (id.isEmpty()) {
            _ui.update { it.copy(error = "Ingresa correo o usuario") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.clearTransient().copy(isLoading = true) }
            runCatching {
                withContext(Dispatchers.IO) { repository.requestCode(id) }
            }.fold(
                onSuccess = {
                    _ui.update { it.copy(isLoading = false, feedback = "Código enviado") }
                    onSuccess()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() } ?: "No se pudo enviar el código",
                        )
                    }
                },
            )
        }
    }

    fun verifyCode(onSuccess: () -> Unit) {
        val id = _ui.value.identifier.trim()
        val code = _ui.value.code.trim()
        if (code.isEmpty()) {
            _ui.update { it.copy(error = "Ingresa el código") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.clearTransient().copy(isLoading = true) }
            runCatching {
                withContext(Dispatchers.IO) { repository.verifyCode(id, code) }
            }.fold(
                onSuccess = { bearer ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            managementAuth = bearer,
                            feedback = "Código verificado",
                        )
                    }
                    onSuccess()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() } ?: "Código inválido",
                        )
                    }
                },
            )
        }
    }

    fun loadSessions() {
        val auth = _ui.value.managementAuth.trim()
        if (auth.isEmpty()) return
        viewModelScope.launch {
            _ui.update { it.clearTransient().copy(isLoading = true) }
            runCatching {
                withContext(Dispatchers.IO) { repository.listSessions(auth) }
            }.fold(
                onSuccess = { (quota, list) ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            quota = quota,
                            sessions = list,
                            feedback = "Sesiones actualizadas",
                        )
                    }
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() } ?: "No se pudieron cargar las sesiones",
                        )
                    }
                },
            )
        }
    }

    fun revokeSession(sessionId: String) {
        val auth = _ui.value.managementAuth.trim()
        if (auth.isEmpty() || sessionId.isBlank()) return
        viewModelScope.launch {
            _ui.update { it.clearTransient().copy(isLoading = true) }
            runCatching {
                withContext(Dispatchers.IO) { repository.deleteSession(auth, sessionId) }
            }.fold(
                onSuccess = {
                    _ui.update { it.copy(isLoading = false, feedback = "Sesión cerrada") }
                    loadSessions()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() } ?: "No se pudo cerrar la sesión",
                        )
                    }
                },
            )
        }
    }

    fun revokeOtherSessions() {
        val auth = _ui.value.managementAuth.trim()
        if (auth.isEmpty()) return
        viewModelScope.launch {
            _ui.update { it.clearTransient().copy(isLoading = true, showRevokeAllConfirm = false) }
            runCatching {
                withContext(Dispatchers.IO) { repository.deleteOtherSessions(auth) }
            }.fold(
                onSuccess = {
                    _ui.update { it.copy(isLoading = false, feedback = "Otras sesiones cerradas") }
                    loadSessions()
                },
                onFailure = { e ->
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            error = e.message?.takeIf { m -> m.isNotBlank() } ?: "No se pudieron cerrar las sesiones",
                        )
                    }
                },
            )
        }
    }

    companion object {
        fun factory(dependencies: TvDependencies): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TvDeviceManagementViewModel(dependencies.deviceManagementRepository) as T
            }
    }
}
