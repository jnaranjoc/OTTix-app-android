package com.ottix.tv.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.tv.ui.theme.LocalTenantTheme

/**
 * Píldora TV. [heroCta] usa mayor contraste y escala para el CTA del hero.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    heroCta: Boolean = false,
) {
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }
    val dummy = remember { MutableInteractionSource() }
    val focus =
        rememberTvFocusSurfaceState(
            primary = interaction,
            secondary = dummy,
            focusedScale = if (heroCta) 1.05f else 1.06f,
            pressedScale = if (heroCta) 1.03f else 1.03f,
            focusedShadow = if (heroCta) 12.dp else 14.dp,
            normalShadow = 2.dp,
        )
    val brand = LocalTenantTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val borderW by animateDpAsState(
        targetValue = if (focus.isFocused) 2.dp else 1.dp,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "pillBorder",
    )
    val borderColor =
        when {
            !enabled -> onSurface.copy(alpha = 0.12f)
            focus.isFocused -> if (heroCta) Color.White.copy(alpha = 0.95f) else primary
            else -> onSurface.copy(alpha = if (heroCta) 0.1f else 0.2f)
        }
    val bg: Brush =
        if (!enabled) {
            Brush.horizontalGradient(
                listOf(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                ),
            )
        } else if (heroCta) {
            Brush.horizontalGradient(
                listOf(
                    Color(0xFFF8FAFC).copy(alpha = 0.98f),
                    Color(0xFFE2E8F0).copy(alpha = 0.94f),
                ),
            )
        } else {
            Brush.horizontalGradient(
                listOf(
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.58f),
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                ),
            )
        }
    val textColor =
        when {
            !enabled -> onSurface.copy(alpha = 0.38f)
            heroCta -> Color(0xFF0F172A)
            else -> MaterialTheme.colorScheme.onSurface
        }
    val textStyle =
        if (heroCta) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.titleMedium
        }
    val padH = if (heroCta) 22.dp else 22.dp
    val padV = if (heroCta) 12.dp else 14.dp

    var chain = modifier
    if (focusRequester != null) {
        chain = chain.focusRequester(focusRequester)
    }
    if (downFocusRequester != null || upFocusRequester != null) {
        val downT = downFocusRequester
        val upT = upFocusRequester
        chain =
            chain.focusProperties {
                if (downT != null) down = downT
                if (upT != null) up = upT
            }
    }
    Box(
        modifier = chain
            .tvFocusShadowScale(
                shape = shape,
                scale = if (enabled) focus.scale else 1f,
                shadowElevation = if (enabled) focus.shadowElevation else 2.dp,
                spotColor =
                    if (heroCta) {
                        brand.accentColor.copy(alpha = 0.55f)
                    } else {
                        brand.primaryColor.copy(alpha = 0.45f)
                    },
                ambientColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(shape)
            .border(borderW, borderColor, shape)
            .background(bg, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = padH, vertical = padV),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = textStyle,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
