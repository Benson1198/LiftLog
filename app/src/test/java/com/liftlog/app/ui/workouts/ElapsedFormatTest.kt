package com.liftlog.app.ui.workouts

import org.junit.Assert.assertEquals
import org.junit.Test

class ElapsedFormatTest {

    @Test
    fun `under an hour shows minutes and seconds`() {
        assertEquals("00:00", formatElapsed(0))
        assertEquals("00:09", formatElapsed(9_000))
        assertEquals("42:18", formatElapsed((42 * 60 + 18) * 1_000L))
        assertEquals("59:59", formatElapsed(3_599_999))
    }

    @Test
    fun `an hour or more adds the hours`() {
        assertEquals("1:00:00", formatElapsed(3_600_000))
        assertEquals("1:02:18", formatElapsed((3_600 + 2 * 60 + 18) * 1_000L))
        assertEquals("12:00:01", formatElapsed(12 * 3_600_000L + 1_000))
    }

    @Test
    fun `negative durations show as zero`() {
        assertEquals("00:00", formatElapsed(-5_000))
    }

    @Test
    fun `duration minutes round down and never go negative`() {
        assertEquals(0L, durationMinutes(59_999))
        assertEquals(1L, durationMinutes(60_000))
        assertEquals(52L, durationMinutes(52 * 60_000L + 59_000))
        assertEquals(125L, durationMinutes(125 * 60_000L))
        assertEquals(0L, durationMinutes(-1))
    }

    @Test
    fun `partial seconds are dropped`() {
        assertEquals("00:01", formatElapsed(1_999))
    }
}
