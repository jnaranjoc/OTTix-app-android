package com.ottix.app.feature.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoGuideTimelineTest {
    @Test
    fun placement_calculatesOffsetAndWidthByMinutes() {
        val start = 1_000_000L
        val end = start + 3_600_000L
        val p = computeProgrammePlacement(
            programmeStartMs = start + 15 * 60_000L,
            programmeEndMs = start + 45 * 60_000L,
            timelineStartMs = start,
            timelineEndMs = end,
        )
        assertEquals(15f, p.offsetMinutes, 0.01f)
        assertEquals(30f, p.widthMinutes, 0.01f)
    }

    @Test
    fun placement_clipsWhenProgrammeOverflowsRange() {
        val start = 1_000_000L
        val end = start + 2 * 3_600_000L
        val p = computeProgrammePlacement(
            programmeStartMs = start - 15 * 60_000L,
            programmeEndMs = start + 20 * 60_000L,
            timelineStartMs = start,
            timelineEndMs = end,
        )
        assertEquals(0f, p.offsetMinutes, 0.01f)
        assertEquals(20f, p.widthMinutes, 0.01f)
    }

    @Test
    fun nowLine_returnsNullOutOfRange() {
        val start = 1_000_000L
        val end = start + 60 * 60_000L
        assertNull(nowLineOffsetMinutes(start - 1, start, end))
        assertNull(nowLineOffsetMinutes(end + 1, start, end))
    }
}
