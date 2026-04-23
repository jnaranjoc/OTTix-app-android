package com.ottix.tv.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.tv.ui.theme.LocalTenantTheme

/**
 * Navegación superior tipo OTT premium: tabs limpias, foco claro y animación suave.
 * Usa color dinámico por tenant (LocalTenantTheme) para no hardcodear marca.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    val shape = RoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }
    val dummy = remember { MutableInteractionSource() }
    val focus =
        rememberTvFocusSurfaceState(
            primary = interaction,
            secondary = dummy,
            focusedScale = 1.055f,
            pressedScale = 1.015f,
            focusedShadow = 14.dp,
            normalShadow = 0.dp,
        )
    val brand = LocalTenantTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val borderW by animateDpAsState(
        targetValue = if (focus.isFocused) 0.8.dp else 0.dp,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "tabBorder",
    )
    val targetBorderColor =
        when {
            focus.isFocused -> brand.accentColor.copy(alpha = 0.54f)
            else -> Color.Transparent
        }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "tabBorderColor",
    )
    val targetGlowAlpha =
        when {
            focus.isFocused && selected -> 0.52f
            focus.isFocused -> 0.38f
            else -> 0.22f
        }
    val glowAlpha by animateFloatAsState(
        targetValue = targetGlowAlpha,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "tabGlow",
    )
    val bg: Brush =
        when {
            focus.isFocused && selected ->
                Brush.horizontalGradient(
                    listOf(
                        primary.copy(alpha = 0.34f),
                        brand.accentColor.copy(alpha = 0.28f),
                    ),
                )
            focus.isFocused ->
                Brush.horizontalGradient(
                    listOf(
                        brand.accentColor.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                )
            selected ->
                Brush.horizontalGradient(
                    listOf(
                        primary.copy(alpha = 0.22f),
                        primary.copy(alpha = 0.14f),
                    ),
                )
            else ->
                Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.03f),
                        Color.White.copy(alpha = 0.01f),
                    ),
                )
        }
    val targetLabelColor: Color =
        when {
            focus.isFocused || selected -> Color(0xFFF8FAFC)
            else -> onSurface.copy(alpha = 0.72f)
        }
    val labelColor by animateColorAsState(
        targetValue = targetLabelColor,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "tabLabelColor",
    )
    val fontWeight =
        if (selected || focus.isFocused) FontWeight.SemiBold else FontWeight.Medium
    var m = modifier
    if (focusRequester != null) {
        m = m.focusRequester(focusRequester)
    }
    Box(
        modifier = m
            .defaultMinSize(minHeight = 36.dp, minWidth = 90.dp)
            .tvFocusShadowScale(
                shape = shape,
                scale = focus.scale,
                shadowElevation = focus.shadowElevation,
                spotColor =
                    if (focus.isFocused) {
                        brand.accentColor.copy(alpha = glowAlpha)
                    } else {
                        brand.primaryColor.copy(alpha = glowAlpha)
                    },
                ambientColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(shape)
            .then(
                if (borderW > 0.dp) {
                    Modifier.border(borderW, borderColor, shape)
                } else {
                    Modifier
                },
            )
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = fontWeight,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
