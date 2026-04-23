package com.ottix.tv.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import com.ottix.tv.ui.theme.LocalTenantTheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val brand = LocalTenantTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    if (onClick == null) {
        Box(
            modifier = modifier
                .border(
                    width = 1.dp,
                    color = onSurface.copy(alpha = 0.12f),
                    shape = shape,
                )
                .padding(contentPadding),
        ) {
            content()
        }
    } else {
        val interaction = remember { MutableInteractionSource() }
        val dummy = remember { MutableInteractionSource() }
        val focus =
            rememberTvFocusSurfaceState(
                primary = interaction,
                secondary = dummy,
                focusedScale = 1.07f,
                pressedScale = 1.03f,
            )
        val borderW by animateDpAsState(
            targetValue = if (focus.isFocused) 3.dp else 1.dp,
            animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
            label = "tvCardBorder",
        )
        Box(
            modifier = modifier
                .tvFocusShadowScale(
                    shape = shape,
                    scale = focus.scale,
                    shadowElevation = focus.shadowElevation,
                    spotColor = brand.primaryColor.copy(alpha = 0.4f),
                    ambientColor = Color.Black.copy(alpha = 0.32f),
                )
                .clip(shape)
                .border(
                    width = borderW,
                    color = if (focus.isFocused) primary else onSurface.copy(alpha = 0.14f),
                    shape = shape,
                )
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                )
                .padding(contentPadding),
        ) {
            content()
        }
    }
}
