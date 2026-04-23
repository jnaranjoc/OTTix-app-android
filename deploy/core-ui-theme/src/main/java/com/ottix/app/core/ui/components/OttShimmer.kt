package com.ottix.app.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

@Composable
fun OttShimmerBar(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 14.dp,
) {
    val transition = rememberInfiniteTransition(label = "ott_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shift",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
    val hi = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, hi, base),
                    start = Offset(shift * 600f, 0f),
                    end = Offset(shift * 600f + 280f, 80f),
                ),
                shape = RoundedCornerShape(6.dp),
            ),
    )
}

@Composable
fun OttShimmerCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ott_shimmer_card")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shift",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
    val hi = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        base,
                        hi,
                        base,
                    ),
                    start = Offset(shift * 500f, 0f),
                    end = Offset(shift * 500f + 220f, 260f),
                ),
                shape = RoundedCornerShape(14.dp),
            ),
    )
}
