package com.ottix.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun OttixTheme(
    primaryHex: String? = null,
    accentHex: String? = null,
    backgroundHex: String? = null,
    content: @Composable () -> Unit,
) {
    val bg = parse(backgroundHex, OttColors.Background)
    // Solo si el tenant no define colores en API: neutros genéricos (no amarrados a una marca).
    val fallbackPrimary = Color(0xFF6366F1)
    val fallbackSecondary = Color(0xFF818CF8)
    val scheme = darkColorScheme(
        primary = parse(primaryHex, fallbackPrimary),
        secondary = parse(accentHex, fallbackSecondary),
        tertiary = Color(0xFF94A3B8),
        background = bg,
        surface = OttColors.Surface,
        surfaceContainer = OttColors.Surface,
        surfaceContainerHigh = OttColors.SurfaceElevated,
        surfaceContainerHighest = Color(0xFF262626),
        onPrimary = Color.White,
        onSecondary = Color.White,
        onBackground = Color(0xFFF8FAFC),
        onSurface = Color(0xFFF8FAFC),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color.White.copy(alpha = 0.12f),
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = OttTypography,
        content = content,
    )
}

private fun parse(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrElse { fallback }
}
