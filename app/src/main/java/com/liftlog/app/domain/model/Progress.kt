package com.liftlog.app.domain.model

import java.time.LocalDate

/** What a progress chart plots for one exercise. */
enum class ProgressMetric {
    /** Heaviest weight lifted on each day. */
    MAX_WEIGHT,

    /** Best estimated one-rep max (Epley) on each day. */
    ESTIMATED_ONE_REP_MAX,

    /** Sum of weight x reps over the day's working sets. */
    VOLUME,
}

/** How far back a chart looks. [months] is null for "all time". */
enum class ProgressRange(val months: Long?) {
    ONE_MONTH(1),
    THREE_MONTHS(3),
    SIX_MONTHS(6),
    ALL(null),
    ;

    /** First day included when looking back from [today]; null for [ALL] (no limit). */
    fun startDate(today: LocalDate): LocalDate? = months?.let { today.minusMonths(it) }
}

/** One logged working set with the date of its workout. Weight is in kilograms. */
data class SetPoint(
    val date: LocalDate,
    val weightKg: Double,
    val reps: Int,
)

/** One point of a progress chart. [valueKg] is in kilograms; convert it for display. */
data class ChartPoint(
    val date: LocalDate,
    val valueKg: Double,
)
