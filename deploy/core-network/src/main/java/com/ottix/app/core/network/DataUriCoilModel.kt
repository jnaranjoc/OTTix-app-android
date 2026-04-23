package com.ottix.app.core.network

import android.util.Base64
import java.net.URLDecoder

/**
 * Coil 2 no registra por defecto un fetcher para strings `data:image/...;base64,...`.
 * El backend puede inline el logo así; hay que decodificar y pasar [ByteArray] a Coil.
 *
 * URLs http(s) y rutas relativas se devuelven tal cual ([String]) para los fetchers normales.
 */
object DataUriCoilModel {
    fun toCoilData(imageRef: String?): Any? {
        val s = imageRef?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!s.startsWith("data:", ignoreCase = true)) return s
        val comma = s.indexOf(',')
        if (comma < 0) return null
        val header = s.substring(5, comma)
        val payload = s.substring(comma + 1)
        return try {
            if (header.contains("base64", ignoreCase = true)) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                URLDecoder.decode(payload, Charsets.UTF_8.name()).toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }
}
