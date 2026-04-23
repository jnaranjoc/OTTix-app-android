package com.ottix.app

import android.net.Uri
import com.ottix.app.BuildConfig

/** Enlaces HTTPS del correo de recuperación: token en query y ruta típica o host configurado. */
object PasswordResetDeepLinks {
    private val queryKeys = listOf("token", "code", "reset_token", "resetToken")

    fun tokenFromUri(uri: Uri?): String? {
        if (uri == null) return null
        for (k in queryKeys) {
            val v = uri.getQueryParameter(k)?.trim().orEmpty()
            if (v.isNotEmpty()) return v
        }
        return null
    }

    fun looksLikePasswordResetLink(uri: Uri?): Boolean {
        if (uri == null) return false
        if (tokenFromUri(uri) == null) return false
        val path = uri.path?.lowercase().orEmpty()
        if (path.contains("reset-password") || path.contains("password-reset") || path.contains("reset_password")) {
            return true
        }
        val cfg = BuildConfig.PASSWORD_RESET_LINK_HOST.trim()
        return cfg.isNotEmpty() && uri.host?.equals(cfg, ignoreCase = true) == true
    }
}
