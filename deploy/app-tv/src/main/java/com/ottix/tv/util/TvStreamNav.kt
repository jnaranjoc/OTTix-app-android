package com.ottix.tv.util

import android.util.Base64
import kotlin.text.Charsets

/** Codificación de URL de stream para rutas de navegación (misma idea que mobile, sin depender de feature:live). */
object TvStreamNav {
    fun encodeStreamUrl(url: String): String =
        Base64.encodeToString(
            url.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )

    fun decodeStreamUrl(payload: String): String {
        if (payload.isBlank()) return ""
        return String(
            Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
            Charsets.UTF_8,
        )
    }
}
