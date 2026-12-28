package com.liftlog.app.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.seed.ExerciseSeed
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseDaoTest {

    private lateinit var db: LiftLogDatabase

    @After
    fun tearDown() = db.close()

    @Test
    fun seedCallbackInsertsEveryPreloadedExercise() = runTest {
        db = createSeededInMemoryDatabase()
        val all = db.exerciseDao().observeFiltered("", null, null).first()

        assertEquals(ExerciseSeed.all.size, all.size)
        assertTrue("Seeded exercises must not be custom", all.none { it.isCustom })
        assertTrue(all.any { it.name == "Barbell Bench Press" && it.muscleGroup == MuscleGroup.CHEST })
    }

    @Test
    fun filtersByQueryMuscleGroupAndEquipment() = runTest {
        db = createEmptyInMemoryDatabase()
        val dao = db.exerciseDao()
        dao.insertAll(
            listOf(
                exerciseEntity("Bench Press", MuscleGroup.CHEST, Equipment.BARBELL),
                exerciseEntity("Dumbbell Fly", MuscleGroup.CHEST, Equipment.DUMBBELL),
                exerciseEntity("Barbell Row", MuscleGroup.BACK, Equipment.BARBELL),
            ),
        )

        assertEquals(3, dao.observeFiltered("", null, null).first().size)
        assertEquals(listOf("Bench Press"), dao.observeFiltered("bench", null, null).first().map { it.name })
        assertEquals(
            listOf("Bench Press", "Dumbbell Fly"),
            dao.observeFiltered("", MuscleGroup.CHEST, null).first().map { it.name },
        )
        assertEquals(
            listOf("Barbell Row", "Bench Press"),
            dao.observeFiltered("", null, Equipment.BARBELL).first().map { it.name },
        )
        assertEquals(
            listOf("Bench Press"),
            dao.observeFiltered("e", MuscleGroup.CHEST, Equipment.BARBELL).first().map { it.name },
        )
        assertTrue(dao.observeFiltered("zzz", null, null).first().isEmpty())
    }

    @Test
    fun resultsAreSortedByNameIgnoringCase() = runTest {
        db = createEmptyInMemoryDatabase()
        val dao = db.exerciseDao()
        dao.insertAll(listOf(exerciseEntity("squat"), exerciseEntity("Bench"), exerciseEntity("Curl")))

        assertEquals(listOf("Bench", "Curl", "squat"), dao.observeFiltered("", null, null).first().map { it.name })
    }

    @Test
    fun countByNameIsCaseInsensitiveAndCanExcludeOneRow() = runTest {
        db = createEmptyInMemoryDatabase()
        val dao = db.exerciseDao()
        val id = dao.insert(exerciseEntity("Bench Press"))

        assertEquals(1, dao.countByName("bench press", excludeId = -1))
        assertEquals(1, dao.countByName("BENCH PRESS", excludeId = -1))
        assertEquals("Excluding itself finds nothing", 0, dao.countByName("Bench Press", excludeId = id))
        assertEquals(0, dao.countByName("Squat", excludeId = -1))
    }

    @Test
    fun deleteCustomRemovesOnlyUserExercises() = runTest {
        db = createEmptyInMemoryDatabase()
        val dao = db.exerciseDao()
        val customId = dao.insert(exerciseEntity("Mine", isCustom = true))
        val presetId = dao.insert(exerciseEntity("Preset", isCustom = false))

        assertEquals(1, dao.deleteCustom(customId))
        assertEquals(0, dao.deleteCustom(presetId))
        assertNull(dao.getById(customId))
        assertNotNull(dao.getById(presetId))
        assertFalse(dao.observeFiltered("", null, null).first().any { it.id == customId })
    }
}
