package com.liftlog.app.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.entity.BodyWeightEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun deletingAnExerciseRemovesItFromRoutines() = runTest {
        val bench = db.exerciseDao().insert(exerciseEntity("Bench"))
        val dao = db.routineDao()
        val id = dao.createRoutine("Push", listOf(bench to 3))

        db.exerciseDao().deleteCustom(bench)

        assertEquals(0, dao.observe(id).first()!!.exercises.size)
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
