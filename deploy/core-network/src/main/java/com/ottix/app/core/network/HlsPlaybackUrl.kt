package com.ottix.app.core.network

object HlsPlaybackUrl {
    fun normalize(rawUrl: String): String {
        val marker = ":5080/"
        return if (rawUrl.contains(marker)) {
            val suffix = rawUrl.substringAfter(marker)
            val base = rawUrl.substringBefore(marker)
            "$base/ant-hls/$suffix"
        } else {
            rawUrl
        }
    }
}
