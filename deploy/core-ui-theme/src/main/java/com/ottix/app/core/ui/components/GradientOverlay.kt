package com.ottix.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun BoxScope.GradientOverlayBottomScrim(
    modifier: Modifier = Modifier,
    heightFraction: Float = 0.55f,
    bottomAlpha: Float = 0.9f,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .align(Alignment.BottomCenter)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(bottomAlpha)),
                ),
            ),
    )
}

@Composable
fun BoxScope.GradientOverlayTopBar(
    modifier: Modifier = Modifier,
    heightFraction: Float = 0.38f,
    topAlpha: Float = 0.7f,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .align(Alignment.TopCenter)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(topAlpha), Color.Transparent),
                ),
            ),
    )
}

@Composable
fun GradientOverlayFullVertical(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(0.4f),
                        Color.Transparent,
                        Color.Black.copy(0.82f),
                    ),
                ),
            ),
    )
}
