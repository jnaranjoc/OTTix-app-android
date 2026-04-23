package com.ottix.app.feature.live

import com.ottix.app.domain.model.VideoGuideChannel
import com.ottix.app.domain.model.VideoGuideProgramme

data class VideoGuideProgrammeUi(
    val id: String,
    val title: String,
    val description: String?,
    val category: String?,
    val iconUrl: String?,
    val startMs: Long,
    val endMs: Long,
    val startTime: String?,
    val endTime: String?,
)

data class VideoGuideChannelUi(
    val id: String,
    val name: String,
    val slug: String,
    val posterUrl: String?,
    val streamUrl: String?,
    val programmes: List<VideoGuideProgrammeUi>,
    val currentProgramme: VideoGuideProgrammeUi?,
    val nextProgramme: VideoGuideProgrammeUi?,
)

internal fun VideoGuideProgramme.toUi(): VideoGuideProgrammeUi =
    VideoGuideProgrammeUi(
        id = id,
        title = title,
        description = description,
        category = category,
        iconUrl = iconUrl,
        startMs = startMs,
        endMs = endMs,
        startTime = startTime,
        endTime = endTime,
    )

internal fun VideoGuideChannel.toUi(nowMs: Long): VideoGuideChannelUi {
    val programmesUi = programmes.map { it.toUi() }.sortedBy { it.startMs }
    val current = VideoGuideLogic.resolveCurrentProgramme(programmesUi, nowMs)
    val next = VideoGuideLogic.resolveNextProgramme(programmesUi, nowMs)
    return VideoGuideChannelUi(
        id = id,
        name = name,
        slug = slug,
        posterUrl = posterUrl,
        streamUrl = streamUrl,
        programmes = programmesUi,
        currentProgramme = current,
        nextProgramme = next,
    )
}
