package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.BodyWeightEntry
import com.liftlog.app.domain.model.ChartPoint
import com.liftlog.app.domain.model.ProgressRange
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyWeightTrendTest {

    private val today = LocalDate.of(2026, 12, 28)

    private fun entry(daysAgo: Long, kg: Double) = BodyWeightEntry(date = today.minusDays(daysAgo), weightKg = kg)

    @Test
    fun `no readings gives no points`() {
        assertTrue(BodyWeightTrend.series(emptyList(), ProgressRange.ALL, today).isEmpty())
    }

    @Test
    fun `points come back oldest first whatever the input order`() {
        val points = BodyWeightTrend.series(
            listOf(entry(0, 80.0), entry(10, 82.0), entry(5, 81.0)),
            ProgressRange.ALL,
            today,
        )

        assertEquals(listOf(82.0, 81.0, 80.0), points.map { it.valueKg })
        assertEquals(listOf(today.minusDays(10), today.minusDays(5), today), points.map { it.date })
    }

    @Test
    fun `one month keeps the last month including its first day`() {
        val entries = listOf(
            BodyWeightEntry(date = today.minusMonths(1).minusDays(1), weightKg = 90.0), // just outside
            BodyWeightEntry(date = today.minusMonths(1), weightKg = 89.0), // first day inside
            BodyWeightEntry(date = today, weightKg = 88.0),
        )

        val points = BodyWeightTrend.series(entries, ProgressRange.ONE_MONTH, today)

        assertEquals(listOf(89.0, 88.0), points.map { it.valueKg })
    }

    @Test
    fun `longer ranges include older readings`() {
        val entries = listOf(
            BodyWeightEntry(date = today.minusMonths(7), weightKg = 95.0),
            BodyWeightEntry(date = today.minusMonths(5), weightKg = 92.0),
            BodyWeightEntry(date = today.minusMonths(2), weightKg = 90.0),
            BodyWeightEntry(date = today.minusDays(3), weightKg = 88.0),
        )

        fun kgs(range: ProgressRange) = BodyWeightTrend.series(entries, range, today).map { it.valueKg }

        assertEquals(listOf(88.0), kgs(ProgressRange.ONE_MONTH))
        assertEquals(listOf(90.0, 88.0), kgs(ProgressRange.THREE_MONTHS))
        assertEquals(listOf(92.0, 90.0, 88.0), kgs(ProgressRange.SIX_MONTHS))
        assertEquals(listOf(95.0, 92.0, 90.0, 88.0), kgs(ProgressRange.ALL))
    }

    @Test
    fun `change is last minus first`() {
        val points = listOf(
            ChartPoint(today.minusDays(20), 82.0),
            ChartPoint(today.minusDays(10), 85.0),
            ChartPoint(today, 81.5),
        )

        assertEquals(-0.5, BodyWeightTrend.change(points)!!, 1e-9)
    }

    @Test
    fun `a gain is positive`() {
        val points = listOf(ChartPoint(today.minusDays(7), 70.0), ChartPoint(today, 72.5))

        assertEquals(2.5, BodyWeightTrend.change(points)!!, 1e-9)
    }

    @Test
    fun `fewer than two points has no change`() {
        assertNull(BodyWeightTrend.change(emptyList()))
        assertNull(BodyWeightTrend.change(listOf(ChartPoint(today, 80.0))))
    }
}
