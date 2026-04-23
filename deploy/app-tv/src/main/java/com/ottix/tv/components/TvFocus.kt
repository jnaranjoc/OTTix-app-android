package com.ottix.tv.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Easing suave (120–200 ms recomendado en [TvFocusAnimMs]). */
val TvFocusEasing = CubicBezierEasing(0.33f, 0f, 0.2f, 1f)

/** Un poco más largo = sensación más “premium” y menos brusca en TV real. */
const val TvFocusAnimMs = 200

data class TvFocusSurfaceState(
    val scale: Float,
    val shadowElevation: Dp,
    val isFocused: Boolean,
    val isPressed: Boolean,
)

/**
 * Escala + sombra para foco TV.
 * Cards: [focusedScale] típico **1.05–1.1**; tabs suelen usar **1.05**.
 */
@Composable
fun rememberTvFocusSurfaceState(
    primary: MutableInteractionSource,
    secondary: MutableInteractionSource = remember { MutableInteractionSource() },
    focusedScale: Float = 1.09f,
    pressedScale: Float = 1.055f,
    normalShadow: Dp = 2.dp,
    focusedShadow: Dp = 18.dp,
    floatSpec: AnimationSpec<Float> =
        remember {
            tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing)
        },
): TvFocusSurfaceState {
    val aF by primary.collectIsFocusedAsState()
    val aP by primary.collectIsPressedAsState()
    val bF by secondary.collectIsFocusedAsState()
    val bP by secondary.collectIsPressedAsState()
    val anyFocused = aF || bF
    val anyPressed = aP || bP
    val scale by animateFloatAsState(
        targetValue =
            when {
                anyPressed -> pressedScale.coerceIn(1f, focusedScale)
                anyFocused -> focusedScale
                else -> 1f
            },
        animationSpec = floatSpec,
        label = "tvFocusScale",
    )
    val shadowElevation by animateDpAsState(
        targetValue = if (anyFocused) focusedShadow else normalShadow,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "tvShadow",
    )
    return TvFocusSurfaceState(
        scale = scale,
        shadowElevation = shadowElevation,
        isFocused = anyFocused,
        isPressed = anyPressed,
    )
}

fun Modifier.tvFocusShadowScale(
    shape: Shape,
    scale: Float,
    shadowElevation: Dp,
    spotColor: Color,
    ambientColor: Color,
): Modifier =
    this
        .scale(scale)
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            spotColor = spotColor,
            ambientColor = ambientColor,
        )
