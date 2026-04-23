package com.ottix.tv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.darkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
fun TenantTheme.toTvDarkColorScheme(): ColorScheme {
    val surface = backgroundColor.lerp(Color.White, 0.07f)
    return darkColorScheme(
        primary = primaryColor,
        onPrimary = contrastingOn(primaryColor),
        secondary = accentColor,
        onSecondary = contrastingOn(accentColor),
        tertiary = accentColor,
        onTertiary = contrastingOn(accentColor),
        background = backgroundColor,
        onBackground = textColor,
        surface = surface,
        onSurface = textColor,
    )
}

fun contrastingOn(background: Color): Color {
    val lum = background.relativeLuminance()
    return if (lum > 0.5f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
}
