package com.ottix.app.core.network

/**
 * Convierte rutas relativas o protocol-relative en URL absoluta para Coil / ExoPlayer.
 *
 * Comportamiento alineado con el frontend web (`tenantLogo.js`):
 * - Vacío → null
 * - `http(s)://`, `data:`, `blob:` → tal cual
 * - `//` → se completa el esquema según la base
 * - Ruta con **`/` inicial** (p. ej. `/tenant-media/.../logo.png`) → se prefija el **origen del portal**
 *   ([webOriginForRootPaths]), típicamente el mismo host que Nginx sirve para `/tenant-media/`, **no** la ruta `/api`.
 * - Cualquier otra ruta relativa (sin `/` inicial) → se prefija la **base de la API** ([baseUrl]).
 *
 * @param baseUrl Base de Retrofit (API), p. ej. `https://host/api` o `https://api.example.com`
 * @param webOriginForRootPaths Origen `scheme://host:port` sin path. Si es null, las rutas `/` usan [baseUrl]
 *        (compatibilidad con despliegues donde API y estáticos comparten host).
 */
object MediaUrlResolver {
    fun resolve(
        baseUrl: String,
        url: String?,
        webOriginForRootPaths: String? = null,
    ): String? {
        if (url.isNullOrBlank()) return null
        val u = url.trim()
        when {
            u.startsWith("http://", ignoreCase = true) || u.startsWith("https://", ignoreCase = true) -> return u
            u.startsWith("data:", ignoreCase = true) -> return u
            u.startsWith("blob:", ignoreCase = true) -> return u
            u.startsWith("//") -> {
                val scheme = if (baseUrl.trim().startsWith("https", ignoreCase = true)) "https:" else "http:"
                return scheme + u
            }
            u.startsWith("/") -> {
                val root =
                    webOriginForRootPaths?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
                        ?: baseUrl.trimEnd('/')
                return root + u
            }
            else -> {
                val base = baseUrl.trimEnd('/')
                return "$base/$u"
            }
        }
    }

    /**
     * Devuelve `scheme://host:port` sin path, útil como origen web por defecto desde la URL de bootstrap.
     */
    fun httpOrigin(baseUrl: String): String {
        val trimmed = baseUrl.trim()
        return try {
            val uri = java.net.URI(trimmed)
            val scheme = uri.scheme ?: "http"
            val host = uri.host ?: return trimmed.trimEnd('/')
            val port = uri.port
            val defaultPort = if (scheme.equals("https", ignoreCase = true)) 443 else 80
            val portPart = if (port > 0 && port != defaultPort) ":$port" else ""
            "$scheme://$host$portPart"
        } catch (_: Exception) {
            trimmed.trimEnd('/')
        }
    }
}
