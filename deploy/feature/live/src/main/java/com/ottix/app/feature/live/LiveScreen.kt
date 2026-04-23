package com.ottix.app.feature.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.util.Log
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.ui.input.InputMode
import androidx.navigation.NavController
import android.net.Uri
import com.ottix.app.core.ui.components.CategoryChip
import com.ottix.app.core.ui.components.GradientOverlayBottomScrim
import com.ottix.app.core.ui.components.LiveBadge
import com.ottix.app.core.ui.components.OttErrorPanel
import com.ottix.app.core.ui.components.OttScreenBackground
import com.ottix.app.core.ui.components.OttSearchBar
import com.ottix.app.core.ui.components.OttShimmerCard
import com.ottix.app.core.ui.media.RemoteOrDataImage
import com.ottix.app.core.ui.theme.OttSpacing
import com.ottix.app.core.ui.theme.R as UiR
import com.ottix.app.domain.common.UiState
import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.EpgEntry
import androidx.media3.exoplayer.ExoPlayer

private val LiveListLogoSize = 52.dp
private const val LivePreviewDebounceMs = 280L

/** Ítem cuyo centro está más cerca del centro del viewport (misma idea que Guía Video). */
private fun liveDominantVisibleItemIndex(listState: LazyListState): Int? {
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
fun LiveScreen(
    vm: LiveViewModel,
    initialChannelId: String,
    navController: NavController,
    onBackToHome: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val selectedChannel by vm.selectedChannel.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    LaunchedEffect(initialChannelId) { vm.load(initialChannelId) }

    LaunchedEffect(Unit) {
        vm.openPlayerEvent.collect { channel ->
            Log.d(OTTIX_PLAYER_LOG_TAG, "openPlayerEvent → navigate fullscreen channelId=${channel.id}")
            val payload = LiveFullscreenNav.encodeStreamUrl(channel.streamUrl)
            navController.navigate(
                "main/live/fullscreen/$payload?channelName=${Uri.encode(channel.name)}",
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val favoriteMsg by vm.favoriteUserMessage.collectAsStateWithLifecycle()
    LaunchedEffect(favoriteMsg) {
        val m = favoriteMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(m)
        vm.consumeFavoriteUserMessage()
    }

    Box(Modifier.fillMaxSize()) {
        OttScreenBackground(Modifier.fillMaxSize()) {
        when (state) {
            UiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(OttSpacing.lg),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OttShimmerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    )
                    CircularProgressIndicator(
                        modifier = Modifier.padding(top = OttSpacing.lg),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.live_syncing),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.padding(top = OttSpacing.sm),
                    )
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    OttErrorPanel(message = (state as UiState.Error).message)
                }
            }
            is UiState.Success -> {
                val data = (state as UiState.Success<LiveUi>).data
                val favoriteIds = data.favoriteChannelIds
                val filtered = when {
                    query.isNotBlank() -> vm.searchLocal(query)
                    else -> vm.filterByCategory(selectedCategory)
                }
                LaunchedEffect(selectedCategory, query, data.channels) {
                    vm.syncSelectionToFilteredChannels(filtered)
                }

                val headerChannel = selectedChannel
                val previewUrlImmediate = headerChannel?.streamUrl?.takeIf { it.isNotBlank() }
                var previewUrlDebounced by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(headerChannel?.id, previewUrlImmediate) {
                    previewUrlDebounced = null
                    if (previewUrlImmediate == null) return@LaunchedEffect
                    delay(LivePreviewDebounceMs)
                    previewUrlDebounced = previewUrlImmediate
                }
                val previewUrl = previewUrlDebounced
                val previewPlayer = rememberOttExoPlayer(
                    streamUrl = previewUrl,
                    onPlaybackState = vm::onPlayerPlaybackState,
                    debugLabel = "live_preview",
                )

                val focusedEpg = headerChannel?.let { vm.epgEntryFor(it.id) }
                val epgLine = headerChannel?.let { vm.epgLineFor(it.id) }
                val listState = rememberLazyListState()
                val filteredRef = rememberUpdatedState(filtered)
                val inputModeManager = LocalInputModeManager.current
                val isTouchMode = inputModeManager.inputMode == InputMode.Touch
                val selectedId = headerChannel?.id
                LaunchedEffect(listState, selectedCategory, query, inputModeManager.inputMode) {
                    if (inputModeManager.inputMode != InputMode.Touch) return@LaunchedEffect
                    snapshotFlow {
                        val idx = liveDominantVisibleItemIndex(listState) ?: return@snapshotFlow null
                        val list = filteredRef.value
                        if (idx !in list.indices) null else list[idx]
                    }
                        .distinctUntilChanged()
                        .collect { ch ->
                            if (ch != null) {
                                vm.selectChannel(ch)
                            }
                        }
                }
                LaunchedEffect(selectedId, filtered.size) {
                    if (isTouchMode) return@LaunchedEffect
                    val focusId = selectedId ?: return@LaunchedEffect
                    val idx = filtered.indexOfFirst { it.id == focusId }
                    if (idx >= 0) listState.animateScrollToItem(idx)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = onBackToHome) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_content_description),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.live_screen_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    LivePlayerHeroEmbedded(
                        previewChannel = headerChannel,
                        previewEpg = focusedEpg,
                        epgLine = epgLine,
                        player = previewPlayer,
                        previewStreamUrl = previewUrl,
                        onConfirmPlayback = { vm.onWatchChannelButtonClicked() },
                        canConfirm = headerChannel != null && headerChannel.streamUrl.isNotBlank(),
                        isFavorite = headerChannel?.let { favoriteIds.contains(it.id) } == true,
                        onFavoriteClick = headerChannel?.let { ch ->
                            { vm.toggleFavorite(ch.id) }
                        },
                    )
                    OttSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = stringResource(R.string.live_search_channels),
                        modifier = Modifier.padding(vertical = OttSpacing.sm),
                    )
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        data.categoryOptions.forEach { cat ->
                            val label =
                                if (cat == "ALL") stringResource(R.string.live_category_all) else cat
                            CategoryChip(
                                label = label,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(OttSpacing.xl),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.live_category_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = OttSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(OttSpacing.sm),
                        ) {
                            items(
                                items = filtered,
                                key = { it.id },
                            ) { ch ->
                                        val isFocused = ch.id == selectedId
                                        val isPlaying = ch.id == data.playbackChannelId
                                        LiveChannelRowItem(
                                            channel = ch,
                                            focused = isFocused,
                                            isPlaying = isPlaying,
                                            allowFocusEvents = !isTouchMode,
                                            epgLine = vm.epgLineFor(ch.id),
                                            isFavorite = favoriteIds.contains(ch.id),
                                            onFavoriteClick = { vm.toggleFavorite(ch.id) },
                                            onFocusChannel = { vm.onChannelFocused(ch) },
                                            onChannelTap = { vm.onChannelClicked(ch) },
                                            onConfirmIfFocused = { vm.onChannelRowActivate(ch) },
                                        )
                            }
                        }
                    }
                }
            }
        }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun LiveChannelRowItem(
    channel: Channel,
    focused: Boolean,
    isPlaying: Boolean,
    allowFocusEvents: Boolean,
    epgLine: String?,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onFocusChannel: () -> Unit,
    onChannelTap: () -> Unit,
    onConfirmIfFocused: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val scale = if (focused) 1.02f else 1f
    val borderMod = when {
        focused -> Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, shape)
        isPlaying -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), shape)
        else -> Modifier
    }
    val poster = channel.posterUrl?.takeIf { it.isNotBlank() }
    val banner = channel.bannerUrl?.takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .then(borderMod)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (focused) 0.55f else 0.32f))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .focusable(enabled = allowFocusEvents)
                    .onFocusChanged { f -> if (allowFocusEvents && f.isFocused) onFocusChannel() }
                    .onKeyEvent { keyEvent ->
                        if (!allowFocusEvents) return@onKeyEvent false
                        val native = keyEvent.nativeKeyEvent
                        if (native.action == AndroidKeyEvent.ACTION_DOWN) {
                            when (native.keyCode) {
                                AndroidKeyEvent.KEYCODE_ENTER,
                                AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                                AndroidKeyEvent.KEYCODE_DPAD_CENTER -> {
                                    onConfirmIfFocused()
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .clickable(onClick = onChannelTap),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .height(LiveListLogoSize)
                        .width(LiveListLogoSize)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.35f)),
                ) {
                    val img = banner ?: poster
                    if (!img.isNullOrBlank()) {
                        RemoteOrDataImage(
                            url = img,
                            contentDescription = channel.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            maxDecodeSidePx = 280,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = channel.name.take(2).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(OttSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (channel.isLive) LiveBadge()
                    }
                    channel.category?.let { cat ->
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    epgLine?.let { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.heightIn(min = 28.dp),
                        )
                    }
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
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@Composable
private fun LivePlayerHeroEmbedded(
    previewChannel: Channel?,
    previewEpg: EpgEntry?,
    epgLine: String?,
    player: ExoPlayer,
    previewStreamUrl: String?,
    onConfirmPlayback: () -> Unit,
    canConfirm: Boolean,
    isFavorite: Boolean,
    onFavoriteClick: (() -> Unit)?,
) {
    val density = LocalDensity.current
    val bannerDecodePx = with(density) { 1080.dp.roundToPx() }.coerceIn(720, 2160)
    val ch = previewChannel
    val staticImageUrl = ch?.bannerUrl?.takeIf { it.isNotBlank() }
        ?: ch?.posterUrl?.takeIf { it.isNotBlank() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .aspectRatio(16f / 9f)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
    ) {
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
            } else if (!staticImageUrl.isNullOrBlank()) {
                RemoteOrDataImage(
                    url = staticImageUrl,
                    contentDescription = ch?.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    maxDecodeSidePx = bannerDecodePx,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.85f),
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ch?.let { c ->
                        Text(
                            text = c.name.take(3).uppercase(),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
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

            GradientOverlayBottomScrim(bottomAlpha = 0.92f)
            if (previewChannel != null && onFavoriteClick != null) {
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
                    .padding(horizontal = OttSpacing.lg, vertical = OttSpacing.md),
                verticalArrangement = Arrangement.spacedBy(OttSpacing.sm),
            ) {
            previewChannel?.let { ch ->
                Text(
                    text = ch.name,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(OttSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ch.category?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                    if (ch.isLive) {
                        LiveBadge()
                    }
                }
                epgLine?.let { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (epgLine.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.live_guide_video_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val progress = ((previewEpg?.progressPercent ?: 0).coerceIn(0, 100)) / 100f
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onConfirmPlayback,
                    enabled = canConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(stringResource(R.string.live_play_focused_channel))
                }
            }
            }
    }
}
