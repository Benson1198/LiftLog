package com.liftlog.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartYRangeTest {

    @Test
    fun `the range pads the data and snaps outwards to round numbers`() {
        val range = chartYRange(listOf(80.0, 100.0))

        // padded to 75..105, then rounded out to steps of 10
        assertEquals(70.0, range.start, 1e-9)
        assertEquals(110.0, range.endInclusive, 1e-9)
    }

    @Test
    fun `the range never goes below zero`() {
        val range = chartYRange(listOf(0.5, 1.0))

        assertEquals(0.0, range.start, 0.0)
        assertTrue(range.endInclusive > 1.0)
    }

    @Test
    fun `a single value still gets a visible band`() {
        val range = chartYRange(listOf(100.0))

        // padded to 95..105, steps of 5
        assertEquals(95.0, range.start, 1e-9)
        assertEquals(105.0, range.endInclusive, 1e-9)
    }

    @Test
    fun `bounds snap to a round step that suits the span`() {
        // 87.5..133 pads to 78.4..142.1; step 20 -> 60..160
        assertRange(60.0, 160.0, chartYRange(listOf(87.5, 133.0)))
        // 41..44 pads to 38.8..46.2; step 2 -> 38..48
        assertRange(38.0, 48.0, chartYRange(listOf(41.0, 44.0)))
        // 210..330 pads to 186..354; step 50 -> 150..400
        assertRange(150.0, 400.0, chartYRange(listOf(210.0, 330.0)))
    }

    private fun assertRange(start: Double, end: Double, actual: ClosedFloatingPointRange<Double>) {
        assertEquals(start, actual.start, 1e-9)
        assertEquals(end, actual.endInclusive, 1e-9)
    }

    @Test
    fun `equal values behave like a single value`() {
        assertEquals(chartYRange(listOf(60.0)), chartYRange(listOf(60.0, 60.0, 60.0)))
    }

    @Test
    fun `every value sits inside the range`() {
        val values = listOf(40.0, 55.5, 61.0, 100.0, 87.0)
        val range = chartYRange(values)

        assertTrue(values.all { it in range })
    }

    @Test
    fun `no values gives a harmless default`() {
        val range = chartYRange(emptyList())

        assertEquals(0.0, range.start, 0.0)
        assertEquals(1.0, range.endInclusive, 0.0)
    }
}
