package com.liftlog.app.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.entity.BodyWeightEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutineAndBodyWeightDaoTest {

    private lateinit var db: LiftLogDatabase

    @Before
    fun setUp() {
        db = createEmptyInMemoryDatabase()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun routineKeepsExerciseOrderAndTargetSets() = runTest {
        val bench = db.exerciseDao().insert(exerciseEntity("Bench"))
        val row = db.exerciseDao().insert(exerciseEntity("Row"))
        val dao = db.routineDao()

        val id = dao.createRoutine("Upper", listOf(row to 3, bench to null))

        val routine = dao.observe(id).first()!!
        assertEquals("Upper", routine.routine.name)
        val ordered = routine.exercises.sortedBy { it.routineExercise.position }
        assertEquals(listOf("Row", "Bench"), ordered.map { it.exercise.name })
        assertEquals(listOf(3, null), ordered.map { it.routineExercise.targetSets })
    }

    @Test
    fun routinesAreListedByNameAndCanBeRenamedAndDeleted() = runTest {
        val dao = db.routineDao()
        val b = dao.createRoutine("beta", emptyList())
        dao.createRoutine("Alpha", emptyList())

        assertEquals(listOf("Alpha", "beta"), dao.observeAll().first().map { it.routine.name })

        dao.rename(b, "Gamma")
        assertEquals(listOf("Alpha", "Gamma"), dao.observeAll().first().map { it.routine.name })

        dao.delete(b)
        assertNull(dao.observe(b).first())
    }

    @Test
    fun updateRoutineRenamesAndReplacesExercisesInOrder() = runTest {
        val bench = db.exerciseDao().insert(exerciseEntity("Bench"))
        val row = db.exerciseDao().insert(exerciseEntity("Row"))
        val squat = db.exerciseDao().insert(exerciseEntity("Squat"))
        val dao = db.routineDao()
        val id = dao.createRoutine("Upper", listOf(bench to 3, row to 4))

        val updated = dao.updateRoutine(id, "Full body", listOf(squat to 5, bench to null, row to 2))

        assertTrue(updated)
        val routine = dao.observe(id).first()!!
        assertEquals("Full body", routine.routine.name)
        val ordered = routine.exercises.sortedBy { it.routineExercise.position }
        assertEquals(listOf("Squat", "Bench", "Row"), ordered.map { it.exercise.name })
        assertEquals(listOf(0, 1, 2), ordered.map { it.routineExercise.position })
        assertEquals(listOf(5, null, 2), ordered.map { it.routineExercise.targetSets })
    }

    @Test
    fun updateRoutineCanEmptyTheExerciseList() = runTest {
        val bench = db.exerciseDao().insert(exerciseEntity("Bench"))
        val dao = db.routineDao()
        val id = dao.createRoutine("Push", listOf(bench to 3))

        dao.updateRoutine(id, "Push", emptyList())

        assertEquals(0, dao.observe(id).first()!!.exercises.size)
    }

    @Test
    fun updateRoutineOfAMissingRoutineChangesNothing() = runTest {
        val bench = db.exerciseDao().insert(exerciseEntity("Bench"))
        val dao = db.routineDao()
        val id = dao.createRoutine("Push", listOf(bench to 3))

        assertFalse(dao.updateRoutine(id + 100, "Ghost", listOf(bench to 1)))

        assertEquals(listOf("Push"), dao.observeAll().first().map { it.routine.name })
        assertEquals(1, dao.getRoutineExercises(id).size)
    }

    @Test
    fun deletingAnExerciseRemovesItFromRoutines() = runTest {
        val bench = db.exerciseDao().insert(exerciseEntity("Bench"))
        val dao = db.routineDao()
        val id = dao.createRoutine("Push", listOf(bench to 3))

        db.exerciseDao().deleteCustom(bench)

        assertEquals(0, dao.observe(id).first()!!.exercises.size)
    }

    @Test
    fun saveWithoutReplacingAddsOrReplacesTheReadingOnThatDate() = runTest {
        val dao = db.bodyWeightDao()
        val day = LocalDate.of(2026, 12, 1)

        dao.save(day, 80.0, replacingId = null)
        dao.save(day, 79.0, replacingId = null)

        val entries = dao.observeAll().first()
        assertEquals(1, entries.size)
        assertEquals(79.0, entries.single().weightKg, 0.0)
    }

    @Test
    fun editingTheWeightKeepsTheSameRow() = runTest {
        val dao = db.bodyWeightDao()
        val day = LocalDate.of(2026, 12, 1)
        dao.save(day, 80.0, replacingId = null)
        val original = dao.observeAll().first().single()

        dao.save(day, 78.5, replacingId = original.id)

        val updated = dao.observeAll().first().single()
        assertEquals(original.id, updated.id)
        assertEquals(78.5, updated.weightKg, 0.0)
    }

    @Test
    fun movingAReadingToAFreeDateLeavesNothingOnTheOldDate() = runTest {
        val dao = db.bodyWeightDao()
        val oldDay = LocalDate.of(2026, 12, 1)
        val newDay = LocalDate.of(2026, 12, 5)
        dao.save(oldDay, 80.0, replacingId = null)
        val original = dao.observeAll().first().single()

        dao.save(newDay, 79.0, replacingId = original.id)

        val entries = dao.observeAll().first()
        assertEquals(listOf(newDay), entries.map { it.date })
        assertEquals(79.0, entries.single().weightKg, 0.0)
    }

    @Test
    fun movingAReadingOntoATakenDateReplacesThatReadingAndRemovesTheOldOne() = runTest {
        val dao = db.bodyWeightDao()
        val first = LocalDate.of(2026, 12, 1)
        val second = LocalDate.of(2026, 12, 5)
        dao.save(first, 80.0, replacingId = null)
        dao.save(second, 85.0, replacingId = null)
        val moving = dao.observeAll().first().first { it.date == first }

        dao.save(second, 79.0, replacingId = moving.id)

        val entries = dao.observeAll().first()
        assertEquals(listOf(second), entries.map { it.date })
        assertEquals(79.0, entries.single().weightKg, 0.0)
    }

    @Test
    fun replacingAReadingThatNoLongerExistsJustSavesTheNewOne() = runTest {
        val dao = db.bodyWeightDao()
        val day = LocalDate.of(2026, 12, 1)

        dao.save(day, 80.0, replacingId = 999_999L)

        assertEquals(listOf(80.0), dao.observeAll().first().map { it.weightKg })
    }

    @Test
    fun bodyWeightKeepsOneReadingPerDateAndSortsByDate() = runTest {
        val dao = db.bodyWeightDao()
        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 2)

        dao.upsert(BodyWeightEntity(date = day2, weightKg = 80.0))
        dao.upsert(BodyWeightEntity(date = day1, weightKg = 81.0))
        dao.upsert(BodyWeightEntity(date = day2, weightKg = 79.5))

        val entries = dao.observeAll().first()
        assertEquals(listOf(day1, day2), entries.map { it.date })
        assertEquals(listOf(81.0, 79.5), entries.map { it.weightKg })

        dao.delete(entries.first().id)
        assertEquals(listOf(day2), dao.observeAll().first().map { it.date })
    }
}
