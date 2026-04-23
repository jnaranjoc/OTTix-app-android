package com.ottix.app.feature.live

import android.util.Base64
import kotlin.text.Charsets

/**
 * Codifica la URL HLS en el argumento de navegación (evita `?`, `&` y longitud en query).
 */
object GuideFullscreenNav {
    const val ROUTE =
        "main/guide/fullscreen/{streamPayload}?channelName={channelName}"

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
