package com.ottix.tv.guide

import com.ottix.app.domain.model.VideoGuideProgramme

fun currentProgramme(programmes: List<VideoGuideProgramme>, nowMs: Long): VideoGuideProgramme? {
    if (programmes.isEmpty()) return null
    return programmes.firstOrNull { nowMs >= it.startMs && nowMs < it.endMs }
        ?: programmes.lastOrNull { nowMs >= it.endMs }
}

fun nextProgramme(programmes: List<VideoGuideProgramme>, nowMs: Long): VideoGuideProgramme? {
    val sorted = programmes.sortedBy { it.startMs }
    return sorted.firstOrNull { it.startMs > nowMs }
}
