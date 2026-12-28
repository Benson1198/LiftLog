package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.BodyWeightEntry
import com.liftlog.app.domain.model.ChartPoint
import com.liftlog.app.domain.model.ProgressRange
import java.time.LocalDate

/** Turns body weight readings into chart points and summary numbers. */
object BodyWeightTrend {

    /** The readings inside [range] (counted back from [today]) as chart points, oldest first. */
    fun series(entries: List<BodyWeightEntry>, range: ProgressRange, today: LocalDate): List<ChartPoint> {
        val earliest = range.startDate(today)
        return entries
            .asSequence()
            .filter { earliest == null || !it.date.isBefore(earliest) }
            .sortedBy { it.date }
            .map { ChartPoint(it.date, it.weightKg) }
            .toList()
    }

    /**
     * Last value minus first value, or null when there are fewer than two points
     * (a single reading has no trend). A positive result means weight went up.
     */
    fun change(points: List<ChartPoint>): Double? =
        if (points.size < 2) null else points.last().valueKg - points.first().valueKg
}
