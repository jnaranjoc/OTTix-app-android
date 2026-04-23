package com.ottix.app.feature.live

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.ottix.app.core.network.HlsPlaybackUrl

internal const val OTTIX_PLAYER_LOG_TAG = "OttixPlayer"

/**
 * Crea un [ExoPlayer] único por pantalla; actualiza el media item con [streamUrl] sin recrear
 * el reproductor (evita parpadeo al rotar / fullscreen).
 *
 * @param debugLabel etiqueta temporal para logs (creación / media / release).
 */
@Composable
fun rememberOttExoPlayer(
    streamUrl: String?,
    onPlaybackState: (OttPlaybackState) -> Unit = {},
    debugLabel: String = "exo",
): ExoPlayer {
    val context = LocalContext.current
    val onState = rememberUpdatedState(onPlaybackState)
    val labelState = rememberUpdatedState(debugLabel)
    val player = remember {
        ExoPlayer.Builder(context)
            .build()
            .apply {
                repeatMode = ExoPlayer.REPEAT_MODE_OFF
                addListener(
                    object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            onState.value(mapPlaybackState(playbackState, this@apply))
                        }

                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            onState.value(mapPlaybackState(playbackState, this@apply))
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            onState.value(OttPlaybackState.ERROR)
                        }
                    },
                )
            }
            .also {
                Log.d(OTTIX_PLAYER_LOG_TAG, "ExoPlayer created [${labelState.value}] id=${System.identityHashCode(it)}")
            }
    }

    LaunchedEffect(streamUrl) {
        val tag = labelState.value
        if (streamUrl.isNullOrBlank()) {
            Log.d(OTTIX_PLAYER_LOG_TAG, "[$tag] stop/clear (no url)")
            player.stop()
            player.clearMediaItems()
            onState.value(OttPlaybackState.IDLE)
        } else {
            val normalized = HlsPlaybackUrl.normalize(streamUrl)
            val current = player.currentMediaItem?.localConfiguration?.uri?.toString()
            if (current == normalized) {
                Log.d(OTTIX_PLAYER_LOG_TAG, "[$tag] same media, skip setMediaItem")
                return@LaunchedEffect
            }
            Log.d(OTTIX_PLAYER_LOG_TAG, "[$tag] setMediaItem uri=$normalized")
            player.setMediaItem(MediaItem.fromUri(normalized))
            player.prepare()
            player.playWhenReady = true
        }
    }

    DisposableEffect(player) {
        val p = player
        val tag = labelState.value
        onDispose {
            Log.d(OTTIX_PLAYER_LOG_TAG, "[$tag] ExoPlayer release id=${System.identityHashCode(p)}")
            runCatching { p.release() }
        }
    }

    return player
}

/**
 * Superficie [PlayerView] + botón fullscreen opcional + indicador de buffer.
 *
 * @param keepScreenOnWhilePlaying Si es true, pide al sistema mantener la pantalla encendida mientras
 * haya URL, el usuario quiere reproducir ([playWhenReady]) y no ha terminado el contenido.
 */
@Composable
fun OttVideoPlayer(
    player: ExoPlayer,
    streamUrl: String?,
    modifier: Modifier = Modifier,
    isFullscreen: Boolean,
    mute: Boolean = false,
    showFullscreenButton: Boolean = true,
    /** Si es false, el control nativo de Exo no intercepta toques (útil con botones overlay en fullscreen). */
    useExoPlayerController: Boolean = true,
    keepScreenOnWhilePlaying: Boolean = true,
    onFullscreenChange: (Boolean) -> Unit = {},
) {
    val onFullscreenUpdated = rememberUpdatedState(onFullscreenChange)
    val playedTrack = MaterialTheme.colorScheme.primary

    LaunchedEffect(mute) {
        player.volume = if (mute) 0f else 1f
    }

    var showBufferOverlay by remember { mutableStateOf(false) }
    var keepScreenOnActive by remember { mutableStateOf(false) }
    val animatedBuffer by animateFloatAsState(
        targetValue = if (showBufferOverlay) 1f else 0f,
        animationSpec = tween(220),
        label = "buffer_fade",
    )

    DisposableEffect(player, streamUrl, keepScreenOnWhilePlaying) {
        val listener = object : Player.Listener {
            fun recompute() {
                val buffering = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady
                showBufferOverlay = buffering
                keepScreenOnActive =
                    keepScreenOnWhilePlaying &&
                    !streamUrl.isNullOrBlank() &&
                    player.playWhenReady &&
                    player.playbackState != Player.STATE_ENDED
            }

            override fun onPlaybackStateChanged(playbackState: Int) = recompute()

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = recompute()

            override fun onIsPlayingChanged(isPlaying: Boolean) = recompute()
        }
        player.addListener(listener)
        listener.recompute()
        onDispose { player.removeListener(listener) }
    }

    val composeView = LocalView.current
    DisposableEffect(keepScreenOnActive) {
        if (keepScreenOnActive) {
            composeView.keepScreenOn = true
        }
        onDispose {
            if (keepScreenOnActive) {
                composeView.keepScreenOn = false
            }
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (!streamUrl.isNullOrBlank()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    Log.d(OTTIX_PLAYER_LOG_TAG, "PlayerView factory (texture_view XML) playerId=${System.identityHashCode(player)}")
                    val inflater = LayoutInflater.from(ctx)
                    val view = inflater.inflate(R.layout.ott_texture_player_view, null, false) as PlayerView
                    view.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    view.player = player
                    view.useController = useExoPlayerController
                    view.setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    OttPlayerViewTheme.applyToPlayerView(
                        view = view,
                        playedColor = playedTrack,
                        scrubberAndIcons = Color.White,
                        bufferedColor = Color.White.copy(alpha = 0.45f),
                        unplayedColor = Color.White.copy(alpha = 0.22f),
                        labelColor = Color.White.copy(alpha = 0.92f),
                    )
                    view
                },
                update = {
                    it.player = player
                    it.useController = useExoPlayerController
                    OttPlayerViewTheme.applyToPlayerView(
                        view = it,
                        playedColor = playedTrack,
                        scrubberAndIcons = Color.White,
                        bufferedColor = Color.White.copy(alpha = 0.45f),
                        unplayedColor = Color.White.copy(alpha = 0.22f),
                        labelColor = Color.White.copy(alpha = 0.92f),
                    )
                },
                onRelease = { view ->
                    Log.d(
                        OTTIX_PLAYER_LOG_TAG,
                        "PlayerView onRelease viewId=${System.identityHashCode(view)} (clear player ref)",
                    )
                    view.player = null
                },
            )
        }

        if (animatedBuffer > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(animatedBuffer)
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                )
            }
        }

        if (showFullscreenButton && !streamUrl.isNullOrBlank()) {
            IconButton(
                onClick = { onFullscreenUpdated.value(!isFullscreen) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                    contentDescription = if (isFullscreen) {
                        stringResource(R.string.player_exit_fullscreen_cd)
                    } else {
                        stringResource(R.string.player_enter_fullscreen_cd)
                    },
                    tint = Color.White,
                )
            }
        }
    }
}

/**
 * Composable reutilizable de vídeo (especificación OTT). Delega en [OttVideoPlayer].
 *
 * @param onFullscreenChange invitado al pulsar expandir / salir de pantalla completa en el player.
 */
@Composable
fun VideoPlayerComposable(
    player: ExoPlayer,
    streamUrl: String?,
    modifier: Modifier = Modifier,
    isFullscreen: Boolean,
    mute: Boolean = false,
    showFullscreenButton: Boolean = true,
    useExoPlayerController: Boolean = true,
    keepScreenOnWhilePlaying: Boolean = true,
    onFullscreenChange: (Boolean) -> Unit = {},
) {
    OttVideoPlayer(
        player = player,
        streamUrl = streamUrl,
        modifier = modifier,
        isFullscreen = isFullscreen,
        mute = mute,
        showFullscreenButton = showFullscreenButton,
        useExoPlayerController = useExoPlayerController,
        keepScreenOnWhilePlaying = keepScreenOnWhilePlaying,
        onFullscreenChange = onFullscreenChange,
    )
}

private fun mapPlaybackState(playbackState: Int, player: Player): OttPlaybackState =
    when (playbackState) {
        Player.STATE_IDLE -> OttPlaybackState.IDLE
        Player.STATE_BUFFERING -> OttPlaybackState.BUFFERING
        Player.STATE_READY ->
            if (player.playWhenReady) OttPlaybackState.PLAYING else OttPlaybackState.PAUSED
        Player.STATE_ENDED -> OttPlaybackState.READY
        else -> OttPlaybackState.IDLE
    }
