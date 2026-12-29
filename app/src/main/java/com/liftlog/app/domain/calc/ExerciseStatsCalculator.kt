package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.WeightUnit
import java.time.LocalDate
import java.util.Locale

/** Personal bests and totals for one exercise. A best of 0 (or null pace) means "never logged". */
data class ExerciseStats(
    val sessionCount: Int,
    val setCount: Int,
    val lastDate: LocalDate?,
    val heaviestKg: Double,
    val bestOneRepMaxKg: Double,
    val mostReps: Int,
    val longestDistanceMeters: Double,
    val longestSeconds: Int,
    val mostCalories: Int,
    /** Fastest pace seen, in seconds per kilometre; null if no set had both time and distance. */
    val bestPaceSecondsPerKm: Double?,
)

/** What the exercise's trend chart plots. */
enum class ExerciseChartKind { ONE_REP_MAX, DISTANCE, TIME, SKIPS }

/** One day's value on the chart: kilograms, meters, seconds or skips, depending on the kind. */
data class DailyValue(val date: LocalDate, val value: Double)

data class ExerciseChart(val kind: ExerciseChartKind, val points: List<DailyValue>)

object ExerciseStatsCalculator {

    fun stats(sessions: List<ExerciseSession>): ExerciseStats {
        val sets = sessions.flatMap { it.sets }
        val paces = sets.mapNotNull { Pace.secondsPerKm(it.durationSeconds, it.distanceMeters) }
        return ExerciseStats(
            sessionCount = sessions.size,
            setCount = sets.size,
            lastDate = sessions.maxOfOrNull { it.date },
            heaviestKg = sets.maxOfOrNull { it.weightKg } ?: 0.0,
            bestOneRepMaxKg = sets.maxOfOrNull { OneRepMax.epley(it.weightKg, it.reps) } ?: 0.0,
            mostReps = sets.maxOfOrNull { it.reps } ?: 0,
            longestDistanceMeters = sets.maxOfOrNull { it.distanceMeters } ?: 0.0,
            longestSeconds = sets.maxOfOrNull { it.durationSeconds } ?: 0,
            mostCalories = sets.maxOfOrNull { it.calories } ?: 0,
            bestPaceSecondsPerKm = paces.minOrNull(),
        )
    }

    /**
     * The trend over time, oldest day first, one point per day: best estimated 1RM for strength,
     * total distance (or total time when no distance was logged) for cardio, best skips for jump rope.
     */
    fun chart(sessions: List<ExerciseSession>, tracking: TrackingType): ExerciseChart {
        val byDate = sessions.groupBy { it.date }.toSortedMap()
        return when (tracking) {
            TrackingType.WEIGHT_REPS -> ExerciseChart(
                ExerciseChartKind.ONE_REP_MAX,
                byDate.mapNotNull { (date, day) ->
                    val best = day.flatMap { it.sets }.maxOfOrNull { OneRepMax.epley(it.weightKg, it.reps) } ?: 0.0
                    if (best > 0.0) DailyValue(date, best) else null
                },
            )
            TrackingType.CARDIO -> {
                val hasDistance = sessions.any { s -> s.sets.any { it.distanceMeters > 0.0 } }
                if (hasDistance) {
                    ExerciseChart(
                        ExerciseChartKind.DISTANCE,
                        byDate.mapNotNull { (date, day) ->
                            val total = day.flatMap { it.sets }.sumOf { it.distanceMeters }
                            if (total > 0.0) DailyValue(date, total) else null
                        },
                    )
                } else {
                    ExerciseChart(
                        ExerciseChartKind.TIME,
                        byDate.mapNotNull { (date, day) ->
                            val total = day.flatMap { it.sets }.sumOf { it.durationSeconds }
                            if (total > 0) DailyValue(date, total.toDouble()) else null
                        },
                    )
                }
            }
            TrackingType.TIME_SKIPS -> ExerciseChart(
                ExerciseChartKind.SKIPS,
                byDate.mapNotNull { (date, day) ->
                    val best = day.flatMap { it.sets }.maxOfOrNull { it.reps } ?: 0
                    if (best > 0) DailyValue(date, best.toDouble()) else null
                },
            )
        }
    }
}

/** Running and cycling pace. */
object Pace {
    private const val SECONDS_PER_MINUTE = 60

    /** Seconds per kilometre, or null when time or distance is missing. */
    fun secondsPerKm(durationSeconds: Int, distanceMeters: Double): Double? {
        if (durationSeconds <= 0 || distanceMeters <= 0.0) return null
        return durationSeconds / (distanceMeters / UnitConverter.METERS_PER_KILOMETER)
    }

    /** Converts a pace per kilometre to the pace per distance unit shown (km for kg, miles for lb). */
    fun perUnit(secondsPerKm: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> secondsPerKm
        WeightUnit.LB -> secondsPerKm * UnitConverter.METERS_PER_MILE / UnitConverter.METERS_PER_KILOMETER
    }

    /** "5:30" for 330 seconds; rounds to the nearest second. */
    fun format(seconds: Double): String {
        val total = Math.round(seconds).toInt()
        return String.format(Locale.ROOT, "%d:%02d", total / SECONDS_PER_MINUTE, total % SECONDS_PER_MINUTE)
    }
}
