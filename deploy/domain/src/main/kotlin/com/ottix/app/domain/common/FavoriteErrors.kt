package com.ottix.app.domain.common

/** Mensaje para snackbar cuando POST/DELETE de favoritos falla. */
fun favoriteMutationErrorMessage(e: Throwable?): String {
    val m = e?.message.orEmpty()
    return when {
        m.contains("401", ignoreCase = true) ||
            m.contains("403", ignoreCase = true) ||
            m.contains("Unauthorized", ignoreCase = true) ->
            "Sesión no válida. Entra de nuevo desde Cuenta."
        else -> m.ifBlank { "No se pudo actualizar favoritos" }
    }
}
