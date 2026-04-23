package com.ottix.app.feature.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoGuideLogicTest {

    private fun p(id: String, start: Long, end: Long) = VideoGuideProgrammeUi(
        id = id,
        title = id,
        description = null,
        category = null,
        iconUrl = null,
        startMs = start,
        endMs = end,
        startTime = null,
        endTime = null,
    )

    @Test
    fun resolveCurrentProgramme_findsWindow() {
        val programmes = listOf(p("a", 100, 200), p("b", 200, 300))
        assertEquals("a", VideoGuideLogic.resolveCurrentProgramme(programmes, 150)?.id)
        assertNull(VideoGuideLogic.resolveCurrentProgramme(programmes, 50))
    }

    @Test
    fun calculateProgress_isInRange() {
        val programme = p("x", 1000, 2000)
        assertEquals(0.5f, VideoGuideLogic.calculateProgress(programme, 1500), 0.01f)
        assertEquals(1f, VideoGuideLogic.calculateProgress(programme, 3000), 0.01f)
    }

    @Test
    fun resolveHeroImageUrl_prefersIconOverPoster() {
        val prog = p("x", 1, 2).copy(iconUrl = "http://example.com/i.jpg")
        assertEquals(
            "https://example.com/i.jpg",
            VideoGuideLogic.resolveHeroImageUrl(prog, "http://example.com/p.jpg"),
        )
    }

    @Test
    fun activeChannel_prefersFocusedOverSelected() {
        val ch1 = VideoGuideChannelUi(
            id = "1",
            name = "A",
            slug = "a",
            posterUrl = null,
            streamUrl = null,
            programmes = emptyList(),
            currentProgramme = null,
            nextProgramme = null,
        )
        val ch2 = ch1.copy(id = "2", name = "B", slug = "b")
        val list = listOf(ch1, ch2)
        assertEquals("2", VideoGuideLogic.activeChannel(list, focusedChannelId = "2", selectedChannelId = "1")?.id)
    }
}
