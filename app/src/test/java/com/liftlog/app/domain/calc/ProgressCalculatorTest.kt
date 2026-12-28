package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.SetPoint
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressCalculatorTest {

    private val today = LocalDate.of(2026, 12, 28)

    private fun set(daysAgo: Long, weight: Double, reps: Int) =
        SetPoint(today.minusDays(daysAgo), weight, reps)

    private fun series(
        sets: List<SetPoint>,
        metric: ProgressMetric = ProgressMetric.MAX_WEIGHT,
        range: ProgressRange = ProgressRange.ALL,
    ) = ProgressCalculator.series(sets, metric, range, today)

    @Test
    fun `no sets gives an empty series`() {
        assertTrue(series(emptyList()).isEmpty())
    }

    @Test
    fun `max weight keeps the heaviest set of each day`() {
        val points = series(
            listOf(set(2, 80.0, 8), set(2, 90.0, 3), set(2, 85.0, 5), set(0, 95.0, 1)),
            ProgressMetric.MAX_WEIGHT,
        )

        assertEquals(listOf(90.0, 95.0), points.map { it.valueKg })
        assertEquals(listOf(today.minusDays(2), today), points.map { it.date })
    }

    @Test
    fun `estimated one rep max keeps the best Epley value of each day`() {
        val points = series(
            listOf(set(1, 100.0, 5), set(1, 110.0, 1), set(1, 80.0, 12)),
            ProgressMetric.ESTIMATED_ONE_REP_MAX,
        )

        // 100x5 = 116.67, 110x1 = 110, 80x12 = 112
        assertEquals(1, points.size)
        assertEquals(116.6667, points.single().valueKg, 1e-3)
    }

    @Test
    fun `volume sums weight times reps over the day`() {
        val points = series(
            listOf(set(3, 80.0, 8), set(3, 82.5, 6), set(0, 100.0, 5)),
            ProgressMetric.VOLUME,
        )

        assertEquals(listOf(640.0 + 495.0, 500.0), points.map { it.valueKg })
    }

    @Test
    fun `points are sorted oldest first whatever the input order`() {
        val points = series(listOf(set(0, 80.0, 5), set(10, 70.0, 5), set(5, 75.0, 5)))

        assertEquals(listOf(70.0, 75.0, 80.0), points.map { it.valueKg })
    }

    @Test
    fun `sets without reps or weight are ignored`() {
        val points = series(
            listOf(set(1, 100.0, 0), set(1, 0.0, 10), set(1, -5.0, 10), set(2, 60.0, 10)),
            ProgressMetric.VOLUME,
        )

        assertEquals(listOf(600.0), points.map { it.valueKg })
    }

    @Test
    fun `one month keeps the last month including its first day`() {
        val sets = listOf(
            SetPoint(today.minusMonths(1).minusDays(1), 50.0, 5), // just outside
            SetPoint(today.minusMonths(1), 60.0, 5), // first day inside
            SetPoint(today, 70.0, 5),
        )

        val points = series(sets, range = ProgressRange.ONE_MONTH)

        assertEquals(listOf(60.0, 70.0), points.map { it.valueKg })
    }

    @Test
    fun `three and six month ranges widen the window`() {
        val sets = listOf(
            SetPoint(today.minusMonths(7), 40.0, 5),
            SetPoint(today.minusMonths(5), 50.0, 5),
            SetPoint(today.minusMonths(2), 60.0, 5),
            SetPoint(today.minusDays(3), 70.0, 5),
        )

        assertEquals(listOf(70.0), series(sets, range = ProgressRange.ONE_MONTH).map { it.valueKg })
        assertEquals(listOf(60.0, 70.0), series(sets, range = ProgressRange.THREE_MONTHS).map { it.valueKg })
        assertEquals(listOf(50.0, 60.0, 70.0), series(sets, range = ProgressRange.SIX_MONTHS).map { it.valueKg })
        assertEquals(listOf(40.0, 50.0, 60.0, 70.0), series(sets, range = ProgressRange.ALL).map { it.valueKg })
    }

    @Test
    fun `future dated sets are kept`() {
        val points = series(listOf(SetPoint(today.plusDays(2), 100.0, 5)), range = ProgressRange.ONE_MONTH)

        assertEquals(1, points.size)
    }
}
