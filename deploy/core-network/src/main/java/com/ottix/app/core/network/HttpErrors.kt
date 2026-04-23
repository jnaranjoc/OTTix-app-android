package com.ottix.app.core.network

import retrofit2.HttpException

/** Texto del cuerpo de error del servidor (p. ej. JSON de validación) para mostrar en UI o logs. */
fun Throwable.humanReadableHttpMessage(maxLen: Int = 400): String {
    if (this is HttpException) {
        val raw = runCatching { response()?.errorBody()?.string()?.trim().orEmpty() }.getOrDefault("")
        if (raw.isNotEmpty()) return raw.take(maxLen)
        return message().takeIf { it.isNotBlank() } ?: "HTTP ${code()}"
    }
    return message?.trim().orEmpty().ifBlank { "Error de red" }
}
