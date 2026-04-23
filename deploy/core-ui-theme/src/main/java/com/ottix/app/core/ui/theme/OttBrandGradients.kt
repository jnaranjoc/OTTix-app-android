package com.ottix.app.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Paletas cinematográficas fijas (sin imagen) para que cada canal tenga un "arte" distintivo,
 * no un bloque único genérico.
 */
private val palettes: List<List<Color>> = listOf(
    listOf(Color(0xFF1A0A14), Color(0xFF6B1C3A), Color(0xFF0D0D12)),
    listOf(Color(0xFF0A1520), Color(0xFF1E4A6B), Color(0xFF070B10)),
    listOf(Color(0xFF0F1A12), Color(0xFF2D5A3D), Color(0xFF080C0A)),
    listOf(Color(0xFF1A1408), Color(0xFF6B4E1C), Color(0xFF0D0C08)),
    listOf(Color(0xFF120A1A), Color(0xFF4A2D6B), Color(0xFF0A0810)),
    listOf(Color(0xFF0A1A18), Color(0xFF1C6B5A), Color(0xFF080E0D)),
)

fun gradientColorsForKey(key: String): List<Color> {
    val idx = kotlin.math.abs(key.hashCode()) % palettes.size
    return palettes[idx]
}
