package com.ottix.app.feature.live

/** Estado de reproducción expuesto a la UI (ViewModel / controles). */
enum class OttPlaybackState {
    IDLE,
    BUFFERING,
    READY,
    PLAYING,
    PAUSED,
    ERROR,
}
