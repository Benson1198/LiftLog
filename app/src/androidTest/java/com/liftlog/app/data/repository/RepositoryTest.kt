package com.liftlog.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.db.LiftLogDatabase
import com.liftlog.app.data.db.createEmptyInMemoryDatabase
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.model.TrackingType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

/** Exercises the repositories end to end against an in-memory database. */
@RunWith(AndroidJUnit4::class)
class RepositoryTest {

    private class FakeClock(var now: Long = 1_000L) : Clock {
        override fun nowMillis(): Long = now
    }

    private lateinit var db: LiftLogDatabase
    private lateinit var clock: FakeClock
    private lateinit var exercises: ExerciseRepositoryImpl
    private lateinit var workouts: WorkoutRepositoryImpl
    private lateinit var routines: RoutineRepositoryImpl

    private val today = LocalDate.of(2026, 12, 28)

    @Before
    fun setUp() {
        db = createEmptyInMemoryDatabase()
        clock = FakeClock()
        exercises = ExerciseRepositoryImpl(db.exerciseDao())
        workouts = WorkoutRepositoryImpl(db.workoutDao(), db.routineDao(), clock)
        routines = RoutineRepositoryImpl(db.routineDao(), db.workoutDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun customExerciseLifecycle() = runTest {
        val id = exercises.createCustomExercise("  Zercher Squat  ", MuscleGroup.QUADS, Equipment.BARBELL)

        val created = exercises.getExercise(id)!!
        assertEquals("Zercher Squat", created.name)
        assertTrue(created.isCustom)

        exercises.updateCustomExercise(created.copy(name = "Zercher Squat 2", muscleGroup = MuscleGroup.GLUTES))
        assertEquals(MuscleGroup.GLUTES, exercises.getExercise(id)!!.muscleGroup)

        val found = exercises.observeExercises(ExerciseFilter(query = " zercher ")).first()
        assertEquals(listOf("Zercher Squat 2"), found.map { it.name })

        assertTrue(exercises.deleteCustomExercise(id))
        assertNull(exercises.getExercise(id))
        assertFalse("Deleting a missing exercise reports false", exercises.deleteCustomExercise(id))
    }

    @Test
    fun muscleGroupsListBuiltInOnesFirstThenAddedOnesWithTheirCounts() = runTest {
        exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        exercises.createCustomExercise("Press", MuscleGroup.CHEST, Equipment.BARBELL)
        assertTrue(exercises.addMuscleGroup("  Neck "))
        assertTrue(exercises.addMuscleGroup("Adductors"))
        exercises.createCustomExercise("Neck Curl", MuscleGroup.custom("Neck"), Equipment.OTHER)

        val groups = exercises.observeMuscleGroups().first()

        assertEquals(MuscleGroup.entries, groups.take(MuscleGroup.entries.size).map { it.group })
        assertEquals(
            listOf(MuscleGroup.custom("Adductors") to 0, MuscleGroup.custom("Neck") to 1),
            groups.drop(MuscleGroup.entries.size).map { it.group to it.exerciseCount },
        )
        assertEquals(2, groups.first { it.group == MuscleGroup.CHEST }.exerciseCount)
    }

    @Test
    fun addingAMuscleGroupTwiceOrWithABlankNameIsRefused() = runTest {
        assertTrue(exercises.addMuscleGroup("Neck"))

        assertFalse(exercises.addMuscleGroup("neck"))
        assertFalse(exercises.addMuscleGroup("   "))
        assertEquals(1, exercises.observeMuscleGroups().first().count { !it.group.isBuiltIn })
    }

    @Test
    fun anExerciseFiledUnderAnAddedGroupIsFoundByThatGroupAndKeepsItsGroupAfterReload() = runTest {
        val neck = MuscleGroup.custom("Neck")
        val id = exercises.createCustomExercise("Neck Curl", neck, Equipment.OTHER)

        val found = exercises.observeExercises(ExerciseFilter(muscleGroup = neck)).first()

        assertEquals(listOf("Neck Curl"), found.map { it.name })
        assertEquals(neck, exercises.getExercise(id)!!.muscleGroup)
        // Its group is known even if the group's own row were missing.
        assertTrue(exercises.observeMuscleGroups().first().any { it.group == neck && it.exerciseCount == 1 })
        assertFalse(exercises.addMuscleGroup("NECK"))
    }

    @Test
    fun nameExistsTrimsIgnoresCaseAndHonoursTheExcludedId() = runTest {
        val id = exercises.createCustomExercise("Zercher Squat", MuscleGroup.QUADS, Equipment.BARBELL)

        assertTrue(exercises.nameExists("  zercher squat "))
        assertFalse(exercises.nameExists("zercher squat", excludeId = id))
        assertFalse(exercises.nameExists("Front Squat"))
    }

    @Test
    fun nameExistsIgnoresCaseInEveryAlphabet() = runTest {
        exercises.createCustomExercise("Étirement", MuscleGroup.ABS, Equipment.BODYWEIGHT)
        exercises.createCustomExercise("Ñandú Curl", MuscleGroup.BICEPS, Equipment.DUMBBELL)

        assertTrue(exercises.nameExists("étirement"))
        assertTrue(exercises.nameExists("ÉTIREMENT"))
        assertTrue(exercises.nameExists("ñandú curl"))
        assertFalse(exercises.nameExists("etirement"))
    }

    @Test
    fun searchTreatsPercentAndUnderscoreAsPlainText() = runTest {
        exercises.createCustomExercise("100% Effort", MuscleGroup.CARDIO, Equipment.OTHER)
        exercises.createCustomExercise("Leg_Press", MuscleGroup.QUADS, Equipment.MACHINE)
        exercises.createCustomExercise("Leg Press", MuscleGroup.QUADS, Equipment.MACHINE)

        fun names(query: String) = runBlocking { exercises.observeExercises(ExerciseFilter(query = query)).first().map { it.name } }

        assertEquals(listOf("100% Effort"), names("%"))
        assertEquals(listOf("Leg_Press"), names("_"))
        assertEquals(listOf("Leg_Press"), names("g_P"))
        assertTrue(names("%%%").isEmpty())
    }

    @Test
    fun aSecondStartWhileOneIsInProgressReturnsTheSameWorkout() = runTest {
        val first = workouts.startWorkout(today)
        val second = workouts.startWorkout(today, name = "Another")

        assertEquals(first, second)
        assertNull(workouts.observeWorkout(first).first()!!.name)

        workouts.finishWorkout(first)
        val third = workouts.startWorkout(today)
        assertTrue("after finishing, a new workout can start", third != first)
    }

    @Test
    fun presetExercisesCannotBeEditedOrDeleted() = runTest {
        val presetId = db.exerciseDao().insert(
            com.liftlog.app.data.db.exerciseEntity("Preset", isCustom = false),
        )

        exercises.updateCustomExercise(exercises.getExercise(presetId)!!.copy(name = "Hacked"))
        assertFalse(exercises.deleteCustomExercise(presetId))

        assertEquals("Preset", exercises.getExercise(presetId)!!.name)
    }

    @Test
    fun loggingAWorkoutEndToEnd() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)

        val workoutId = workouts.startWorkout(today, name = "  Push day ")
        val entry = workouts.addExercise(workoutId, bench)
        val warmup = workouts.addSet(entry, 40.0, 10, isWarmup = true)
        val working = workouts.addSet(entry, 80.0, 8)

        clock.now = 2_000L
        workouts.setSetCompleted(warmup, true)
        workouts.setSetCompleted(working, true)
        workouts.setSetCompleted(working, false)
        workouts.updateSet(working, 82.5, 7, isWarmup = false, note = "  slow  ")

        val active = workouts.observeActiveWorkout().first()!!
        assertEquals("Push day", active.name)
        assertFalse(active.isFinished)
        val sets = active.exercises.single().sets
        assertEquals(2_000L, sets[0].completedAt)
        assertTrue(sets[0].isWarmup)
        assertNull(sets[1].completedAt)
        assertEquals(82.5, sets[1].weightKg, 0.0)
        assertEquals("slow", sets[1].note)

        clock.now = 3_000L
        workouts.finishWorkout(workoutId)

        val finished = workouts.observeWorkout(workoutId).first()!!
        assertTrue(finished.isFinished)
        assertEquals(3_000L, finished.endedAt)
        assertNull(workouts.observeActiveWorkout().first())

        workouts.reopenWorkout(workoutId)
        assertNotNull(workouts.observeActiveWorkout().first())
    }

    @Test
    fun granularSetEditsThroughTheRepository() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val workoutId = workouts.startWorkout(today)
        val entry = workouts.addExercise(workoutId, bench)
        val set = workouts.addSet(entry, 60.0, 10)

        workouts.updateSetWeightAndReps(set, 62.5, 9)
        workouts.setSetWarmup(set, true)
        workouts.setSetNote(set, "  slow  ")

        val stored = workouts.observeWorkout(workoutId).first()!!.exercises.single().sets.single()
        assertEquals(62.5, stored.weightKg, 0.0)
        assertEquals(9, stored.reps)
        assertTrue(stored.isWarmup)
        assertEquals("slow", stored.note)

        workouts.setSetNote(set, "   ")
        assertNull(workouts.observeWorkout(workoutId).first()!!.exercises.single().sets.single().note)
    }

    @Test
    fun duplicateSetAndDeleteSet() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val workoutId = workouts.startWorkout(today)
        val entry = workouts.addExercise(workoutId, bench)
        val set = workouts.addSet(entry, 60.0, 10)

        val copy = workouts.duplicateSet(set)!!
        assertEquals(2, workouts.observeWorkout(workoutId).first()!!.exercises.single().sets.size)

        workouts.deleteSet(copy)
        assertEquals(1, workouts.observeWorkout(workoutId).first()!!.exercises.single().sets.size)
        assertNull(workouts.duplicateSet(copy))
    }

    @Test
    fun aDeletedSetCanBeRestoredWithItsValuesAndRecords() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val workoutId = workouts.startWorkout(today)
        val entry = workouts.addExercise(workoutId, bench)
        workouts.addSet(entry, 60.0, 10)
        val heavy = workouts.addSet(entry, 100.0, 5, note = "paused")
        workouts.addSet(entry, 90.0, 6)
        workouts.setSetCompleted(heavy, true)
        val before = workouts.observeWorkout(workoutId).first()!!.exercises.single().sets[1]

        workouts.deleteSet(heavy)
        assertEquals(2, workouts.observeWorkout(workoutId).first()!!.exercises.single().sets.size)
        val restoredId = workouts.restoreSet(entry, before)!!

        val sets = workouts.observeWorkout(workoutId).first()!!.exercises.single().sets
        assertEquals(listOf(60.0, 100.0, 90.0), sets.map { it.weightKg })
        val restored = sets[1]
        assertEquals(restoredId, restored.id)
        assertEquals("paused", restored.note)
        assertNotNull("The tick comes back", restored.completedAt)

        // Deleting the exercise entry as well makes the restore a harmless no-op.
        workouts.removeExercise(entry)
        assertNull(workouts.restoreSet(entry, before))
    }

    @Test
    fun updateWorkoutDetailsTrimsAndMovesTheDate() = runTest {
        val workoutId = workouts.startWorkout(today)

        workouts.updateWorkoutDetails(workoutId, name = " Legs ", note = "   ", date = today.minusDays(1))

        val workout = workouts.observeWorkout(workoutId).first()!!
        assertEquals("Legs", workout.name)
        assertNull("A blank note is stored as null", workout.note)
        assertEquals(today.minusDays(1), workout.date)
    }

    @Test
    fun copyingAWorkoutMakesAFinishedUntickedCopyOnTheChosenDate() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val row = exercises.createCustomExercise("Row", MuscleGroup.BACK, Equipment.BARBELL)
        val sourceId = workouts.startWorkout(today, name = "Upper")
        val benchEntry = workouts.addExercise(sourceId, bench)
        workouts.addSet(benchEntry, 40.0, 10, isWarmup = true)
        val workingSet = workouts.addSet(benchEntry, 80.0, 8, note = "paused")
        workouts.addExercise(sourceId, row)
        workouts.setSetCompleted(workingSet, true)
        workouts.updateWorkoutDetails(sourceId, name = "Upper", note = "felt good", date = today)
        workouts.finishWorkout(sourceId)
        clock.now = 5_000L
        val target = today.plusDays(7)

        val copyId = workouts.copyWorkout(sourceId, target)!!

        val copy = workouts.observeWorkout(copyId).first()!!
        assertTrue(copyId != sourceId)
        assertEquals(target, copy.date)
        assertEquals("Upper", copy.name)
        assertEquals("felt good", copy.note)
        assertTrue("The copy is finished so it shows in History", copy.isFinished)
        assertEquals(5_000L, copy.startedAt)
        assertEquals(5_000L, copy.endedAt)
        assertEquals(listOf("Bench", "Row"), copy.exercises.map { it.exercise.name })
        val benchSets = copy.exercises[0].sets
        assertEquals(listOf(40.0 to 10, 80.0 to 8), benchSets.map { it.weightKg to it.reps })
        assertEquals(listOf(true, false), benchSets.map { it.isWarmup })
        assertEquals(listOf(null, "paused"), benchSets.map { it.note })
        assertTrue("Copied sets are not ticked", benchSets.all { it.completedAt == null })
        assertTrue(copy.exercises[1].sets.isEmpty())

        // The original is untouched, and the copy appears in the history with no counted sets.
        val original = workouts.observeWorkout(sourceId).first()!!
        assertEquals(today, original.date)
        assertNotNull(original.exercises[0].sets[1].completedAt)
        val summaries = workouts.observeWorkoutSummaries().first()
        assertEquals(setOf(sourceId, copyId), summaries.map { it.id }.toSet())
        assertEquals(0, summaries.first { it.id == copyId }.setCount)
        assertEquals(1, summaries.first { it.id == sourceId }.setCount)
    }

    @Test
    fun copyingAWorkoutDoesNotCreateRecordsAndMissingSourcesReturnNull() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val sourceId = workouts.startWorkout(today)
        val entry = workouts.addExercise(sourceId, bench)
        val set = workouts.addSet(entry, 100.0, 5)
        workouts.setSetCompleted(set, true)
        workouts.finishWorkout(sourceId)
        val recordsBefore = db.personalRecordDao().observeForWorkout(sourceId).first().size

        val copyId = workouts.copyWorkout(sourceId, today.plusDays(1))!!

        assertTrue(db.personalRecordDao().observeForWorkout(copyId).first().isEmpty())
        assertEquals(recordsBefore, db.personalRecordDao().observeForWorkout(sourceId).first().size)
        assertNull(workouts.copyWorkout(999_999L, today))
        // Copying also works while another workout is in progress.
        val active = workouts.startWorkout(today)
        assertEquals(active, workouts.observeActiveWorkout().first()!!.id)
        assertNotNull(workouts.copyWorkout(sourceId, today.plusDays(2)))
        assertEquals(active, workouts.observeActiveWorkout().first()!!.id)
    }

    @Test
    fun cardioValuesAreStoredCopiedAndCountedAsASet() = runTest {
        val run = exercises.createCustomExercise("Hill Run", MuscleGroup.CARDIO, Equipment.OTHER, TrackingType.CARDIO)
        assertEquals(TrackingType.CARDIO, exercises.getExercise(run)!!.tracking)
        val sourceId = workouts.startWorkout(today)
        val entry = workouts.addExercise(sourceId, run)
        val set = workouts.addSet(entry, 0.0, 0)

        workouts.updateSetCardioValues(set, durationSeconds = 1_800, distanceMeters = 5_200.0, calories = 320)
        // Typing weight or reps (or ticking) afterwards leaves the cardio values alone.
        workouts.updateSetWeightAndReps(set, 0.0, 0)
        workouts.setSetCompleted(set, true)

        val stored = workouts.observeWorkout(sourceId).first()!!.exercises.single().sets.single()
        assertEquals(1_800, stored.durationSeconds)
        assertEquals(5_200.0, stored.distanceMeters, 0.0)
        assertEquals(320, stored.calories)
        assertTrue(stored.hasValues)

        // A cardio set with no reps still counts as a done set, and adds no volume or records.
        workouts.finishWorkout(sourceId)
        val summary = workouts.observeWorkoutSummaries().first().single { it.id == sourceId }
        assertEquals(1, summary.setCount)
        assertEquals(0.0, summary.volumeKg, 0.0)
        assertTrue(db.personalRecordDao().observeForWorkout(sourceId).first().isEmpty())

        // Duplicating and copying the workout keep the values.
        val duplicate = workouts.duplicateSet(set)!!
        val copyId = workouts.copyWorkout(sourceId, today.plusDays(1))!!
        val duplicated = workouts.observeWorkout(sourceId).first()!!.exercises.single().sets.single { it.id == duplicate }
        assertEquals(listOf(1_800, 5_200.0, 320), listOf(duplicated.durationSeconds, duplicated.distanceMeters, duplicated.calories))
        val copied = workouts.observeWorkout(copyId).first()!!.exercises.single().sets.first()
        assertEquals(listOf(1_800, 5_200.0, 320), listOf(copied.durationSeconds, copied.distanceMeters, copied.calories))
        assertNull(copied.completedAt)
    }

    @Test
    fun previousPerformanceIsTheLastEarlierWorkoutsTickedWorkingSets() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        assertNull("Never done", workouts.previousPerformance(bench, excludeWorkoutId = 0, onOrBefore = today))

        fun log(date: LocalDate, vararg sets: Triple<Double, Int, Boolean>): Long {
            return kotlinx.coroutines.runBlocking {
                val id = workouts.startWorkout(date)
                val entry = workouts.addExercise(id, bench)
                sets.forEach { (kg, reps, ticked) ->
                    val set = workouts.addSet(entry, kg, reps)
                    if (ticked) workouts.setSetCompleted(set, true)
                }
                workouts.finishWorkout(id)
                id
            }
        }
        val older = log(today.minusDays(9), Triple(60.0, 10, true))
        val newer = log(today.minusDays(3), Triple(80.0, 8, true), Triple(82.5, 6, true), Triple(90.0, 3, false))
        val current = workouts.startWorkout(today)

        val previous = workouts.previousPerformance(bench, excludeWorkoutId = current, onOrBefore = today)!!

        assertEquals(today.minusDays(3), previous.date)
        assertEquals("Unticked sets are not counted", listOf(80.0 to 8, 82.5 to 6), previous.sets.map { it.weightKg to it.reps })
        // The workout being edited is never its own "last time", and a workout dated later is not "before".
        assertEquals(today.minusDays(9), workouts.previousPerformance(bench, newer, today)!!.date)
        assertEquals(today.minusDays(9), workouts.previousPerformance(bench, current, today.minusDays(5))!!.date)
        assertNull(workouts.previousPerformance(bench, older, today.minusDays(10)))
    }

    @Test
    fun aWorkoutStartedFromARoutineStartsFromLastTime() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val past = workouts.startWorkout(today.minusDays(2))
        val entry = workouts.addExercise(past, bench)
        workouts.setSetCompleted(workouts.addSet(entry, 80.0, 8), true)
        workouts.setSetCompleted(workouts.addSet(entry, 77.5, 6), true)
        workouts.finishWorkout(past)
        val routineId = routines.createRoutine("Push", listOf(bench to 3))

        val started = workouts.startWorkoutFromRoutine(routineId, today)

        val sets = workouts.observeWorkout(started).first()!!.exercises.single().sets
        assertEquals(listOf(80.0 to 8, 77.5 to 6, 77.5 to 6), sets.map { it.weightKg to it.reps })
        assertTrue("Pre-filled sets are not ticked", sets.all { it.completedAt == null })
    }

    @Test
    fun recentExercisesAreTheOnesUsedInWorkoutsNewestFirst() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val squat = exercises.createCustomExercise("Squat", MuscleGroup.QUADS, Equipment.BARBELL)
        val row = exercises.createCustomExercise("Row", MuscleGroup.BACK, Equipment.BARBELL)
        assertTrue("Nothing used yet", exercises.observeRecentExercises(8).first().isEmpty())

        val older = workouts.startWorkout(today.minusDays(3))
        workouts.addExercise(older, bench)
        workouts.addExercise(older, squat)
        workouts.finishWorkout(older)
        val newer = workouts.startWorkout(today.minusDays(1))
        workouts.addExercise(newer, squat)
        workouts.addExercise(newer, row)

        val recent = exercises.observeRecentExercises(8).first().map { it.name }

        assertEquals("Each exercise once, the most recently used first", setOf("Squat", "Row"), recent.take(2).toSet())
        assertEquals(listOf("Squat", "Row", "Bench").size, recent.size)
        assertEquals("Bench", recent.last())
        assertEquals("The limit is respected", 1, exercises.observeRecentExercises(1).first().size)
    }

    @Test
    fun repeatingAWorkoutCopiesItsSetsUntickedAndKeepsOnlyOneActiveWorkout() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val past = workouts.startWorkout(today.minusDays(2), "Push day")
        val entry = workouts.addExercise(past, bench)
        workouts.setSetCompleted(workouts.addSet(entry, 80.0, 8, note = "felt good"), true)
        workouts.setSetCompleted(workouts.addSet(entry, 82.5, 6), true)
        workouts.finishWorkout(past)

        val started = workouts.startWorkoutFromPrevious(past, today)!!

        val workout = workouts.observeWorkout(started).first()!!
        assertFalse("The repeat is a workout in progress", workout.isFinished)
        assertEquals("Push day", workout.name)
        assertEquals(today, workout.date)
        val sets = workout.exercises.single().sets
        assertEquals(listOf(80.0 to 8, 82.5 to 6), sets.map { it.weightKg to it.reps })
        assertTrue("Nothing is ticked", sets.all { it.completedAt == null })
        assertNull("Notes are not carried over", sets.first().note)
        assertEquals("A second tap reports the workout already in progress", started, workouts.startWorkoutFromPrevious(past, today))
    }

    @Test
    fun anExercisesHistoryListsTickedWorkingSetsPerWorkoutNewestFirst() = runTest {
        val progress = ProgressRepositoryImpl(db.progressDao())
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val other = exercises.createCustomExercise("Row", MuscleGroup.BACK, Equipment.BARBELL)
        assertTrue(progress.observeExerciseHistory(bench).first().isEmpty())

        val first = workouts.startWorkout(today.minusDays(7))
        val firstEntry = workouts.addExercise(first, bench)
        workouts.setSetCompleted(workouts.addSet(firstEntry, 70.0, 10), true)
        workouts.setSetCompleted(workouts.addSet(firstEntry, 75.0, 8), true)
        workouts.addSet(firstEntry, 80.0, 5) // not ticked
        workouts.setSetCompleted(workouts.addSet(firstEntry, 40.0, 12, isWarmup = true), true)
        workouts.finishWorkout(first)
        val second = workouts.startWorkout(today)
        workouts.setSetCompleted(workouts.addSet(workouts.addExercise(second, bench), 85.0, 5), true)
        workouts.setSetCompleted(workouts.addSet(workouts.addExercise(second, other), 60.0, 10), true)

        val history = progress.observeExerciseHistory(bench).first()

        assertEquals(listOf(today, today.minusDays(7)), history.map { it.date })
        assertEquals(listOf(85.0 to 5), history[0].sets.map { it.weightKg to it.reps })
        assertEquals(listOf(70.0 to 10, 75.0 to 8), history[1].sets.map { it.weightKg to it.reps })
        assertEquals("Positions count up within a session", listOf(0, 1), history[1].sets.map { it.position })
    }

    @Test
    fun renamingAUserGroupMovesItsExercisesAndDeletingNeedsItToBeEmpty() = runTest {
        exercises.addMuscleGroup("Neck")
        val curl = exercises.createCustomExercise("Neck Curl", MuscleGroup.custom("Neck"), Equipment.OTHER)

        assertFalse("Not while it holds an exercise", exercises.deleteMuscleGroup(MuscleGroup.custom("Neck")))
        assertFalse("Built-in groups are fixed", exercises.renameMuscleGroup(MuscleGroup.CHEST, "Pecs"))
        assertFalse("Blank", exercises.renameMuscleGroup(MuscleGroup.custom("Neck"), "  "))
        exercises.addMuscleGroup("Grip")
        assertFalse("Another group has the name", exercises.renameMuscleGroup(MuscleGroup.custom("Neck"), "grip"))

        assertTrue(exercises.renameMuscleGroup(MuscleGroup.custom("Neck"), "  Neck and traps "))

        assertEquals(MuscleGroup.custom("Neck and traps"), exercises.getExercise(curl)!!.muscleGroup)
        val groups = exercises.observeMuscleGroups().first().filter { !it.group.isBuiltIn }
        assertEquals(listOf("Grip", "Neck and traps"), groups.map { it.group.customName })
        assertEquals(1, groups.single { it.group.customName == "Neck and traps" }.exerciseCount)

        assertTrue("A change of letter case is allowed", exercises.renameMuscleGroup(MuscleGroup.custom("Grip"), "GRIP"))
        assertTrue(exercises.deleteCustomExercise(curl))
        assertTrue(exercises.deleteMuscleGroup(MuscleGroup.custom("Neck and traps")))
        assertEquals(listOf("GRIP"), exercises.observeMuscleGroups().first().filter { !it.group.isBuiltIn }.map { it.group.customName })
    }

    @Test
    fun anExerciseKeepsItsTrackingTypeWhenEdited() = runTest {
        val id = exercises.createCustomExercise("Double Unders", MuscleGroup.CARDIO, Equipment.OTHER, TrackingType.TIME_SKIPS)
        assertEquals(TrackingType.TIME_SKIPS, exercises.getExercise(id)!!.tracking)

        exercises.updateCustomExercise(exercises.getExercise(id)!!.copy(name = "Double Unders 2"))
        assertEquals(TrackingType.TIME_SKIPS, exercises.getExercise(id)!!.tracking)

        exercises.updateCustomExercise(exercises.getExercise(id)!!.copy(tracking = TrackingType.CARDIO))
        assertEquals(TrackingType.CARDIO, exercises.getExercise(id)!!.tracking)

        // Without a type, an exercise logs weight and reps as before.
        val plain = exercises.createCustomExercise("Zercher", MuscleGroup.QUADS, Equipment.BARBELL)
        assertEquals(TrackingType.WEIGHT_REPS, exercises.getExercise(plain)!!.tracking)
    }

    @Test
    fun routineFromWorkoutCountsOnlyWorkingSets() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val stretch = exercises.createCustomExercise("Stretch", MuscleGroup.ABS, Equipment.BODYWEIGHT)
        val workoutId = workouts.startWorkout(today)
        val benchEntry = workouts.addExercise(workoutId, bench)
        workouts.addSet(benchEntry, 40.0, 10, isWarmup = true)
        workouts.addSet(benchEntry, 80.0, 8)
        workouts.addSet(benchEntry, 80.0, 8)
        workouts.addExercise(workoutId, stretch)
        workouts.addSet(workouts.observeWorkout(workoutId).first()!!.exercises[1].id, 0.0, 30, isWarmup = true)

        val routineId = routines.createRoutineFromWorkout(workoutId, " Push ")!!

        val routine = routines.observeRoutine(routineId).first()!!
        assertEquals("Push", routine.name)
        assertEquals(listOf("Bench", "Stretch"), routine.exercises.map { it.exercise.name })
        assertEquals(listOf(2, null), routine.exercises.map { it.targetSets })
        assertNull(routines.createRoutineFromWorkout(999_999L, "Ghost"))
    }

    @Test
    fun startingFromARoutineCopiesItsExercises() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val row = exercises.createCustomExercise("Row", MuscleGroup.BACK, Equipment.BARBELL)
        val routineId = routines.createRoutine("Upper", listOf(row to 3, bench to 3))

        val workoutId = workouts.startWorkoutFromRoutine(routineId, today)

        val workout = workouts.observeWorkout(workoutId).first()!!
        assertEquals(routineId, workout.routineId)
        assertEquals("The workout is named after the routine", "Upper", workout.name)
        assertEquals(listOf("Row", "Bench"), workout.exercises.map { it.exercise.name })
        // Each exercise starts with its target number of empty working sets to fill in.
        workout.exercises.forEach { entry ->
            assertEquals(3, entry.sets.size)
            assertTrue(entry.sets.all { it.weightKg == 0.0 && it.reps == 0 && !it.isWarmup && !it.isCompleted })
        }
    }

    @Test
    fun anExerciseWithoutATargetStartsWithNoSets() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val routineId = routines.createRoutine("Open", listOf(bench to null))

        val workout = workouts.observeWorkout(workouts.startWorkoutFromRoutine(routineId, today)).first()!!

        assertTrue(workout.exercises.single().sets.isEmpty())
    }

    @Test
    fun startingARoutineWhileAWorkoutIsInProgressChangesNothing() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val routineId = routines.createRoutine("Push", listOf(bench to 3))
        val activeId = workouts.startWorkout(today)

        val returned = workouts.startWorkoutFromRoutine(routineId, today)

        assertEquals(activeId, returned)
        val active = workouts.observeWorkout(activeId).first()!!
        assertTrue("The running workout is left as it was", active.exercises.isEmpty())
        assertEquals(1, workouts.observeWorkoutsBetween(today, today).first().size)
    }

    @Test
    fun startingADeletedRoutineStartsABlankWorkout() = runTest {
        val routineId = routines.createRoutine("Gone", emptyList())
        routines.deleteRoutine(routineId)

        val workout = workouts.observeWorkout(workouts.startWorkoutFromRoutine(routineId, today)).first()!!

        assertNull(workout.routineId)
        assertNull(workout.name)
        assertTrue(workout.exercises.isEmpty())
    }

    @Test
    fun deletingARoutineKeepsTheWorkoutsStartedFromIt() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val routineId = routines.createRoutine("Push", listOf(bench to 2))
        val workoutId = workouts.startWorkoutFromRoutine(routineId, today)

        routines.deleteRoutine(routineId)

        val workout = workouts.observeWorkout(workoutId).first()!!
        assertEquals("Push", workout.name)
        assertNull(workout.routineId)
        assertEquals(2, workout.exercises.single().sets.size)
    }

    @Test
    fun routineFromWorkoutCapsTargetSetsAtTheEditorLimit() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val workoutId = workouts.startWorkout(today)
        val entry = workouts.addExercise(workoutId, bench)
        repeat(RoutineRules.MAX_TARGET_SETS + 5) { workouts.addSet(entry, 60.0, 5) }

        val routineId = routines.createRoutineFromWorkout(workoutId, "Volume")!!

        val saved = routines.observeRoutine(routineId).first()!!
        assertEquals(RoutineRules.MAX_TARGET_SETS, saved.exercises.single().targetSets)
    }

    @Test
    fun updatingARoutineReplacesItsNameAndExercises() = runTest {
        val bench = exercises.createCustomExercise("Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val row = exercises.createCustomExercise("Row", MuscleGroup.BACK, Equipment.BARBELL)
        val routineId = routines.createRoutine("Upper", listOf(bench to 3, row to 3))

        val updated = routines.updateRoutine(routineId, "  Pull  ", listOf(row to 5))

        assertTrue(updated)
        val routine = routines.observeRoutine(routineId).first()!!
        assertEquals("Pull", routine.name)
        assertEquals(listOf("Row"), routine.exercises.map { it.exercise.name })
        assertEquals(listOf(5), routine.exercises.map { it.targetSets })
        assertFalse("A routine that is gone is not recreated", routines.updateRoutine(999_999L, "Ghost", listOf(row to 3)))
        assertEquals(1, routines.observeRoutines().first().size)
    }

    @Test
    fun deletingAWorkoutRemovesItFromHistory() = runTest {
        val workoutId = workouts.startWorkout(today)
        assertEquals(listOf(today), workouts.observeWorkoutDates().first())

        workouts.deleteWorkout(workoutId)

        assertNull(workouts.observeWorkout(workoutId).first())
        assertTrue(workouts.observeWorkoutDates().first().isEmpty())
        assertTrue(workouts.observeWorkoutsBetween(today, today).first().isEmpty())
    }
}
