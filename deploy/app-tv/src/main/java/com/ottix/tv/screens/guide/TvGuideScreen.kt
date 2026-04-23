package com.ottix.tv.screens.guide

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.VideoGuideChannel
import com.ottix.tv.R
import com.ottix.tv.components.TvEmptyState
import com.ottix.tv.components.TvFocusAnimMs
import com.ottix.tv.components.TvFocusEasing
import com.ottix.tv.components.TvPill
import com.ottix.tv.ui.theme.LocalTenantTheme
import com.ottix.tv.components.rememberTvFocusSurfaceState
import com.ottix.tv.components.tvFocusShadowScale
import com.ottix.tv.di.TvDependencies
import com.ottix.tv.guide.currentProgramme
import com.ottix.tv.guide.nextProgramme
import com.ottix.tv.guide.toPlayableChannel
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvGuideScreen(
    dependencies: TvDependencies,
    onOpenChannel: (Channel) -> Unit,
    /** Pestaña Guía (barra superior) para DPAD ↑ desde el primer control útil. */
    tabsUpFocusRequester: FocusRequester? = null,
) {
    val vm: TvGuideViewModel = viewModel(factory = TvGuideViewModel.factory(dependencies))
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.loadInitial()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .padding(top = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.tv_guide_title),
            modifier = Modifier.padding(horizontal = 48.dp),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        when (val s = state) {
            TvGuideUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is TvGuideUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = s.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TvPill(
                        label = stringResource(R.string.tv_home_retry),
                        onClick = vm::retry,
                        modifier = Modifier.padding(top = 20.dp),
                        upFocusRequester = tabsUpFocusRequester,
                    )
                }
            }

            is TvGuideUiState.Content -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 48.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvPill(
                        label = stringResource(R.string.tv_guide_prev_day),
                        onClick = { vm.shiftDay(-1) },
                        upFocusRequester = tabsUpFocusRequester,
                    )
                    Text(
                        text = formatDisplayDate(s.isoDate),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TvPill(
                        label = stringResource(R.string.tv_guide_next_day),
                        onClick = { vm.shiftDay(1) },
                        upFocusRequester = tabsUpFocusRequester,
                    )
                }

                if (s.channels.isEmpty()) {
                    TvEmptyState(
                        title = stringResource(R.string.tv_guide_empty_title),
                        message = stringResource(R.string.tv_guide_empty_message),
                        modifier = Modifier.padding(horizontal = 48.dp),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(
                            items = s.channels,
                            key = { it.id },
                        ) { ch ->
                            TvGuideChannelRow(
                                channel = ch,
                                nowMs = s.nowMs,
                                isFavorite = s.favoriteChannelIds.contains(ch.id),
                                showFavorite = s.isAuthenticated,
                                onPlay = {
                                    ch.toPlayableChannel()?.let(onOpenChannel)
                                },
                                onToggleFavorite = {
                                    vm.toggleFavorite(ch.id, !s.favoriteChannelIds.contains(ch.id))
                                },
                                hasStream = ch.toPlayableChannel() != null,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvGuideChannelRow(
    channel: VideoGuideChannel,
    nowMs: Long,
    isFavorite: Boolean,
    showFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    hasStream: Boolean,
) {
    val now = currentProgramme(channel.programmes, nowMs)
    val next = nextProgramme(channel.programmes, nowMs)
    val shape = RoundedCornerShape(14.dp)
    val mainInteraction = remember { MutableInteractionSource() }
    val starInteraction = remember { MutableInteractionSource() }
    val inert = remember { MutableInteractionSource() }
    val focusState =
        rememberTvFocusSurfaceState(
            primary = mainInteraction,
            secondary = if (showFavorite) starInteraction else inert,
            focusedScale = 1.09f,
            pressedScale = 1.055f,
        )
    val starFocused by starInteraction.collectIsFocusedAsState()
    val starEmphasized = isFavorite || starFocused
    val starSizeSp by animateFloatAsState(
        targetValue = if (starEmphasized) 30f else 24f,
        animationSpec = tween(TvFocusAnimMs, easing = TvFocusEasing),
        label = "guideStar",
    )
    val brand = LocalTenantTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val borderW by animateDpAsState(
        targetValue = if (focusState.isFocused) 3.dp else 1.dp,
        animationSpec = tween(durationMillis = TvFocusAnimMs, easing = TvFocusEasing),
        label = "guideRowBorder",
    )
    val playLabel = stringResource(R.string.tv_channel_play_cd, channel.name)
    val favAddLabel = stringResource(R.string.tv_favorite_add_cd)
    val favRemoveLabel = stringResource(R.string.tv_favorite_remove_cd)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 108.dp)
            .tvFocusShadowScale(
                shape = shape,
                scale = focusState.scale,
                shadowElevation = focusState.shadowElevation,
                spotColor = brand.primaryColor.copy(alpha = 0.45f),
                ambientColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(shape)
            .border(
                width = borderW,
                color = if (focusState.isFocused) primary else onSurface.copy(alpha = 0.14f),
                shape = shape,
            )
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = playLabel }
                    .clickable(
                        interactionSource = mainInteraction,
                        indication = null,
                        enabled = hasStream,
                        onClick = onPlay,
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.tv_guide_now_line,
                        now?.title ?: stringResource(R.string.tv_guide_no_programme),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.tv_guide_next_line,
                        next?.title ?: stringResource(R.string.tv_guide_no_programme),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!hasStream) {
                    Text(
                        text = stringResource(R.string.tv_guide_no_stream),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                    )
                }
            }
            if (showFavorite) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .fillMaxHeight()
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .semantics {
                            contentDescription = if (isFavorite) favRemoveLabel else favAddLabel
                        }
                        .clickable(
                            interactionSource = starInteraction,
                            indication = null,
                            onClick = onToggleFavorite,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isFavorite) "\u2605" else "\u2606",
                        fontSize = starSizeSp.sp,
                        color =
                            when {
                                isFavorite -> Color(0xFFFFE082)
                                starFocused -> Color.White.copy(alpha = 0.92f)
                                else -> Color.White.copy(alpha = 0.55f)
                            },
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun formatDisplayDate(iso: String): String {
    val p = iso.split("-")
    if (p.size != 3) return iso
    return String.format(Locale.getDefault(), "%s-%s-%s", p[2], p[1], p[0])
}
