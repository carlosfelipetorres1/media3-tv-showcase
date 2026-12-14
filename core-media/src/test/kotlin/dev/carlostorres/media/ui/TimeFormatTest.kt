package dev.carlostorres.media.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    @Test
    fun `formats minutes and hours`() {
        assertEquals("0:00", formatTime(-5))
        assertEquals("0:42", formatTime(42_000))
        assertEquals("12:05", formatTime(725_000))
        assertEquals("1:02:03", formatTime(3_723_000))
    }
}
