package com.ottix.app.feature.live

import kotlin.math.max
import kotlin.math.min

internal data class ProgrammePlacement(
    val offsetMinutes: Float,
    val widthMinutes: Float,
)

internal fun computeProgrammePlacement(
    programmeStartMs: Long,
    programmeEndMs: Long,
    timelineStartMs: Long,
    timelineEndMs: Long,
): ProgrammePlacement {
    if (timelineEndMs <= timelineStartMs) return ProgrammePlacement(0f, 1f)
    val clippedStart = max(programmeStartMs, timelineStartMs)
    val clippedEnd = min(programmeEndMs, timelineEndMs)
    if (clippedEnd <= clippedStart) return ProgrammePlacement(0f, 1f)
    val offset = ((clippedStart - timelineStartMs) / 60_000f).coerceAtLeast(0f)
    val width = ((clippedEnd - clippedStart) / 60_000f).coerceAtLeast(1f)
    return ProgrammePlacement(offsetMinutes = offset, widthMinutes = width)
}

internal fun nowLineOffsetMinutes(
    nowMs: Long,
    timelineStartMs: Long,
    timelineEndMs: Long,
): Float? {
    if (nowMs < timelineStartMs || nowMs > timelineEndMs || timelineEndMs <= timelineStartMs) return null
    return ((nowMs - timelineStartMs) / 60_000f).coerceAtLeast(0f)
}
