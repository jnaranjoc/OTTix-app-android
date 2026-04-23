package com.ottix.app.feature.live

/**
 * Lógica pura de guía (testeable). Las URLs ya vienen resueltas desde el repositorio cuando aplica.
 */
object VideoGuideLogic {

    fun resolveCurrentProgramme(programmes: List<VideoGuideProgrammeUi>, nowMs: Long): VideoGuideProgrammeUi? =
        programmes.firstOrNull { nowMs in it.startMs until it.endMs }

    fun resolveNextProgramme(programmes: List<VideoGuideProgrammeUi>, nowMs: Long): VideoGuideProgrammeUi? =
        programmes.filter { it.startMs > nowMs }.minByOrNull { it.startMs }

    fun calculateProgress(programme: VideoGuideProgrammeUi, nowMs: Long): Float {
        val duration = (programme.endMs - programme.startMs).coerceAtLeast(1L)
        val elapsed = (nowMs - programme.startMs).coerceIn(0L, duration)
        return elapsed.toFloat() / duration.toFloat()
    }

    /**
     * Prioridad: icono del programa → poster del canal.
     */
    fun resolveHeroImageUrl(programme: VideoGuideProgrammeUi?, channelPosterUrl: String?): String? {
        val icon = programme?.iconUrl?.trim()?.takeIf { it.isNotBlank() }
        if (!icon.isNullOrBlank()) return tryHttpsUpgrade(icon)
        val poster = channelPosterUrl?.trim()?.takeIf { it.isNotBlank() }
        if (!poster.isNullOrBlank()) return tryHttpsUpgrade(poster)
        return null
    }

    private fun tryHttpsUpgrade(url: String): String {
        if (url.startsWith("http://", ignoreCase = true)) {
            return "https://${url.removePrefix("http://")}"
        }
        return url
    }

    fun activeChannel(
        channels: List<VideoGuideChannelUi>,
        focusedChannelId: String?,
        selectedChannelId: String?,
    ): VideoGuideChannelUi? {
        val id = focusedChannelId ?: selectedChannelId ?: channels.firstOrNull()?.id
        return channels.firstOrNull { it.id == id }
    }
}
