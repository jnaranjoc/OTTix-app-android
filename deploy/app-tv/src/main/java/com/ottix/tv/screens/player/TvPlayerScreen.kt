package com.ottix.tv.screens.player

import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.ui.PlayerView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.ottix.app.core.network.HlsPlaybackUrl
import com.ottix.tv.BuildConfig
import com.ottix.tv.R
import com.ottix.tv.components.TvPill
import kotlinx.coroutines.delay
import kotlin.math.max

private const val TAG = "OttixTvPlayer"
private const val OVERLAY_HIDE_MS = 5_500L
private const val SEEK_BACK_MS = 10_000L
private const val SEEK_FORWARD_MS = 15_000L

private fun log(message: String) {
    if (BuildConfig.DEBUG) {
        Log.d(TAG, message)
    }
}

private fun formatTime(ms: Long): String {
    if (ms < 0) return "--:--"
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

/** Solo DEBUG: diagnóstico de pista de vídeo vs audio (p. ej. vídeo desaparece, audio sigue). */
private fun logTrackSelection(tag: String, player: Player) {
    if (!BuildConfig.DEBUG) return
    val groups = player.currentTracks.groups
    val parts =
        groups.map { group ->
            val typeLabel =
                when (group.type) {
                    C.TRACK_TYPE_VIDEO -> "VIDEO"
                    C.TRACK_TYPE_AUDIO -> "AUDIO"
                    C.TRACK_TYPE_TEXT -> "TEXT"
                    else -> "t=${group.type}"
                }
            val selected =
                (0 until group.length).filter { group.isTrackSelected(it) }.joinToString(",")
            "$typeLabel[sel=$selected/${group.length}]"
        }
    Log.d(TAG, "$tag tracks: ${parts.joinToString(" | ")}")
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvPlayerScreen(
    streamUrl: String,
    channelName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var error by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }

    var showTopBar by remember { mutableStateOf(false) }
    var showTransport by remember { mutableStateOf(false) }
    var idleReset by remember { mutableIntStateOf(0) }

    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(C.TIME_UNSET) }
    var isPlayingState by remember { mutableStateOf(false) }

    /** Fuerza recreación del [PlayerView] (nueva superficie) si el vídeo se cae y el audio sigue. */
    var surfaceRecoveryKey by remember { mutableIntStateOf(0) }

    val requestSurfaceRebind =
        rememberUpdatedState(
            newValue = {
                surfaceRecoveryKey++
                log("PlayerView surface rebind key=$surfaceRecoveryKey")
            },
        )

    val rootFocus = remember { FocusRequester() }
    val backFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }

    val player =
        remember {
            ExoPlayer.Builder(context).build().apply {
                val exo = this
                addListener(
                    object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            buffering =
                                playbackState == Player.STATE_BUFFERING && playWhenReady
                            if (playbackState == Player.STATE_READY) {
                                buffering = false
                                error = false
                            }
                            log("onPlaybackStateChanged state=$playbackState buffering=$buffering")
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            isPlayingState = isPlaying
                            if (isPlaying) buffering = false
                            log("onIsPlayingChanged playing=$isPlaying")
                        }

                        override fun onVideoSizeChanged(videoSize: VideoSize) {
                            log(
                                "onVideoSizeChanged ${videoSize.width}x${videoSize.height} " +
                                    "par=${videoSize.pixelWidthHeightRatio}",
                            )
                        }

                        override fun onEvents(player: Player, events: Player.Events) {
                            if (events.contains(Player.EVENT_TRACKS_CHANGED)) {
                                log("onEvents EVENT_TRACKS_CHANGED")
                                logTrackSelection("onEvents", player)
                            }
                            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                                log("onEvents EVENT_TIMELINE_CHANGED")
                            }
                        }

                        override fun onPlayerError(errorException: PlaybackException) {
                            error = true
                            buffering = false
                            log(
                                "onPlayerError code=${errorException.errorCode} " +
                                    "name=${errorException.errorCodeName} msg=${errorException.message}",
                            )
                        }
                    },
                )

                addAnalyticsListener(
                    object : AnalyticsListener {
                        override fun onRenderedFirstFrame(
                            eventTime: AnalyticsListener.EventTime,
                            output: Any,
                            renderTimeMs: Long,
                        ) {
                            log(
                                "analytics onRenderedFirstFrame renderTimeMs=$renderTimeMs " +
                                    "output=${output.javaClass.simpleName}",
                            )
                        }

                        override fun onSurfaceSizeChanged(
                            eventTime: AnalyticsListener.EventTime,
                            width: Int,
                            height: Int,
                        ) {
                            log("analytics onSurfaceSizeChanged ${width}x$height")
                        }

                        override fun onVideoSizeChanged(
                            eventTime: AnalyticsListener.EventTime,
                            videoSize: VideoSize,
                        ) {
                            log(
                                "analytics onVideoSizeChanged ${videoSize.width}x${videoSize.height}",
                            )
                        }

                        override fun onDroppedVideoFrames(
                            eventTime: AnalyticsListener.EventTime,
                            droppedFrames: Int,
                            elapsedMs: Long,
                        ) {
                            if (droppedFrames > 0) {
                                log("analytics onDroppedVideoFrames dropped=$droppedFrames elapsedMs=$elapsedMs")
                            }
                        }

                        override fun onVideoCodecError(
                            eventTime: AnalyticsListener.EventTime,
                            videoCodecError: Exception,
                        ) {
                            log("analytics onVideoCodecError ${videoCodecError.message}")
                            runCatching {
                                val pos = exo.currentPosition
                                exo.seekTo(pos)
                                log("video soft recovery: seekTo($pos) after codec error")
                                (requestSurfaceRebind.value)()
                            }.onFailure { e ->
                                log("video soft recovery failed: ${e.message}")
                            }
                        }
                    },
                )
            }
        }

    LaunchedEffect(streamUrl, reloadKey) {
        if (streamUrl.isBlank()) return@LaunchedEffect
        val uri = HlsPlaybackUrl.normalize(streamUrl)
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
        log("load stream prepared playWhenReady=true")
    }

    LaunchedEffect(player) {
        while (true) {
            delay(400)
            positionMs = player.currentPosition
            durationMs = player.duration
            isPlayingState = player.isPlaying
        }
    }

    LaunchedEffect(showTopBar, showTransport, idleReset) {
        if (!showTopBar && !showTransport) return@LaunchedEffect
        log("overlay timer start top=$showTopBar transport=$showTransport reset=$idleReset")
        delay(OVERLAY_HIDE_MS)
        log("auto-hide overlays")
        showTopBar = false
        showTransport = false
        delay(32)
        runCatching { rootFocus.requestFocus() }
            .onFailure { log("requestFocus root failed: ${it.message}") }
    }

    /** Un solo enrutador: evita carreras entre barra superior y transporte. */
    LaunchedEffect(showTopBar, showTransport) {
        delay(48)
        when {
            showTransport -> {
                log("routeFocus -> play (transport visible)")
                runCatching { playFocus.requestFocus() }
                    .onFailure { log("playFocus failed: ${it.message}") }
            }
            showTopBar -> {
                log("routeFocus -> Volver (solo barra superior)")
                runCatching { backFocus.requestFocus() }
                    .onFailure { log("backFocus failed: ${it.message}") }
            }
            else -> {
                log("routeFocus -> root (video)")
                runCatching { rootFocus.requestFocus() }
                    .onFailure { log("rootFocus failed: ${it.message}") }
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(64)
        runCatching { rootFocus.requestFocus() }
            .onFailure { log("initial requestFocus root failed: ${it.message}") }
    }

    DisposableEffect(player) {
        onDispose {
            runCatching { player.release() }
        }
    }

    fun bumpIdle() {
        idleReset++
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
            log("togglePause")
        } else {
            player.play()
            log("togglePlay")
        }
    }

    fun handleRemoteKey(native: KeyEvent): Boolean {
        if (native.action != KeyEvent.ACTION_UP) return false
        when (native.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                log("key DPAD_UP transport=$showTransport top=$showTopBar")
                if (!showTransport && !showTopBar) {
                    showTopBar = true
                    bumpIdle()
                    return true
                }
                if (!showTransport && showTopBar) {
                    bumpIdle()
                    return false
                }
                return false
            }
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
            -> {
                log("key OK/ENTER code=${native.keyCode} transport=$showTransport top=$showTopBar")
                if (!showTransport) {
                    if (showTopBar) {
                        return false
                    }
                    showTransport = true
                    showTopBar = true
                    togglePlayPause()
                    bumpIdle()
                    return true
                }
                return false
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                log("key MEDIA_PLAY_PAUSE transport=$showTransport")
                showTransport = true
                showTopBar = true
                togglePlayPause()
                bumpIdle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                log("key MEDIA_PLAY")
                showTransport = true
                showTopBar = true
                player.play()
                bumpIdle()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                log("key MEDIA_PAUSE")
                showTransport = true
                showTopBar = true
                player.pause()
                bumpIdle()
                return true
            }
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_ESCAPE,
            -> {
                log("key BACK top=$showTopBar transport=$showTransport")
                if (showTopBar || showTransport) {
                    showTopBar = false
                    showTransport = false
                    runCatching { rootFocus.requestFocus() }
                    return true
                }
                onBack()
                return true
            }
            else -> return false
        }
    }

    BackHandler {
        log("BackHandler top=$showTopBar transport=$showTransport")
        if (showTopBar || showTransport) {
            showTopBar = false
            showTransport = false
            runCatching { rootFocus.requestFocus() }
        } else {
            onBack()
        }
    }

    val hasSeekableDuration =
        durationMs > 0 && durationMs != C.TIME_UNSET
    val progress =
        if (hasSeekableDuration) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(rootFocus)
                .focusable()
                .onFocusChanged { state ->
                    log("root onFocusChanged isFocused=${state.isFocused}")
                }
                .onPreviewKeyEvent { evt ->
                    val consumed = handleRemoteKey(evt.nativeKeyEvent)
                    if (consumed) log("onPreviewKeyEvent consumed key=${evt.nativeKeyEvent.keyCode}")
                    consumed
                },
    ) {
        key(surfaceRecoveryKey) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val view =
                        LayoutInflater.from(ctx).inflate(R.layout.tv_player_view, null, false) as PlayerView
                    view.layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    view.player = player
                    view.useController = false
                    view.setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    view.isFocusable = false
                    view.isFocusableInTouchMode = false
                    view.isClickable = false
                    view.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    log("PlayerView factory: surface_recovery=$surfaceRecoveryKey controller OFF")
                    view
                },
                update = {
                    it.player = player
                    it.useController = false
                },
                onRelease = {
                    it.player = null
                },
            )
        }

        AnimatedVisibility(
            visible = showTopBar,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
        ) {
            Row(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                        .onPreviewKeyEvent { evt ->
                            val e = evt.nativeKeyEvent
                            if (e.action != KeyEvent.ACTION_UP) return@onPreviewKeyEvent false
                            if (e.keyCode == KeyEvent.KEYCODE_DPAD_DOWN &&
                                showTopBar &&
                                !showTransport
                            ) {
                                log("DPAD_DOWN barra superior: mostrar transporte")
                                showTransport = true
                                bumpIdle()
                                true
                            } else {
                                false
                            }
                        },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvPill(
                    label = stringResource(R.string.tv_player_back),
                    onClick = {
                        log("top bar Volver click")
                        onBack()
                    },
                    focusRequester = backFocus,
                    downFocusRequester =
                        if (showTransport) {
                            playFocus
                        } else {
                            null
                        },
                )
                if (channelName.isNotBlank()) {
                    Text(
                        text = channelName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showTransport,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.88f),
                                ),
                            ),
                        )
                        .padding(horizontal = 28.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TvPill(
                        label = stringResource(R.string.tv_player_seek_back_short),
                        onClick = {
                            bumpIdle()
                            val target = max(0L, player.currentPosition - SEEK_BACK_MS)
                            player.seekTo(target)
                            log("seek back -> $target")
                        },
                        upFocusRequester = if (showTopBar) backFocus else null,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    TvPill(
                        label =
                            if (isPlayingState) {
                                stringResource(R.string.tv_player_pause)
                            } else {
                                stringResource(R.string.tv_player_play)
                            },
                        onClick = {
                            bumpIdle()
                            togglePlayPause()
                        },
                        focusRequester = playFocus,
                        upFocusRequester = if (showTopBar) backFocus else null,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    TvPill(
                        label = stringResource(R.string.tv_player_seek_forward_short),
                        onClick = {
                            bumpIdle()
                            val dur = player.duration
                            val delta = SEEK_FORWARD_MS
                            val target =
                                if (dur > 0 && dur != C.TIME_UNSET) {
                                    (player.currentPosition + delta).coerceAtMost(dur)
                                } else {
                                    player.currentPosition + delta
                                }
                            player.seekTo(target)
                            log("seek forward -> $target")
                        },
                        upFocusRequester = if (showTopBar) backFocus else null,
                    )
                }

                if (hasSeekableDuration) {
                    Slider(
                        value = progress,
                        onValueChange = { v ->
                            bumpIdle()
                            player.seekTo((v * durationMs).toLong())
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .focusProperties {
                                    up = playFocus
                                },
                        colors =
                            SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                            ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatTime(positionMs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        Text(
                            text = formatTime(durationMs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.tv_player_live),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }

        if (buffering && !error) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.tv_player_buffering),
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        if (error) {
            Column(
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.tv_player_error),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvPill(
                        label = stringResource(R.string.tv_player_back),
                        onClick = onBack,
                    )
                    TvPill(
                        label = stringResource(R.string.tv_player_retry),
                        onClick = {
                            error = false
                            reloadKey++
                        },
                    )
                }
            }
        }
    }
}
