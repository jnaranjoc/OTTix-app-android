package com.ottix.tv.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ottix.app.core.network.TenantThemeColorsPersisted

/**
 * Colores de marca resueltos para la UI TV (bootstrap tenant → prefs → [TenantThemeColorsPersisted]).
 */
@Immutable
data class TenantTheme(
    val primaryColor: Color,
    val accentColor: Color,
    val backgroundColor: Color,
    val textColor: Color,
) {
    companion object {
        fun default(): TenantTheme =
            TenantTheme(
                primaryColor = Purple40,
                accentColor = PurpleGrey40,
                backgroundColor = Color(0xFF121218),
                textColor = Color(0xFFF1F5F9),
            )

        fun fromPersisted(p: TenantThemeColorsPersisted): TenantTheme {
            val d = default()
            val primary = parseColorHex(p.primaryHex) ?: d.primaryColor
            val accent = parseColorHex(p.accentHex) ?: primary
            val background = parseColorHex(p.backgroundHex) ?: d.backgroundColor
            val text = inferTextOnBackground(background)
            return TenantTheme(
                primaryColor = primary,
                accentColor = accent,
                backgroundColor = background,
                textColor = text,
            )
        }
    }
}

/** Marca actual (mismos valores que el [androidx.tv.material3.ColorScheme] derivado del tenant). */
val LocalTenantTheme = staticCompositionLocalOf { TenantTheme.default() }

fun parseColorHex(raw: String?): Color? {
    val s = raw?.trim()?.removePrefix("#")?.takeIf { it.isNotEmpty() } ?: return null
    if (s.length != 6 && s.length != 8) return null
    return runCatching {
        androidx.compose.ui.graphics.Color(AndroidColor.parseColor("#$s"))
    }.getOrNull()
}

private fun inferTextOnBackground(background: Color): Color {
    val lum = background.relativeLuminance()
    return if (lum < 0.45f) Color(0xFFF8FAFC) else Color(0xFF0F172A)
}

/** Luminancia aproximada en sRGB (componentes 0–1). */
fun Color.relativeLuminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

fun Color.lerp(other: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = alpha + (other.alpha - alpha) * t,
    )
}
