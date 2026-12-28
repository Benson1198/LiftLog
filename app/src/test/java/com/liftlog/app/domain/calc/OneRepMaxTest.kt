package com.liftlog.app.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRepMaxTest {

    @Test
    fun `a single rep is the weight itself`() {
        assertEquals(100.0, OneRepMax.epley(100.0, 1), 0.0)
        assertEquals(62.5, OneRepMax.epley(62.5, 1), 0.0)
    }

    @Test
    fun `five reps at 100 estimates about 116_67`() {
        // 100 x (1 + 5/30)
        assertEquals(116.6667, OneRepMax.epley(100.0, 5), 1e-3)
    }

    @Test
    fun `ten reps at 80 estimates about 106_67`() {
        assertEquals(106.6667, OneRepMax.epley(80.0, 10), 1e-3)
    }

    @Test
    fun `thirty reps doubles the weight`() {
        assertEquals(200.0, OneRepMax.epley(100.0, 30), 1e-9)
    }

    @Test
    fun `two reps is a little above the weight`() {
        assertEquals(106.6667, OneRepMax.epley(100.0, 2), 1e-3)
    }

    @Test
    fun `no reps or no weight gives zero`() {
        assertEquals(0.0, OneRepMax.epley(100.0, 0), 0.0)
        assertEquals(0.0, OneRepMax.epley(0.0, 5), 0.0)
        assertEquals(0.0, OneRepMax.epley(-20.0, 5), 0.0)
        assertEquals(0.0, OneRepMax.epley(100.0, -3), 0.0)
    }

    @Test
    fun `more reps at the same weight never lowers the estimate`() {
        val estimates = (1..20).map { OneRepMax.epley(80.0, it) }
        assertTrue(estimates.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun `a heavier weight at the same reps raises the estimate`() {
        assertTrue(OneRepMax.epley(90.0, 5) > OneRepMax.epley(80.0, 5))
    }
}
