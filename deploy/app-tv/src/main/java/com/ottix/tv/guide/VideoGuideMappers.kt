package com.ottix.tv.guide

import com.ottix.app.domain.model.Channel
import com.ottix.app.domain.model.VideoGuideChannel

fun VideoGuideChannel.toPlayableChannel(): Channel? {
    val url = streamUrl?.trim().orEmpty()
    if (url.isEmpty()) return null
    return Channel(
        id = id,
        name = name,
        slug = slug.takeIf { it.isNotBlank() },
        category = null,
        posterUrl = posterUrl,
        bannerUrl = null,
        streamUrl = url,
        isLive = true,
    )
}
