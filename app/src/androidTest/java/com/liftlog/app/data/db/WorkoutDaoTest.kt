package com.liftlog.app.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.entity.WorkoutEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutDaoTest {

    private lateinit var db: LiftLogDatabase
    private var benchId = 0L
    private var squatId = 0L

    @Before
    fun setUp() = runTest {
        db = createEmptyInMemoryDatabase()
        benchId = db.exerciseDao().insert(exerciseEntity("Bench"))
        squatId = db.exerciseDao().insert(exerciseEntity("Squat"))
    }

    @After
    fun tearDown() = db.close()

    private fun workout(
        date: LocalDate = LocalDate.of(2026, 12, 27),
        startedAt: Long = 1_000L,
        endedAt: Long? = null,
    ) = WorkoutEntity(
        date = date,
        name = "Push day",
        startedAt = startedAt,
        endedAt = endedAt,
        note = null,
        routineId = null,
    )

    @Test
    fun exercisesAndSetsKeepOrderAndAppearInWorkoutDetails() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val benchEntry = dao.addExerciseAtEnd(workoutId, benchId)
        val squatEntry = dao.addExerciseAtEnd(workoutId, squatId)
        dao.addSetAtEnd(benchEntry, 40.0, 10, isWarmup = true, note = null)
        dao.addSetAtEnd(benchEntry, 80.0, 8, isWarmup = false, note = "easy")
        dao.addSetAtEnd(squatEntry, 100.0, 5, isWarmup = false, note = null)

        val details = dao.getWorkout(workoutId)
        assertNotNull(details)
        val exercises = details!!.exercises.sortedBy { it.workoutExercise.position }
        assertEquals(listOf("Bench", "Squat"), exercises.map { it.exercise.name })
        assertEquals(listOf(0, 1), exercises.map { it.workoutExercise.position })

        val benchSets = exercises[0].sets.sortedBy { it.position }
        assertEquals(listOf(0, 1), benchSets.map { it.position })
        assertEquals(listOf(40.0, 80.0), benchSets.map { it.weightKg })
        assertTrue(benchSets[0].isWarmup)
        assertEquals("easy", benchSets[1].note)
        assertNull(benchSets[0].completedAt)
    }

    @Test
    fun duplicateSetCopiesValuesToTheEndAsNotCompleted() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val entry = dao.addExerciseAtEnd(workoutId, benchId)
        val first = dao.addSetAtEnd(entry, 82.5, 6, isWarmup = false, note = "note")
        dao.setCompletedAt(first, 5_000L)

        val copyId = dao.duplicateSetAtEnd(first)

        assertNotNull(copyId)
        val copy = dao.getSet(copyId!!)!!
        assertEquals(82.5, copy.weightKg, 0.0)
        assertEquals(6, copy.reps)
        assertEquals(1, copy.position)
        assertNull("A duplicate starts as not completed", copy.completedAt)
        assertNull("Notes are not copied", copy.note)
        assertEquals(5_000L, dao.getSet(first)!!.completedAt)
        assertNull(dao.duplicateSetAtEnd(999_999L))
    }

    @Test
    fun updateSetValuesAndCompletionAreStored() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val entry = dao.addExerciseAtEnd(workoutId, benchId)
        val setId = dao.addSetAtEnd(entry, 60.0, 10, isWarmup = false, note = null)

        dao.updateSetValues(setId, weightKg = 62.5, reps = 9, isWarmup = true, note = "grip")
        dao.setCompletedAt(setId, 9_000L)

        val set = dao.getSet(setId)!!
        assertEquals(62.5, set.weightKg, 0.0)
        assertEquals(9, set.reps)
        assertTrue(set.isWarmup)
        assertEquals("grip", set.note)
        assertEquals(9_000L, set.completedAt)

        dao.setCompletedAt(setId, null)
        assertNull(dao.getSet(setId)!!.completedAt)
    }

    @Test
    fun granularSetUpdatesChangeOnlyTheirOwnColumn() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val entry = dao.addExerciseAtEnd(workoutId, benchId)
        val setId = dao.addSetAtEnd(entry, 60.0, 10, isWarmup = false, note = "keep me")
        dao.setCompletedAt(setId, 4_000L)

        dao.updateWeightAndReps(setId, weightKg = 62.5, reps = 9)
        var set = dao.getSet(setId)!!
        assertEquals(62.5, set.weightKg, 0.0)
        assertEquals(9, set.reps)
        assertFalse(set.isWarmup)
        assertEquals("keep me", set.note)
        assertEquals(4_000L, set.completedAt)

        dao.updateWarmup(setId, true)
        set = dao.getSet(setId)!!
        assertTrue(set.isWarmup)
        assertEquals(62.5, set.weightKg, 0.0)

        dao.updateNote(setId, null)
        set = dao.getSet(setId)!!
        assertNull(set.note)
        assertTrue(set.isWarmup)
        assertEquals(4_000L, set.completedAt)
    }

    @Test
    fun deletingAWorkoutCascadesToExercisesAndSets() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val entry = dao.addExerciseAtEnd(workoutId, benchId)
        val setId = dao.addSetAtEnd(entry, 60.0, 10, isWarmup = false, note = null)

        dao.deleteWorkout(workoutId)

        assertNull(dao.getWorkout(workoutId))
        assertNull(dao.getSet(setId))
        assertNotNull("The exercise library is untouched", db.exerciseDao().getById(benchId))
    }

    @Test
    fun removingAnExerciseFromAWorkoutRemovesItsSets() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val entry = dao.addExerciseAtEnd(workoutId, benchId)
        val setId = dao.addSetAtEnd(entry, 60.0, 10, isWarmup = false, note = null)

        dao.deleteWorkoutExercise(entry)

        assertNull(dao.getSet(setId))
        assertTrue(dao.getWorkout(workoutId)!!.exercises.isEmpty())
    }

    @Test
    fun deletingALoggedExerciseRemovesItsSetsFromHistory() = runTest {
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout())
        val entry = dao.addExerciseAtEnd(workoutId, benchId)
        val setId = dao.addSetAtEnd(entry, 60.0, 10, isWarmup = false, note = null)

        db.exerciseDao().deleteCustom(benchId)

        assertNull(dao.getSet(setId))
    }

    @Test
    fun workoutsBetweenIsInclusiveAndNewestFirst() = runTest {
        val dao = db.workoutDao()
        val first = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 1)))
        val second = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 15)))
        val third = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 31)))
        dao.insertWorkout(workout(date = LocalDate.of(2027, 1, 1)))

        val ids = dao.observeWorkoutsBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
            .first().map { it.workout.id }

        assertEquals(listOf(third, second, first), ids)
    }

    /** Adds a set and ticks it as done, the way a user does after finishing it. */
    private suspend fun doneSet(
        entryId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean = false,
    ) {
        val dao = db.workoutDao()
        val id = dao.addSetAtEnd(entryId, weightKg, reps, isWarmup = isWarmup, note = null)
        dao.setCompletedAt(id, 5_000L)
    }

    @Test
    fun summariesCountWorkingSetsAndVolumeForFinishedWorkoutsNewestFirst() = runTest {
        val dao = db.workoutDao()
        val older = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 1), startedAt = 1_000L, endedAt = 61_000L))
        val newer = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 2), startedAt = 2_000L, endedAt = 3_602_000L))
        dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 3), startedAt = 3_000L)) // still in progress

        val benchEntry = dao.addExerciseAtEnd(newer, benchId)
        dao.addExerciseAtEnd(newer, squatId)
        doneSet(benchEntry, 40.0, 10, isWarmup = true) // warm-up: ignored
        doneSet(benchEntry, 80.0, 8) // 640
        doneSet(benchEntry, 82.5, 6) // 495
        doneSet(benchEntry, 90.0, 0) // empty set: ignored
        dao.addSetAtEnd(benchEntry, 100.0, 5, isWarmup = false, note = null) // never ticked: ignored

        val rows = dao.observeFinishedSummaries().first()

        assertEquals(listOf(newer, older), rows.map { it.id })
        val summary = rows.first()
        assertEquals(LocalDate.of(2026, 12, 2), summary.date)
        assertEquals("Push day", summary.name)
        assertEquals(2, summary.exerciseCount)
        assertEquals(2, summary.setCount)
        assertEquals(1135.0, summary.volumeKg, 1e-9)
        assertEquals(3_600_000L, summary.endedAt - summary.startedAt)

        val empty = rows.last()
        assertEquals(0, empty.exerciseCount)
        assertEquals(0, empty.setCount)
        assertEquals(0.0, empty.volumeKg, 0.0)
    }

    @Test
    fun progressSetPointsAreWorkingSetsOfThatExerciseOldestFirst() = runTest {
        val dao = db.workoutDao()
        val progress = db.progressDao()
        val earlier = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 1)))
        val later = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 10)))

        val benchLater = dao.addExerciseAtEnd(later, benchId)
        val benchEarlier = dao.addExerciseAtEnd(earlier, benchId)
        val squatEntry = dao.addExerciseAtEnd(later, squatId)
        doneSet(benchLater, 85.0, 5)
        doneSet(benchLater, 40.0, 10, isWarmup = true) // warm-up
        doneSet(benchLater, 90.0, 0) // no reps
        doneSet(benchLater, 0.0, 12) // no weight
        dao.addSetAtEnd(benchLater, 95.0, 3, isWarmup = false, note = null) // never ticked
        doneSet(benchEarlier, 80.0, 8)
        doneSet(squatEntry, 120.0, 5) // other exercise

        val points = progress.observeSetPoints(benchId).first()

        assertEquals(listOf(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10)), points.map { it.date })
        assertEquals(listOf(80.0, 85.0), points.map { it.weightKg })
        assertEquals(listOf(8, 5), points.map { it.reps })
    }

    @Test
    fun exercisesWithHistoryAreChartableOnesMostRecentFirst() = runTest {
        val dao = db.workoutDao()
        val progress = db.progressDao()
        val curlId = db.exerciseDao().insert(exerciseEntity("Curl"))
        val unusedId = db.exerciseDao().insert(exerciseEntity("Unused"))
        val warmupOnlyId = db.exerciseDao().insert(exerciseEntity("Warm-up only"))

        val old = dao.insertWorkout(workout(date = LocalDate.of(2026, 11, 1)))
        val recent = dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 15)))
        doneSet(dao.addExerciseAtEnd(old, benchId), 80.0, 5)
        doneSet(dao.addExerciseAtEnd(old, curlId), 20.0, 10)
        doneSet(dao.addExerciseAtEnd(recent, curlId), 22.5, 10)
        doneSet(dao.addExerciseAtEnd(recent, warmupOnlyId), 20.0, 10, isWarmup = true)
        dao.addExerciseAtEnd(recent, unusedId) // exercise with no sets

        val names = progress.observeExercisesWithHistory().first().map { it.name }

        assertEquals(listOf("Curl", "Bench"), names)
    }

    @Test
    fun setsThatWereNeverTickedDoNotCountAndUntickingRemovesThem() = runTest {
        val dao = db.workoutDao()
        val progress = db.progressDao()
        val id = dao.insertWorkout(workout(endedAt = 9_000L))
        val entry = dao.addExerciseAtEnd(id, benchId)
        val set = dao.addSetAtEnd(entry, 80.0, 8, isWarmup = false, note = null)

        // Typed but never ticked: not in History totals, not on the chart, exercise not listed.
        assertEquals(0, dao.observeFinishedSummaries().first().single().setCount)
        assertEquals(0.0, dao.observeFinishedSummaries().first().single().volumeKg, 0.0)
        assertTrue(progress.observeSetPoints(benchId).first().isEmpty())
        assertTrue(progress.observeExercisesWithHistory().first().isEmpty())

        dao.setCompletedAt(set, 5_000L)
        assertEquals(1, dao.observeFinishedSummaries().first().single().setCount)
        assertEquals(640.0, dao.observeFinishedSummaries().first().single().volumeKg, 1e-9)
        assertEquals(1, progress.observeSetPoints(benchId).first().size)
        assertEquals(listOf("Bench"), progress.observeExercisesWithHistory().first().map { it.name })

        dao.setCompletedAt(set, null)
        assertEquals(0, dao.observeFinishedSummaries().first().single().setCount)
        assertTrue(progress.observeSetPoints(benchId).first().isEmpty())
    }

    @Test
    fun summariesUpdateWhenAWorkoutIsFinishedOrDeleted() = runTest {
        val dao = db.workoutDao()
        val id = dao.insertWorkout(workout())
        assertTrue(dao.observeFinishedSummaries().first().isEmpty())

        dao.setEndedAt(id, 9_000L)
        assertEquals(listOf(id), dao.observeFinishedSummaries().first().map { it.id })

        dao.deleteWorkout(id)
        assertTrue(dao.observeFinishedSummaries().first().isEmpty())
    }

    @Test
    fun workoutDatesAreDistinctAndAscending() = runTest {
        val dao = db.workoutDao()
        dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 20)))
        dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 5)))
        dao.insertWorkout(workout(date = LocalDate.of(2026, 12, 20)))

        assertEquals(
            listOf(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 20)),
            dao.observeWorkoutDates().first(),
        )
    }

    @Test
    fun activeWorkoutIsTheLatestUnfinishedOne() = runTest {
        val dao = db.workoutDao()
        assertNull(dao.observeActiveWorkout().first())

        dao.insertWorkout(workout(startedAt = 1_000L, endedAt = 2_000L))
        val older = dao.insertWorkout(workout(startedAt = 3_000L))
        val newer = dao.insertWorkout(workout(startedAt = 4_000L))

        assertEquals(newer, dao.observeActiveWorkout().first()!!.workout.id)

        dao.setEndedAt(newer, 5_000L)
        assertEquals(older, dao.observeActiveWorkout().first()!!.workout.id)
    }

    @Test
    fun insertUnlessActiveReturnsTheWorkoutAlreadyInProgress() = runTest {
        val dao = db.workoutDao()

        val first = dao.insertUnlessActive(workout(startedAt = 1_000L))
        val second = dao.insertUnlessActive(workout(startedAt = 2_000L))
        assertEquals(first, second)
        assertEquals(1, dao.observeWorkoutDates().first().size)

        dao.setEndedAt(first, 5_000L)
        val third = dao.insertUnlessActive(workout(startedAt = 6_000L))
        assertTrue(third != first)
    }

    @Test
    fun createFromRoutineDoesNothingWhileAWorkoutIsInProgress() = runTest {
        val routineDao = db.routineDao()
        val routineId = routineDao.createRoutine("Push", listOf(benchId to 3))
        val dao = db.workoutDao()
        val active = dao.insertWorkout(workout(startedAt = 1_000L))

        val result = dao.createFromRoutine(workout(startedAt = 2_000L), routineDao.getRoutineExercises(routineId))

        assertEquals(active, result)
        assertTrue(dao.getWorkout(active)!!.exercises.isEmpty())
    }

    @Test
    fun createFromRoutineAddsExercisesInRoutineOrder() = runTest {
        val routineDao = db.routineDao()
        val routineId = routineDao.createRoutine("Push", listOf(squatId to 3, benchId to 4))
        val dao = db.workoutDao()

        val workoutId = dao.createFromRoutine(
            workout().copy(routineId = routineId),
            routineDao.getRoutineExercises(routineId),
        )

        val details = dao.getWorkout(workoutId)!!
        assertEquals(routineId, details.workout.routineId)
        assertEquals(
            listOf("Squat", "Bench"),
            details.exercises.sortedBy { it.workoutExercise.position }.map { it.exercise.name },
        )
        // Each exercise gets its target number of empty working sets, numbered from 0.
        val ordered = details.exercises.sortedBy { it.workoutExercise.position }
        assertEquals(listOf(3, 4), ordered.map { it.sets.size })
        ordered.forEach { entry ->
            assertEquals((0 until entry.sets.size).toList(), entry.sets.sortedBy { it.position }.map { it.position })
            assertTrue(entry.sets.all { it.weightKg == 0.0 && it.reps == 0 && !it.isWarmup && it.completedAt == null })
        }
    }

    @Test
    fun deletingARoutineKeepsWorkoutsDoneFromIt() = runTest {
        val routineDao = db.routineDao()
        val routineId = routineDao.createRoutine("Push", listOf(benchId to 3))
        val dao = db.workoutDao()
        val workoutId = dao.insertWorkout(workout().copy(routineId = routineId))

        routineDao.delete(routineId)

        val remaining = dao.getWorkoutEntity(workoutId)
        assertNotNull(remaining)
        assertNull(remaining!!.routineId)
        assertFalse(routineDao.getRoutineExercises(routineId).isNotEmpty())
    }
}
