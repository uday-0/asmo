package com.asmo.browser.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoAssistantStateParserTest {

    @Test
    fun `parses valid escaped JSON video payload accurately`() {
        val raw = "\"{\\\"hasVideo\\\":true,\\\"isPlaying\\\":true,\\\"currentTime\\\":134.5,\\\"duration\\\":645.0,\\\"playbackRate\\\":1.5,\\\"muted\\\":false,\\\"title\\\":\\\"Sample Video\\\",\\\"isFullscreen\\\":true,\\\"aspectFill\\\":false}\""
        val parsed = VideoAssistantStateParser.parseFromJsResult(raw)

        assertNotNull(parsed)
        assertTrue(parsed!!.hasVideo)
        assertTrue(parsed.isPlaying)
        assertEquals(134.5f, parsed.currentTimeSec, 0.01f)
        assertEquals(645.0f, parsed.durationSec, 0.01f)
        assertEquals(1.5f, parsed.playbackRate, 0.01f)
        assertFalse(parsed.muted)
        assertEquals("Sample Video", parsed.title)
        assertTrue(parsed.isFullscreen)
        assertFalse(parsed.aspectFill)
    }

    @Test
    fun `handles empty null and no video states safely`() {
        assertNull(VideoAssistantStateParser.parseFromJsResult(null))
        assertNull(VideoAssistantStateParser.parseFromJsResult("null"))
        assertNull(VideoAssistantStateParser.parseFromJsResult("\"\""))

        val noVideo = VideoAssistantStateParser.parseFromJsResult("{\"hasVideo\":false}")
        assertNotNull(noVideo)
        assertFalse(noVideo!!.hasVideo)
    }

    @Test
    fun `formats durations seek deltas and speed step cycling cleanly`() {
        assertEquals("02:14", VideoAssistantStateParser.formatDuration(134f))
        assertEquals("1:05:12", VideoAssistantStateParser.formatDuration(3912f))
        assertEquals("+00:15", VideoAssistantStateParser.formatSeekDelta(15f))
        assertEquals("-00:10", VideoAssistantStateParser.formatSeekDelta(-10f))

        assertEquals(1.25f, VideoAssistantStateParser.nextSpeed(1.0f), 0.01f)
        assertEquals(0.5f, VideoAssistantStateParser.nextSpeed(2.0f), 0.01f)
        assertEquals("1.25x", VideoAssistantStateParser.formatSpeedLabel(1.25f))
    }
}
