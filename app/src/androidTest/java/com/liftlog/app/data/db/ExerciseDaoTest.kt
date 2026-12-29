package com.liftlog.app.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.seed.ExerciseSeed
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.TrackingType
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
    fun seededCardioExercisesLogCardioValuesAndEverythingElseWeightAndReps() = runTest {
        db = createSeededInMemoryDatabase()
        val all = db.exerciseDao().observeFiltered("", null, null).first()
        val tracking = all.associate { it.name to it.tracking }

        listOf("Treadmill Run", "Stationary Bike", "Rowing Machine", "Elliptical").forEach { name ->
            assertEquals(name, TrackingType.CARDIO, tracking[name])
        }
        assertEquals(TrackingType.TIME_SKIPS, tracking["Jump Rope"])
        assertEquals(TrackingType.WEIGHT_REPS, tracking["Barbell Bench Press"])
        assertEquals(5, all.count { it.tracking != TrackingType.WEIGHT_REPS })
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
    fun idsAndNamesListsEveryExercise() = runTest {
        db = createEmptyInMemoryDatabase()
        val dao = db.exerciseDao()
        val first = dao.insert(exerciseEntity("Bench Press"))
        val second = dao.insert(exerciseEntity("Étirement"))

        val rows = dao.getIdsAndNames()

        assertEquals(setOf(first to "Bench Press", second to "Étirement"), rows.map { it.id to it.name }.toSet())
    }

    @Test
    fun likeEscapeMakesWildcardsMatchThemselves() = runTest {
        db = createEmptyInMemoryDatabase()
        val dao = db.exerciseDao()
        dao.insertAll(listOf(exerciseEntity("100% Effort"), exerciseEntity("Leg_Press"), exerciseEntity("Leg Press"), exerciseEntity("Back\\Slash")))

        // The caller escapes %, _ and \ with a backslash.
        assertEquals(listOf("100% Effort"), dao.observeFiltered("100\\%", null, null).first().map { it.name })
        assertEquals(listOf("Leg_Press"), dao.observeFiltered("g\\_P", null, null).first().map { it.name })
        assertEquals(listOf("Back\\Slash"), dao.observeFiltered("k\\\\S", null, null).first().map { it.name })
        // An unescaped _ would be a wildcard and match both Leg_Press and Legs Press.
        assertEquals(2, dao.observeFiltered("g_P", null, null).first().size)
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
