package com.ottix.app.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import androidx.media3.exoplayer.ExoPlayer
import android.view.KeyEvent as AndroidKeyEvent
import com.ottix.app.core.ui.components.OttErrorPanel
import com.ottix.app.core.ui.components.OttScreenBackground
import com.ottix.app.core.ui.media.RemoteOrDataImage
import com.ottix.app.core.ui.theme.R as UiR

private const val GuidePreviewDebounceMs = 280L

/**
 * Índice del ítem de la lista cuyo centro está más cerca del centro del viewport.
 * Así el borde de selección y el hero siguen el scroll vertical de forma natural.
 */
private fun dominantVisibleItemIndex(listState: LazyListState): Int? {
    val layout = listState.layoutInfo
    val visible = layout.visibleItemsInfo
    if (visible.isEmpty()) return null
    val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
    return visible.minByOrNull { item ->
        val itemCenter = item.offset + item.size / 2
        abs(itemCenter - viewportCenter)
    }?.index
}

@Composable
fun VideoGuideScreen(
    vm: VideoGuideViewModel,
    onOpenGuideFullscreen: (streamUrl: String, channelName: String) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }

    val snackbarHostState = remember { SnackbarHostState() }
    val favoriteMsg by vm.favoriteUserMessage.collectAsStateWithLifecycle()
    LaunchedEffect(favoriteMsg) {
        val m = favoriteMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(m)
        vm.consumeFavoriteUserMessage()
    }

    Box(Modifier.fillMaxSize()) {
        OttScreenBackground(Modifier.fillMaxSize()) {
        when (val s = state) {
            VideoGuideUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is VideoGuideUiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    OttErrorPanel(message = s.message)
                }
            }
            VideoGuideUiState.Empty -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.guide_empty),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
            }
            is VideoGuideUiState.Content -> VideoGuideChannelFirstContent(
                state = s,
                onPrevDay = { vm.loadForDayOffset(-1) },
                onNextDay = { vm.loadForDayOffset(+1) },
                onChannelFocused = vm::onChannelFocused,
                onPlaybackConfirmed = vm::onPlaybackConfirmed,
                onGuidePlaybackState = vm::onGuidePlaybackState,
                onOpenGuideFullscreen = onOpenGuideFullscreen,
                onToggleFavorite = vm::toggleFavorite,
            )
        }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun VideoGuideChannelFirstContent(
    state: VideoGuideUiState.Content,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onChannelFocused: (String) -> Unit,
    onPlaybackConfirmed: (String) -> Unit,
    onGuidePlaybackState: (OttPlaybackState) -> Unit,
    onOpenGuideFullscreen: (streamUrl: String, channelName: String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val focusedChannel = VideoGuideLogic.activeChannel(
        channels = state.channels,
        focusedChannelId = state.focusedChannelId,
        selectedChannelId = null,
    )

    val previewUrlImmediate = focusedChannel?.streamUrl?.takeIf { it.isNotBlank() }
    var previewUrlDebounced by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(focusedChannel?.id, previewUrlImmediate) {
        previewUrlDebounced = null
        if (previewUrlImmediate == null) return@LaunchedEffect
        delay(GuidePreviewDebounceMs)
        previewUrlDebounced = previewUrlImmediate
    }
    val previewUrl = previewUrlDebounced
    val player = rememberOttExoPlayer(
        streamUrl = previewUrl,
        onPlaybackState = onGuidePlaybackState,
        debugLabel = "guide_preview",
    )

    val listState = rememberLazyListState()
    var lastTappedChannelId by remember { mutableStateOf<String?>(null) }
    val channelsRef = rememberUpdatedState(state.channels)
    val inputModeManager = LocalInputModeManager.current
    LaunchedEffect(state.selectedDate) {
        if (state.channels.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(listState, state.selectedDate, inputModeManager.inputMode) {
        if (inputModeManager.inputMode != InputMode.Touch) return@LaunchedEffect
        snapshotFlow {
            val idx = dominantVisibleItemIndex(listState) ?: return@snapshotFlow null
            val list = channelsRef.value
            if (idx !in list.indices) null else list[idx].id
        }
            .distinctUntilChanged()
            .collect { id ->
                if (id != null) {
                    onChannelFocused(id)
                }
            }
    }
    LaunchedEffect(state.focusedChannelId) {
        if (lastTappedChannelId != state.focusedChannelId) {
            lastTappedChannelId = null
        }
    }

    fun openFullscreen(channel: VideoGuideChannelUi) {
        val url = channel.streamUrl?.takeIf { it.isNotBlank() } ?: return
        onPlaybackConfirmed(channel.id)
        onOpenGuideFullscreen(url, channel.name)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.guide_screen_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DateChip(text = stringResource(R.string.guide_prev_day), onClick = onPrevDay)
            Text(
                text = state.selectedDate,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
            DateChip(text = stringResource(R.string.guide_next_day), onClick = onNextDay)
        }

        VideoGuideHero(
            channel = focusedChannel,
            nowMs = state.nowMs,
            player = player,
            previewStreamUrl = previewUrl,
            previewStreamUrlImmediate = previewUrlImmediate,
            onWatchChannel = { focusedChannel?.let { openFullscreen(it) } },
            isFavorite = focusedChannel?.let { state.favoriteChannelIds.contains(it.id) } == true,
            onFavoriteClick = focusedChannel?.let { ch ->
                { onToggleFavorite(ch.id) }
            },
        )

        Text(
            text = stringResource(R.string.guide_channel_list_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.guide_list_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = state.channels,
                key = { it.id },
            ) { channel ->
                val focused = channel.id == state.focusedChannelId
                val lastConfirmed = channel.id == state.selectedChannelId
                GuideChannelRowItem(
                    channel = channel,
                    focused = focused,
                    lastConfirmed = lastConfirmed,
                    isFavorite = state.favoriteChannelIds.contains(channel.id),
                    onFavoriteClick = { onToggleFavorite(channel.id) },
                    onChannelFocused = {
                        onChannelFocused(channel.id)
                        if (lastTappedChannelId != channel.id) {
                            lastTappedChannelId = null
                        }
                    },
                    onChannelTap = {
                        if (lastTappedChannelId == channel.id && focused) {
                            openFullscreen(channel)
                            lastTappedChannelId = null
                        } else {
                            onChannelFocused(channel.id)
                            lastTappedChannelId = channel.id
                        }
                    },
                    onConfirmPlayback = { openFullscreen(channel) },
                )
            }
        }
    }
}

@Composable
private fun GuideChannelRowItem(
    channel: VideoGuideChannelUi,
    focused: Boolean,
    lastConfirmed: Boolean,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onChannelFocused: () -> Unit,
    onChannelTap: () -> Unit,
    onConfirmPlayback: () -> Unit,
) {
    val onFocusStable = remember(channel.id) { { onChannelFocused() } }
    ChannelGuideRow(
        channel = channel,
        focused = focused,
        lastConfirmed = lastConfirmed,
        isFavorite = isFavorite,
        onFavoriteClick = onFavoriteClick,
        onFocus = onFocusStable,
        onClick = onChannelTap,
        onConfirmPlayback = onConfirmPlayback,
    )
}

@Composable
private fun ChannelGuideRow(
    channel: VideoGuideChannelUi,
    focused: Boolean,
    lastConfirmed: Boolean,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onConfirmPlayback: () -> Unit,
) {
    val rowShape = RoundedCornerShape(14.dp)
    val rowBorderModifier: Modifier =
        if (focused) {
            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, rowShape)
        } else if (lastConfirmed) {
            Modifier.border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                rowShape,
            )
        } else {
            Modifier
        }
    val scale = if (focused) 1.02f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(rowShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (focused) 0.42f else 0.22f))
            .then(rowBorderModifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .focusable()
                .onFocusChanged { f -> if (f.isFocused) onFocus() }
                .onKeyEvent { keyEvent ->
                    if (!focused) return@onKeyEvent false
                    val native = keyEvent.nativeKeyEvent
                    if (native.action == AndroidKeyEvent.ACTION_DOWN) {
                        when (native.keyCode) {
                            AndroidKeyEvent.KEYCODE_ENTER,
                            AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                            AndroidKeyEvent.KEYCODE_DPAD_CENTER -> {
                                onConfirmPlayback()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.3f)),
            ) {
                val poster = channel.posterUrl
                if (!poster.isNullOrBlank()) {
                    RemoteOrDataImage(
                        url = poster,
                        contentDescription = channel.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        maxDecodeSidePx = 200,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = channel.currentProgramme?.title ?: stringResource(R.string.guide_row_no_programme),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(UiR.string.channel_favorite_toggle_cd),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            modifier = Modifier.width(24.dp),
        )
    }
}

@Composable
private fun VideoGuideHero(
    channel: VideoGuideChannelUi?,
    nowMs: Long,
    player: ExoPlayer,
    previewStreamUrl: String?,
    previewStreamUrlImmediate: String?,
    onWatchChannel: () -> Unit,
    isFavorite: Boolean,
    onFavoriteClick: (() -> Unit)?,
) {
    val ch = channel
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .aspectRatio(16f / 9f)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
    ) {
            val imageUrl = if (ch != null) {
                VideoGuideLogic.resolveHeroImageUrl(ch.currentProgramme, ch.posterUrl)
            } else {
                null
            }
            if (!previewStreamUrl.isNullOrBlank()) {
                VideoPlayerComposable(
                    player = player,
                    streamUrl = previewStreamUrl,
                    modifier = Modifier.fillMaxSize(),
                    isFullscreen = false,
                    mute = true,
                    showFullscreenButton = false,
                    keepScreenOnWhilePlaying = false,
                    onFullscreenChange = { },
                )
            } else if (!imageUrl.isNullOrBlank()) {
                RemoteOrDataImage(
                    url = imageUrl,
                    contentDescription = ch?.name ?: stringResource(R.string.guide_hero_image_cd),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    maxDecodeSidePx = 1280,
                )
            }
            if (!previewStreamUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)),
                            ),
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.82f)),
                            ),
                        ),
                )
            }
            if (ch != null && onFavoriteClick != null) {
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(UiR.string.channel_favorite_toggle_cd),
                        tint = Color.White,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.guide_now_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                if (ch == null) {
                    Text(
                        text = stringResource(R.string.guide_no_channel),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                } else {
                    val prog = ch.currentProgramme
                    Text(
                        text = prog?.title ?: stringResource(R.string.guide_no_current_programme),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.guide_hero_channel_line, ch.name, ch.slug),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    prog?.let { p ->
                        val schedule = listOfNotNull(p.startTime, p.endTime).joinToString(" — ")
                        if (schedule.isNotBlank()) {
                            Text(
                                text = schedule,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.75f),
                            )
                        }
                        LinearProgressIndicator(
                            progress = { VideoGuideLogic.calculateProgress(p, nowMs) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.White.copy(alpha = 0.2f),
                        )
                    }
                    ch.nextProgramme?.let { next ->
                        Text(
                            text = stringResource(R.string.guide_next_programme, next.title),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onWatchChannel,
                        enabled = ch != null && !previewStreamUrlImmediate.isNullOrBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(stringResource(R.string.guide_watch_channel))
                    }
                }
            }
    }
}

@Composable
private fun DateChip(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
