package com.liftlog.app.data.timer

import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.timer.RestAlert
import com.liftlog.app.domain.timer.RestTimerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RestTimerImplTest {

    private class CountingAlert : RestAlert {
        var count = 0
        override fun restFinished() {
            count++
        }
    }

    /** A timer driven by the test's virtual time, so "advanceTimeBy(30_000)" is 30 seconds on its clock too. */
    private fun TestScope.timer(alert: RestAlert): RestTimerImpl {
        val clock = object : Clock {
            override fun nowMillis(): Long = currentTime
        }
        return RestTimerImpl(clock, backgroundScope, alert)
    }

    @Test
    fun `starts idle`() = runTest {
        assertEquals(RestTimerState.Idle, timer(CountingAlert()).state.value)
    }

    @Test
    fun `counts down, then finishes once and alerts once`() = runTest {
        val alert = CountingAlert()
        val timer = timer(alert)

        timer.start(90)
        assertEquals(RestTimerState.Running(endsAtMillis = 90_000L, totalMillis = 90_000L), timer.state.value)

        advanceTimeBy(89_999L)
        assertTrue(timer.state.value is RestTimerState.Running)
        assertEquals(0, alert.count)

        advanceTimeBy(2L)
        assertEquals(RestTimerState.Finished, timer.state.value)
        assertEquals(1, alert.count)

        advanceTimeBy(300_000L)
        assertEquals("no second alert", 1, alert.count)
    }

    @Test
    fun `starting again restarts the countdown without alerting for the old one`() = runTest {
        val alert = CountingAlert()
        val timer = timer(alert)
        timer.start(60)
        advanceTimeBy(40_000L)

        timer.start(60)
        advanceTimeBy(30_000L) // past the first deadline (60 s), before the second (100 s)

        assertTrue(timer.state.value is RestTimerState.Running)
        assertEquals(0, alert.count)

        advanceTimeBy(31_000L)
        assertEquals(RestTimerState.Finished, timer.state.value)
        assertEquals(1, alert.count)
    }

    @Test
    fun `adjust moves the end and the ring length together`() = runTest {
        val timer = timer(CountingAlert())
        timer.start(60)
        advanceTimeBy(10_000L)

        timer.adjust(15)
        assertEquals(RestTimerState.Running(endsAtMillis = 75_000L, totalMillis = 75_000L), timer.state.value)

        timer.adjust(-30)
        assertEquals(RestTimerState.Running(endsAtMillis = 45_000L, totalMillis = 45_000L), timer.state.value)

        advanceTimeBy(35_001L)
        assertEquals(RestTimerState.Finished, timer.state.value)
    }

    @Test
    fun `taking off more time than is left finishes the countdown now`() = runTest {
        val alert = CountingAlert()
        val timer = timer(alert)
        timer.start(30)
        advanceTimeBy(20_000L)

        timer.adjust(-15)

        assertEquals(RestTimerState.Finished, timer.state.value)
        assertEquals(1, alert.count)
        advanceTimeBy(60_000L)
        assertEquals(1, alert.count)
    }

    @Test
    fun `adjust does nothing when no countdown is running`() = runTest {
        val timer = timer(CountingAlert())

        timer.adjust(15)
        assertEquals(RestTimerState.Idle, timer.state.value)

        timer.start(15)
        advanceTimeBy(16_000L)
        timer.adjust(15)
        assertEquals(RestTimerState.Finished, timer.state.value)
    }

    @Test
    fun `stop cancels without an alert, and dismisses a finished countdown`() = runTest {
        val alert = CountingAlert()
        val timer = timer(alert)
        timer.start(30)

        timer.stop()
        advanceTimeBy(60_000L)
        assertEquals(RestTimerState.Idle, timer.state.value)
        assertEquals(0, alert.count)

        timer.start(10)
        advanceTimeBy(11_000L)
        assertEquals(RestTimerState.Finished, timer.state.value)
        timer.stop()
        assertEquals(RestTimerState.Idle, timer.state.value)
        assertEquals(1, alert.count)
    }
}
