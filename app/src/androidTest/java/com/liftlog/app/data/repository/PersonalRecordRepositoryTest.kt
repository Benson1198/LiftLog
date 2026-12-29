package com.liftlog.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.LiftLogDatabase
import com.liftlog.app.data.db.createEmptyInMemoryDatabase
import com.liftlog.app.data.db.exerciseEntity
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.PersonalRecordType.ESTIMATED_ONE_REP_MAX
import com.liftlog.app.domain.model.PersonalRecordType.REPS_AT_WEIGHT
import com.liftlog.app.domain.model.PersonalRecordType.WEIGHT
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Personal records as the app produces them: ticking and editing sets through the repositories. */
@RunWith(AndroidJUnit4::class)
class PersonalRecordRepositoryTest {

    private class FakeClock(var now: Long = 1_000L) : Clock {
        override fun nowMillis(): Long = now
    }

    private lateinit var db: LiftLogDatabase
    private lateinit var clock: FakeClock
    private lateinit var workouts: WorkoutRepositoryImpl
    private lateinit var records: PersonalRecordRepositoryImpl
    private var benchId = 0L
    private var squatId = 0L

    private val day = LocalDate.of(2026, 12, 28)

    @Before
    fun setUp() = runTest {
        db = createEmptyInMemoryDatabase()
        clock = FakeClock()
        workouts = WorkoutRepositoryImpl(db.workoutDao(), db.routineDao(), clock)
        records = PersonalRecordRepositoryImpl(db.personalRecordDao())
        benchId = db.exerciseDao().insert(exerciseEntity("Bench"))
        squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
    }

    @After
    fun tearDown() = db.close()

    /** Adds a ticked working set to a fresh workout of [exerciseId] and returns (workoutId, setId). */
    private suspend fun doneSet(
        exerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean = false,
        inWorkout: Long? = null,
    ): Pair<Long, Long> {
        val workoutId = inWorkout ?: workouts.startWorkout(day)
        val entry = workouts.addExercise(workoutId, exerciseId)
        val setId = workouts.addSet(entry, weightKg, reps, isWarmup)
        clock.now += 1_000L
        workouts.setSetCompleted(setId, true)
        // startWorkout hands back the running workout if there is one, so finish it to get a new one next time.
        if (inWorkout == null) workouts.finishWorkout(workoutId)
        return workoutId to setId
    }

    private suspend fun recordsOf(workoutId: Long): List<PersonalRecord> = records.observeForWorkout(workoutId).first()

    private fun List<PersonalRecord>.types(): Set<PersonalRecordType> = map { it.type }.toSet()

    @Test
    fun firstSetOfAnExerciseIsABaselineNotARecord() = runTest {
        val (workoutId, _) = doneSet(benchId, 100.0, 5)

        assertTrue(recordsOf(workoutId).isEmpty())
    }

    @Test
    fun beatingAnEarlierSetStoresRecordsOnThatSet() = runTest {
        doneSet(benchId, 100.0, 5)
        clock.now = 50_000L

        val (workoutId, setId) = doneSet(benchId, 105.0, 5)

        val stored = recordsOf(workoutId)
        assertEquals(setOf(WEIGHT, ESTIMATED_ONE_REP_MAX), stored.types())
        assertTrue(stored.all { it.setId == setId && it.exerciseId == benchId })
        assertEquals(105.0, stored.single { it.type == WEIGHT }.value, 0.0)
        assertEquals("achievedAt is when the set was ticked", clock.now, stored.first().achievedAt)
    }

    @Test
    fun recordsAreOnlyComparedWithTheSameExercise() = runTest {
        doneSet(squatId, 200.0, 5)

        val (workoutId, _) = doneSet(benchId, 100.0, 5)

        assertTrue(recordsOf(workoutId).isEmpty())
    }

    @Test
    fun tyingTheBestIsNotARecord() = runTest {
        doneSet(benchId, 100.0, 5)

        val (workoutId, _) = doneSet(benchId, 100.0, 5)

        assertTrue(recordsOf(workoutId).isEmpty())
    }

    @Test
    fun moreRepsAtTheSameWeightIsARepsRecordWithThatWeight() = runTest {
        doneSet(benchId, 100.0, 5)

        val (workoutId, _) = doneSet(benchId, 100.0, 8)

        val reps = recordsOf(workoutId).single { it.type == REPS_AT_WEIGHT }
        assertEquals(8.0, reps.value, 0.0)
        assertEquals(100.0, reps.weightKg ?: -1.0, 0.0)
    }

    @Test
    fun setsThatAreNotTickedNeverHaveRecordsOrBlockThem() = runTest {
        // A heavy set that was never ticked must not raise the bar.
        val untickedWorkout = workouts.startWorkout(day)
        val untickedEntry = workouts.addExercise(untickedWorkout, benchId)
        workouts.addSet(untickedEntry, 150.0, 5)
        workouts.finishWorkout(untickedWorkout)
        doneSet(benchId, 100.0, 5)

        val (workoutId, _) = doneSet(benchId, 105.0, 5)

        assertEquals(setOf(WEIGHT, ESTIMATED_ONE_REP_MAX), recordsOf(workoutId).types())
        assertTrue("The unticked set has no records", recordsOf(untickedWorkout).isEmpty())
    }

    @Test
    fun warmUpsNeitherSetNorRaiseRecords() = runTest {
        doneSet(benchId, 100.0, 5)
        val (warmupWorkout, _) = doneSet(benchId, 120.0, 5, isWarmup = true)
        assertTrue(recordsOf(warmupWorkout).isEmpty())

        val (workoutId, _) = doneSet(benchId, 105.0, 5)

        assertEquals(setOf(WEIGHT, ESTIMATED_ONE_REP_MAX), recordsOf(workoutId).types())
    }

    @Test
    fun untickingRemovesTheRecordsAndTickingAgainRestoresThem() = runTest {
        doneSet(benchId, 100.0, 5)
        val (workoutId, setId) = doneSet(benchId, 105.0, 5)

        workouts.setSetCompleted(setId, false)
        assertTrue(recordsOf(workoutId).isEmpty())

        workouts.setSetCompleted(setId, true)
        assertEquals(setOf(WEIGHT, ESTIMATED_ONE_REP_MAX), recordsOf(workoutId).types())
    }

    @Test
    fun editingATickedSetRecalculatesItsRecords() = runTest {
        doneSet(benchId, 100.0, 5)
        val (workoutId, setId) = doneSet(benchId, 105.0, 5)

        // Lowering the weight below the best removes the records...
        workouts.updateSetWeightAndReps(setId, 95.0, 5)
        assertTrue(recordsOf(workoutId).isEmpty())

        // ...and raising it again brings them back, with the new value.
        workouts.updateSetWeightAndReps(setId, 110.0, 5)
        assertEquals(110.0, recordsOf(workoutId).single { it.type == WEIGHT }.value, 0.0)

        // updateSet (the dialog path) is re-checked too.
        workouts.updateSet(setId, 100.0, 5, isWarmup = false, note = null)
        assertTrue(recordsOf(workoutId).isEmpty())
    }

    @Test
    fun switchingASetToWarmUpRemovesItsRecords() = runTest {
        doneSet(benchId, 100.0, 5)
        val (workoutId, setId) = doneSet(benchId, 105.0, 5)

        workouts.setSetWarmup(setId, true)
        assertTrue(recordsOf(workoutId).isEmpty())

        workouts.setSetWarmup(setId, false)
        assertEquals(setOf(WEIGHT, ESTIMATED_ONE_REP_MAX), recordsOf(workoutId).types())
    }

    @Test
    fun editingWhileNotTickedStoresNothing() = runTest {
        doneSet(benchId, 100.0, 5)
        val workoutId = workouts.startWorkout(day)
        val entry = workouts.addExercise(workoutId, benchId)
        val setId = workouts.addSet(entry, 0.0, 0)

        workouts.updateSetWeightAndReps(setId, 120.0, 5)

        assertTrue(recordsOf(workoutId).isEmpty())
    }

    @Test
    fun deletingASetOrWorkoutRemovesItsRecords() = runTest {
        doneSet(benchId, 100.0, 5)
        val (firstWorkout, firstSet) = doneSet(benchId, 105.0, 5)
        val (secondWorkout, _) = doneSet(benchId, 110.0, 5)
        assertTrue(recordsOf(firstWorkout).isNotEmpty())
        assertTrue(recordsOf(secondWorkout).isNotEmpty())

        workouts.deleteSet(firstSet)
        assertTrue(recordsOf(firstWorkout).isEmpty())

        workouts.deleteWorkout(secondWorkout)
        assertTrue(records.observeForExercise(benchId).first().isEmpty())
    }
}
