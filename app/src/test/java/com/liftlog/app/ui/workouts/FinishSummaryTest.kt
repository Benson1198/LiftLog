package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.domain.model.WorkoutSet
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishSummaryTest {

    private val bench = Exercise(1, "Bench", MuscleGroup.CHEST, Equipment.BARBELL)
    private val run = Exercise(2, "Treadmill", MuscleGroup.CARDIO, Equipment.MACHINE, tracking = TrackingType.CARDIO)

    private fun set(id: Long, kg: Double = 0.0, reps: Int = 0, warmup: Boolean = false, done: Boolean = true,
        seconds: Int = 0, meters: Double = 0.0) = WorkoutSet(
        id = id, position = id.toInt(), weightKg = kg, reps = reps, isWarmup = warmup,
        completedAt = if (done) 1L else null, durationSeconds = seconds, distanceMeters = meters,
    )

    private fun workout(vararg entries: Pair<Exercise, List<WorkoutSet>>, endedAt: Long? = null, startedAt: Long = 1_000L) = Workout(
        id = 1, date = LocalDate.of(2026, 12, 29), name = "Push", startedAt = startedAt, endedAt = endedAt, note = null,
        routineId = null,
        exercises = entries.mapIndexed { i, (exercise, sets) -> WorkoutExercise(10L + i, exercise, i, sets) },
    )

    private fun record(setId: Long) = PersonalRecord(
        id = setId, exerciseId = 1, type = PersonalRecordType.WEIGHT, value = 100.0, weightKg = null, setId = setId, achievedAt = 0,
    )

    @Test
    fun `counts only ticked working sets and adds up volume`() {
        val summary = FinishSummary.of(
            workout(
                bench to listOf(
                    set(1, 40.0, 10, warmup = true),
                    set(2, 80.0, 8),
                    set(3, 80.0, 6),
                    set(4, 90.0, 3, done = false),
                    set(5, 0.0, 0), // ticked but empty
                ),
            ),
            records = emptyMap(),
            nowMillis = 61_000L,
        )

        assertEquals(2, summary.setCount)
        assertEquals(80.0 * 8 + 80.0 * 6, summary.volumeKg, 1e-9)
        assertEquals(1, summary.exerciseCount)
        assertEquals(60_000L, summary.durationMillis)
        assertFalse(summary.isEmpty)
    }

    @Test
    fun `an exercise with nothing ticked is not counted`() {
        val summary = FinishSummary.of(
            workout(bench to listOf(set(1, 80.0, 8)), run to listOf(set(2, seconds = 600, done = false))),
            emptyMap(),
            nowMillis = 2_000L,
        )
        assertEquals(1, summary.exerciseCount)
    }

    @Test
    fun `cardio adds distance and time`() {
        val summary = FinishSummary.of(
            workout(run to listOf(set(1, seconds = 1_800, meters = 5_000.0), set(2, seconds = 600, meters = 1_500.0))),
            emptyMap(),
            nowMillis = 5_000L,
        )
        assertEquals(2, summary.setCount)
        assertEquals(6_500.0, summary.distanceMeters, 1e-9)
        assertEquals(2_400, summary.timedSeconds)
        assertEquals(0.0, summary.volumeKg, 0.0)
    }

    @Test
    fun `lists the exercises that set records once each and counts every record`() {
        val summary = FinishSummary.of(
            workout(bench to listOf(set(1, 100.0, 5), set(2, 105.0, 3)), run to listOf(set(3, seconds = 60))),
            records = mapOf(1L to listOf(record(1), record(1)), 2L to listOf(record(2))),
            nowMillis = 9_000L,
        )
        assertEquals(3, summary.recordCount)
        assertEquals(listOf("Bench"), summary.recordExercises)
    }

    @Test
    fun `an empty workout is flagged as empty`() {
        val summary = FinishSummary.of(workout(bench to listOf(set(1, 80.0, 8, done = false))), emptyMap(), nowMillis = 2_000L)
        assertTrue(summary.isEmpty)
        assertEquals(0, summary.exerciseCount)
    }

    @Test
    fun `duration uses the end time once finished and is null when it would not be positive`() {
        assertEquals(500L, FinishSummary.of(workout(endedAt = 1_500L), emptyMap(), nowMillis = 99_999L).durationMillis)
        assertNull(FinishSummary.of(workout(endedAt = 1_000L), emptyMap(), nowMillis = 99_999L).durationMillis)
    }
}
