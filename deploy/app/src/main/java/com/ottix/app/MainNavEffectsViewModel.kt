package com.ottix.app

import android.content.Intent
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Deep links que deben disparar navegación (p. ej. reset de contraseña desde el correo). */
class MainNavEffectsViewModel : ViewModel() {
    private val _pendingPasswordResetToken = MutableStateFlow<String?>(null)
    val pendingPasswordResetToken: StateFlow<String?> = _pendingPasswordResetToken.asStateFlow()

    fun ingestIfPasswordResetDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (!PasswordResetDeepLinks.looksLikePasswordResetLink(uri)) return
        val token = PasswordResetDeepLinks.tokenFromUri(uri) ?: return
        _pendingPasswordResetToken.value = token
    }

    fun clearPendingPasswordResetToken() {
        _pendingPasswordResetToken.value = null
    }
}
