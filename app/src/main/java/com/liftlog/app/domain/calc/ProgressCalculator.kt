package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.ChartPoint
import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.SetPoint
import java.time.LocalDate

/** Turns logged sets into the points of a progress chart. */
object ProgressCalculator {

    /**
     * One point per day that has sets, oldest first.
     *
     * Sets with no reps or no weight are ignored. [range] keeps only days from
     * `today - range.months` onwards (inclusive); [ProgressRange.ALL] keeps everything.
     */
    fun series(
        sets: List<SetPoint>,
        metric: ProgressMetric,
        range: ProgressRange,
        today: LocalDate,
    ): List<ChartPoint> {
        val earliest = range.months?.let { today.minusMonths(it) }
        return sets
            .asSequence()
            .filter { it.reps > 0 && it.weightKg > 0.0 }
            .filter { earliest == null || !it.date.isBefore(earliest) }
            .groupBy { it.date }
            .map { (date, daySets) -> ChartPoint(date, value(daySets, metric)) }
            .sortedBy { it.date }
    }

    private fun value(daySets: List<SetPoint>, metric: ProgressMetric): Double = when (metric) {
        ProgressMetric.MAX_WEIGHT -> daySets.maxOf { it.weightKg }
        ProgressMetric.ESTIMATED_ONE_REP_MAX -> daySets.maxOf { OneRepMax.epley(it.weightKg, it.reps) }
        ProgressMetric.VOLUME -> daySets.sumOf { it.weightKg * it.reps }
    }
}
