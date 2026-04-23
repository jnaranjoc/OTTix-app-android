package com.ottix.tv.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.tv.ui.theme.LocalTenantTheme
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.ottix.app.core.network.DataUriCoilModel
import com.ottix.app.domain.model.Channel
import com.ottix.tv.R
import android.view.KeyEvent as AndroidKeyEvent

private val FavoriteStarActive = Color(0xFFFFF59D)
private val FavoriteStarIdle = Color.White.copy(alpha = 0.48f)

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TvChannelCard(
    channel: Channel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(12.dp)
    val mainInteraction = remember { MutableInteractionSource() }
    val inertInteraction = remember { MutableInteractionSource() }
    val focusState =
        rememberTvFocusSurfaceState(
            primary = mainInteraction,
            secondary = inertInteraction,
            focusedScale = 1.06f,
            pressedScale = 1.03f,
            focusedShadow = 22.dp,
            normalShadow = 3.dp,
        )
    val mainFocused by mainInteraction.collectIsFocusedAsState()
    val starEmphasized = isFavorite || (onToggleFavorite != null && mainFocused)
    val starSizeSp by animateFloatAsState(
        targetValue = if (starEmphasized) 31f else 25f,
        animationSpec = tween(TvFocusAnimMs, easing = TvFocusEasing),
        label = "tvStarSize",
    )
    val favPulse by animateFloatAsState(
        targetValue = if (isFavorite) 1.1f else 1f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        label = "favPulse",
    )
    val brand = LocalTenantTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val borderW by animateDpAsState(
        targetValue = if (focusState.isFocused) 2.dp else 1.dp,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "cardBorder",
    )
    val ctx = LocalContext.current
    val img = channel.bannerUrl?.takeIf { it.isNotBlank() } ?: channel.posterUrl
    val coilModel = remember(img) { DataUriCoilModel.toCoilData(img) }
    val imageRequest =
        remember(ctx, coilModel, img) {
            ImageRequest.Builder(ctx)
                .data(coilModel ?: img)
                .crossfade(true)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    val playLabel = stringResource(R.string.tv_channel_play_cd, channel.name)
    val favAddLabel = stringResource(R.string.tv_favorite_add_cd)
    val favRemoveLabel = stringResource(R.string.tv_favorite_remove_cd)
    var longPressConsumed by remember { mutableStateOf(false) }
    val starColor =
        when {
            isFavorite -> FavoriteStarActive
            mainFocused && onToggleFavorite != null -> Color.White.copy(alpha = 0.92f)
            else -> FavoriteStarIdle
        }
    val starGlyphSp = starSizeSp * favPulse

    Box(
        modifier = modifier
            .width(280.dp)
            .height(158.dp)
            .tvFocusShadowScale(
                shape = shape,
                scale = focusState.scale,
                shadowElevation = focusState.shadowElevation,
                spotColor =
                    if (focusState.isFocused) {
                        Color.White.copy(alpha = 0.35f)
                    } else {
                        brand.primaryColor.copy(alpha = 0.32f)
                    },
                ambientColor = Color.Black.copy(alpha = 0.42f),
            )
            .clip(shape)
            .border(
                width = borderW,
                color =
                    if (focusState.isFocused) {
                        Color.White.copy(alpha = 0.55f)
                    } else {
                        onSurface.copy(alpha = 0.08f)
                    },
                shape = shape,
            )
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .fillMaxHeight()
                .semantics {
                    contentDescription =
                        if (onToggleFavorite != null) {
                            "$playLabel. ${if (isFavorite) favRemoveLabel else favAddLabel} (mantener pulsado)"
                        } else {
                            playLabel
                        }
                }
                .combinedClickable(
                    interactionSource = mainInteraction,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onToggleFavorite,
                )
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    val isOkKey =
                        native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                            native.keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
                            native.keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
                    if (!isOkKey || onToggleFavorite == null) return@onPreviewKeyEvent false

                    when (native.action) {
                        AndroidKeyEvent.ACTION_DOWN -> {
                            val repeatCount = native.repeatCount
                            // En TV, mantener OK suele llegar como KeyDown repetido (repeatCount > 0)
                            if (repeatCount > 0 && !longPressConsumed) {
                                longPressConsumed = true
                                onToggleFavorite.invoke()
                                return@onPreviewKeyEvent true
                            }
                            false
                        }
                        AndroidKeyEvent.ACTION_UP -> {
                            longPressConsumed = false
                            false
                        }
                        else -> false
                    }
                },
        ) {
            if (!img.isNullOrBlank()) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        primary.copy(alpha = 0.55f),
                                        brand.accentColor.copy(alpha = 0.25f),
                                        Color(0xFF0F172A).copy(alpha = 0.92f),
                                    ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors =
                                        listOf(
                                            Color.White.copy(alpha = 0.14f),
                                            Color.White.copy(alpha = 0.04f),
                                        ),
                                ),
                            )
                            .padding(horizontal = 22.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = channel.name.take(2).uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.95f),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )

            if (isFavorite || (onToggleFavorite != null && mainFocused)) {
                Text(
                    text = if (isFavorite) "\u2605" else "\u2606",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    fontSize = starGlyphSp.sp,
                    color = starColor,
                )
            }

            if (onToggleFavorite != null && mainFocused) {
                Text(
                    text = if (isFavorite) "Mantener OK para quitar" else "Mantener OK para favorito",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = channel.name,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF8FAFC),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
