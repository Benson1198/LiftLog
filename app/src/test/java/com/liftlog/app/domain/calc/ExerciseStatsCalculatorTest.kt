package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseStatsCalculatorTest {

    private val day1 = LocalDate.of(2026, 12, 1)
    private val day2 = LocalDate.of(2026, 12, 8)

    private fun strength(weight: Double, reps: Int) = WorkoutSet(position = 0, weightKg = weight, reps = reps)

    private fun cardio(seconds: Int, meters: Double, kcal: Int = 0) =
        WorkoutSet(position = 0, weightKg = 0.0, reps = 0, durationSeconds = seconds, distanceMeters = meters, calories = kcal)

    @Test
    fun noHistoryGivesEmptyStats() {
        val stats = ExerciseStatsCalculator.stats(emptyList())
        assertEquals(0, stats.sessionCount)
        assertEquals(0, stats.setCount)
        assertNull(stats.lastDate)
        assertEquals(0.0, stats.heaviestKg, 0.0)
        assertNull(stats.bestPaceSecondsPerKm)
    }

    @Test
    fun strengthBestsAreTheHeaviestEstimatedMaxAndMostReps() {
        val sessions = listOf(
            ExerciseSession(2, day2, listOf(strength(100.0, 5), strength(60.0, 15))),
            ExerciseSession(1, day1, listOf(strength(90.0, 8))),
        )
        val stats = ExerciseStatsCalculator.stats(sessions)
        assertEquals(2, stats.sessionCount)
        assertEquals(3, stats.setCount)
        assertEquals(day2, stats.lastDate)
        assertEquals(100.0, stats.heaviestKg, 0.0)
        assertEquals(15, stats.mostReps)
        // 100 x 5 -> 116.67; 60 x 15 -> 90; 90 x 8 -> 114.
        assertEquals(OneRepMax.epley(100.0, 5), stats.bestOneRepMaxKg, 1e-9)
    }

    @Test
    fun cardioBestsIncludeTheFastestPace() {
        val sessions = listOf(
            ExerciseSession(1, day1, listOf(cardio(1800, 5000.0, 300), cardio(600, 2000.0, 100))),
        )
        val stats = ExerciseStatsCalculator.stats(sessions)
        assertEquals(5000.0, stats.longestDistanceMeters, 0.0)
        assertEquals(1800, stats.longestSeconds)
        assertEquals(300, stats.mostCalories)
        // 1800 s / 5 km = 360 s/km; 600 s / 2 km = 300 s/km.
        assertEquals(300.0, stats.bestPaceSecondsPerKm!!, 1e-9)
    }

    @Test
    fun strengthChartHasOnePointPerDayOldestFirstWithTheBestEstimate() {
        val sessions = listOf(
            ExerciseSession(3, day2, listOf(strength(100.0, 1))),
            ExerciseSession(2, day1, listOf(strength(50.0, 10))),
            ExerciseSession(1, day1, listOf(strength(80.0, 5))),
        )
        val chart = ExerciseStatsCalculator.chart(sessions, TrackingType.WEIGHT_REPS)
        assertEquals(ExerciseChartKind.ONE_REP_MAX, chart.kind)
        assertEquals(listOf(day1, day2), chart.points.map { it.date })
        assertEquals(OneRepMax.epley(80.0, 5), chart.points[0].value, 1e-9)
        assertEquals(100.0, chart.points[1].value, 1e-9)
    }

    @Test
    fun cardioChartSumsDistancePerDay() {
        val sessions = listOf(
            ExerciseSession(1, day1, listOf(cardio(600, 2000.0), cardio(600, 1000.0))),
        )
        val chart = ExerciseStatsCalculator.chart(sessions, TrackingType.CARDIO)
        assertEquals(ExerciseChartKind.DISTANCE, chart.kind)
        assertEquals(3000.0, chart.points.single().value, 0.0)
    }

    @Test
    fun cardioChartFallsBackToTimeWhenNoDistanceWasLogged() {
        val sessions = listOf(ExerciseSession(1, day1, listOf(cardio(900, 0.0), cardio(300, 0.0))))
        val chart = ExerciseStatsCalculator.chart(sessions, TrackingType.CARDIO)
        assertEquals(ExerciseChartKind.TIME, chart.kind)
        assertEquals(1200.0, chart.points.single().value, 0.0)
    }

    @Test
    fun jumpRopeChartUsesTheBestSkipsPerDay() {
        val sets = listOf(WorkoutSet(position = 0, weightKg = 0.0, reps = 300), WorkoutSet(position = 1, weightKg = 0.0, reps = 450))
        val chart = ExerciseStatsCalculator.chart(listOf(ExerciseSession(1, day1, sets)), TrackingType.TIME_SKIPS)
        assertEquals(ExerciseChartKind.SKIPS, chart.kind)
        assertEquals(450.0, chart.points.single().value, 0.0)
    }

    @Test
    fun anExerciseWithoutAnyValueHasAnEmptyChart() {
        val chart = ExerciseStatsCalculator.chart(emptyList(), TrackingType.WEIGHT_REPS)
        assertTrue(chart.points.isEmpty())
    }

    @Test
    fun paceNeedsBothTimeAndDistance() {
        assertNull(Pace.secondsPerKm(0, 1000.0))
        assertNull(Pace.secondsPerKm(600, 0.0))
        assertNotNull(Pace.secondsPerKm(600, 1000.0))
        assertEquals(600.0, Pace.secondsPerKm(600, 1000.0)!!, 1e-9)
    }

    @Test
    fun paceIsFormattedAsMinutesAndSeconds() {
        assertEquals("5:30", Pace.format(330.0))
        assertEquals("6:05", Pace.format(365.2))
        assertEquals("10:00", Pace.format(599.6))
    }

    @Test
    fun paceConvertsToMilesForImperial() {
        assertEquals(300.0, Pace.perUnit(300.0, WeightUnit.KG), 0.0)
        assertEquals(300.0 * 1.609344, Pace.perUnit(300.0, WeightUnit.LB), 1e-9)
    }
}
