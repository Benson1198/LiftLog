package com.liftlog.app.ui.workouts

import androidx.lifecycle.SavedStateHandle
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.domain.repository.WorkoutRepository
import com.liftlog.app.domain.timer.RestTimerState
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakePersonalRecordRepository
import com.liftlog.app.testing.FakeRestTimer
import com.liftlog.app.testing.FakeRoutineRepository
import com.liftlog.app.testing.FakeSettingsRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val WORKOUT_ID = 1L

/** One in-memory workout; just enough behavior for the ViewModel tests. */
private class FakeWorkoutRepository(initial: Workout?) : WorkoutRepository {
    val workout = MutableStateFlow(initial)
    var finished = false
    var deleted = false
    private var nextId = 100L

    override fun observeWorkout(id: Long): Flow<Workout?> = workout
    override fun observeActiveWorkout(): Flow<Workout?> = workout
    override fun observeWorkoutsBetween(start: LocalDate, end: LocalDate): Flow<List<Workout>> = emptyFlow()
    override fun observeWorkoutSummaries(): Flow<List<WorkoutSummary>> = emptyFlow()
    override fun observeWorkoutDates(): Flow<List<LocalDate>> = emptyFlow()
    override suspend fun startWorkout(date: LocalDate, name: String?): Long = WORKOUT_ID
    override suspend fun startWorkoutFromRoutine(routineId: Long, date: LocalDate): Long = WORKOUT_ID
    override suspend fun reopenWorkout(id: Long) = Unit
    override suspend fun copyWorkout(sourceId: Long, date: LocalDate): Long? = null
    override suspend fun updateSet(setId: Long, weightKg: Double, reps: Int, isWarmup: Boolean, note: String?) = Unit

    override suspend fun finishWorkout(id: Long) {
        finished = true
    }

    override suspend fun deleteWorkout(id: Long) {
        deleted = true
        workout.value = null
    }

    override suspend fun updateWorkoutDetails(id: Long, name: String?, note: String?, date: LocalDate) {
        workout.value = workout.value?.copy(name = name?.trim()?.takeIf { it.isNotEmpty() }, note = note, date = date)
    }

    /** What [previousPerformance] answers, by exercise id; empty means "never done". */
    val previous = mutableMapOf<Long, PreviousPerformance>()

    override suspend fun startWorkoutFromPrevious(sourceId: Long, date: LocalDate): Long? = null

    override suspend fun previousPerformance(exerciseId: Long, excludeWorkoutId: Long, onOrBefore: LocalDate): PreviousPerformance? =
        previous[exerciseId]

    override suspend fun addExercise(workoutId: Long, exerciseId: Long): Long {
        val id = nextId++
        val entry = WorkoutExercise(
            id = id,
            exercise = Exercise(exerciseId, "Exercise $exerciseId", MuscleGroup.CHEST, Equipment.BARBELL),
            position = workout.value!!.exercises.size,
            sets = emptyList(),
        )
        workout.value = workout.value!!.let { it.copy(exercises = it.exercises + entry) }
        return id
    }

    override suspend fun removeExercise(workoutExerciseId: Long) {
        workout.value = workout.value!!.let { w -> w.copy(exercises = w.exercises.filter { it.id != workoutExerciseId }) }
    }

    override suspend fun addSet(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
        durationSeconds: Int,
        distanceMeters: Double,
        calories: Int,
    ): Long {
        val id = nextId++
        mapExercise(workoutExerciseId) { entry ->
            entry.copy(
                sets = entry.sets + WorkoutSet(
                    id = id,
                    position = entry.sets.size,
                    weightKg = weightKg,
                    reps = reps,
                    isWarmup = isWarmup,
                    note = note,
                    durationSeconds = durationSeconds,
                    distanceMeters = distanceMeters,
                    calories = calories,
                ),
            )
        }
        return id
    }

    override suspend fun updateSetWeightAndReps(setId: Long, weightKg: Double, reps: Int) =
        mapSet(setId) { it.copy(weightKg = weightKg, reps = reps) }

    override suspend fun updateSetCardioValues(setId: Long, durationSeconds: Int, distanceMeters: Double, calories: Int) =
        mapSet(setId) { it.copy(durationSeconds = durationSeconds, distanceMeters = distanceMeters, calories = calories) }

    override suspend fun setSetWarmup(setId: Long, isWarmup: Boolean) = mapSet(setId) { it.copy(isWarmup = isWarmup) }

    override suspend fun setSetNote(setId: Long, note: String?) =
        mapSet(setId) { it.copy(note = note?.trim()?.takeIf { text -> text.isNotEmpty() }) }

    override suspend fun setSetCompleted(setId: Long, completed: Boolean) =
        mapSet(setId) { it.copy(completedAt = if (completed) 5_000L else null) }

    override suspend fun duplicateSet(setId: Long): Long? {
        val source = workout.value!!.exercises.flatMap { e -> e.sets.map { e.id to it } }.firstOrNull { it.second.id == setId }
            ?: return null
        val set = source.second
        return addSet(
            source.first, set.weightKg, set.reps, set.isWarmup, null, set.durationSeconds, set.distanceMeters, set.calories,
        )
    }

    override suspend fun restoreSet(workoutExerciseId: Long, set: WorkoutSet): Long? {
        if (workout.value!!.exercises.none { it.id == workoutExerciseId }) return null
        val id = nextId++
        mapExercise(workoutExerciseId) { entry -> entry.copy(sets = (entry.sets + set.copy(id = id)).sortedBy { it.position }) }
        return id
    }

    override suspend fun deleteSet(setId: Long) {
        workout.value = workout.value!!.let { w ->
            w.copy(exercises = w.exercises.map { e -> e.copy(sets = e.sets.filter { it.id != setId }) })
        }
    }

    private fun mapExercise(id: Long, transform: (WorkoutExercise) -> WorkoutExercise) {
        workout.value = workout.value!!.let { w -> w.copy(exercises = w.exercises.map { if (it.id == id) transform(it) else it }) }
    }

    private fun mapSet(setId: Long, transform: (WorkoutSet) -> WorkoutSet) {
        workout.value = workout.value!!.let { w ->
            w.copy(exercises = w.exercises.map { e -> e.copy(sets = e.sets.map { if (it.id == setId) transform(it) else it }) })
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveWorkoutViewModelTest {

    private val benchEntryId = 10L
    private val emptyWorkout = Workout(
        id = WORKOUT_ID,
        date = LocalDate.of(2026, 12, 28),
        name = "Push day",
        startedAt = 4_000L,
        endedAt = null,
        note = null,
        routineId = null,
        exercises = listOf(
            WorkoutExercise(
                id = benchEntryId,
                exercise = Exercise(1, "Bench", MuscleGroup.CHEST, Equipment.BARBELL),
                position = 0,
                sets = emptyList(),
            ),
        ),
    )

    private lateinit var repository: FakeWorkoutRepository
    private lateinit var routines: FakeRoutineRepository
    private lateinit var personalRecords: FakePersonalRecordRepository
    private lateinit var restTimer: FakeRestTimer
    private lateinit var settings: FakeSettingsRepository
    private lateinit var clock: FakeClock
    private lateinit var savedState: SavedStateHandle
    private lateinit var viewModel: ActiveWorkoutViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeWorkoutRepository(emptyWorkout)
        settings = FakeSettingsRepository()
        clock = FakeClock()
        savedState = SavedStateHandle(mapOf(ActiveWorkoutViewModel.ARG_WORKOUT_ID to WORKOUT_ID))
        routines = FakeRoutineRepository()
        personalRecords = FakePersonalRecordRepository()
        restTimer = FakeRestTimer()
        viewModel = ActiveWorkoutViewModel(savedState, repository, routines, personalRecords, settings, restTimer, clock)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectAll() {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) { viewModel.uiState.collect() }
        backgroundScope.launch(dispatcher) { viewModel.elapsedMillis.collect() }
        backgroundScope.launch(dispatcher) { viewModel.restState.collect() }
    }

    private fun sets(): List<WorkoutSet> = repository.workout.value!!.exercises.single().sets

    @Test
    fun `groups the workout's personal records by the set that set them`() = runTest {
        collectAll()
        assertTrue((viewModel.uiState.value as ActiveWorkoutUiState.Content).records.isEmpty())

        fun record(id: Long, setId: Long, type: PersonalRecordType) =
            PersonalRecord(id, exerciseId = 1L, type = type, value = 100.0, weightKg = null, setId = setId, achievedAt = 0L)
        personalRecords.records.value = listOf(
            record(1, setId = 10, type = PersonalRecordType.WEIGHT),
            record(2, setId = 10, type = PersonalRecordType.ESTIMATED_ONE_REP_MAX),
            record(3, setId = 11, type = PersonalRecordType.WEIGHT),
        )

        val records = (viewModel.uiState.value as ActiveWorkoutUiState.Content).records
        assertEquals(setOf(10L, 11L), records.keys)
        assertEquals(2, records.getValue(10L).size)
        assertEquals(1, records.getValue(11L).size)
    }

    @Test
    fun `shows the workout with the chosen unit`() = runTest {
        collectAll()
        settings.unit.value = WeightUnit.LB

        val state = viewModel.uiState.value as ActiveWorkoutUiState.Content
        assertEquals("Push day", state.workout.name)
        assertEquals(WeightUnit.LB, state.unit)
    }

    @Test
    fun `a missing workout shows not found`() = runTest {
        repository.workout.value = null
        collectAll()

        assertEquals(ActiveWorkoutUiState.NotFound, viewModel.uiState.value)
    }

    @Test
    fun `add set on an empty exercise starts at zero`() = runTest {
        collectAll()

        viewModel.onAddSet(benchEntryId)

        assertEquals(1, sets().size)
        assertEquals(0.0, sets().single().weightKg, 0.0)
        assertEquals(0, sets().single().reps)
        assertFalse(sets().single().isWarmup)
    }

    @Test
    fun `add set copies weight and reps from the last set but is always a working set`() = runTest {
        collectAll()
        repository.addSet(benchEntryId, 40.0, 10, isWarmup = true)
        repository.addSet(benchEntryId, 80.0, 8)
        repository.addSet(benchEntryId, 82.5, 6, isWarmup = true)

        viewModel.onAddSet(benchEntryId)

        val added = sets().last()
        assertEquals(82.5, added.weightKg, 0.0)
        assertEquals(6, added.reps)
        assertFalse("A new set is a working set even after a warm-up", added.isWarmup)
        assertNull(added.completedAt)
    }

    private fun lastTime(vararg sets: Pair<Double, Int>) = PreviousPerformance(
        date = LocalDate.of(2026, 12, 20),
        sets = sets.mapIndexed { i, (kg, reps) -> WorkoutSet(position = i, weightKg = kg, reps = reps) },
    )

    @Test
    fun `the state carries how each exercise went last time`() = runTest {
        val bench = lastTime(80.0 to 8)
        repository.previous[1L] = bench
        collectAll()

        assertEquals(bench, (viewModel.uiState.value as ActiveWorkoutUiState.Content).previous[1L])
    }

    @Test
    fun `the first set of an exercise starts from last time`() = runTest {
        repository.previous[1L] = lastTime(80.0 to 8, 80.0 to 7, 77.5 to 6)
        collectAll()

        viewModel.onAddSet(benchEntryId)

        assertEquals(80.0, sets().single().weightKg, 0.0)
        assertEquals(8, sets().single().reps)
    }

    @Test
    fun `an empty set is followed by the matching set from last time`() = runTest {
        repository.previous[1L] = lastTime(80.0 to 8, 80.0 to 7, 77.5 to 6)
        collectAll()
        repository.addSet(benchEntryId, 0.0, 0) // a blank target set made by a routine

        viewModel.onAddSet(benchEntryId)

        // One working set exists, so the new one is the second: last time's second set.
        assertEquals(80.0 to 7, sets().last().weightKg to sets().last().reps)
    }

    @Test
    fun `a set that already has values is copied even when last time differs`() = runTest {
        repository.previous[1L] = lastTime(60.0 to 12)
        collectAll()
        repository.addSet(benchEntryId, 85.0, 5)

        viewModel.onAddSet(benchEntryId)

        assertEquals(85.0 to 5, sets().last().weightKg to sets().last().reps)
    }

    @Test
    fun `past the end of last time's sets the last one is used`() = runTest {
        repository.previous[1L] = lastTime(80.0 to 8, 75.0 to 10)
        collectAll()
        repository.addSet(benchEntryId, 0.0, 0)
        repository.addSet(benchEntryId, 0.0, 0)

        viewModel.onAddSet(benchEntryId)

        assertEquals(75.0 to 10, sets().last().weightKg to sets().last().reps)
    }

    @Test
    fun `finishing with a summary finishes the workout and adds up the ticked sets`() = runTest {
        collectAll()
        val a = repository.addSet(benchEntryId, 80.0, 8)
        repository.addSet(benchEntryId, 90.0, 3) // not ticked
        viewModel.onToggleCompleted(sets().single { it.id == a })
        assertEquals(null, viewModel.finishSummary.value)

        viewModel.onFinishWithSummary()

        assertTrue(repository.finished)
        val summary = viewModel.finishSummary.value!!
        assertEquals(1, summary.setCount)
        assertEquals(640.0, summary.volumeKg, 1e-9)
        assertEquals("Push day", summary.name)
    }

    @Test
    fun `finishing twice only counts once`() = runTest {
        collectAll()

        viewModel.onFinishWithSummary()
        val first = viewModel.finishSummary.value
        repository.finished = false
        viewModel.onFinishWithSummary()

        assertFalse("The second tap does nothing", repository.finished)
        assertEquals(first, viewModel.finishSummary.value)
    }

    @Test
    fun `a deleted set can be undone and comes back where it was with its values`() = runTest {
        collectAll()
        repository.addSet(benchEntryId, 60.0, 10)
        val middle = repository.addSet(benchEntryId, 80.0, 8)
        repository.addSet(benchEntryId, 100.0, 3)
        viewModel.onToggleCompleted(sets().single { it.id == middle })

        viewModel.onDeleteSet(middle)
        assertEquals(2, sets().size)
        val offer = viewModel.deletedSet.value!!
        assertEquals(80.0, offer.set.weightKg, 0.0)

        viewModel.onUndoDeleteSet()

        assertEquals(listOf(60.0, 80.0, 100.0), sets().map { it.weightKg })
        assertTrue("The tick comes back too", sets()[1].isCompleted)
        assertNull(viewModel.deletedSet.value)
    }

    @Test
    fun `dismissing an old undo offer leaves a newer one alone`() = runTest {
        collectAll()
        val first = repository.addSet(benchEntryId, 60.0, 10)
        val second = repository.addSet(benchEntryId, 70.0, 10)

        viewModel.onDeleteSet(first)
        val firstOffer = viewModel.deletedSet.value!!
        viewModel.onDeleteSet(second)
        viewModel.onDeletedSetDismissed(firstOffer.id)

        assertEquals(70.0, viewModel.deletedSet.value!!.set.weightKg, 0.0)
        viewModel.onDeletedSetDismissed(viewModel.deletedSet.value!!.id)
        assertNull(viewModel.deletedSet.value)
    }

    @Test
    fun `duplicate set copies weight reps and warm-up flag`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 40.0, 10, isWarmup = true)

        viewModel.onDuplicateSet(id)

        assertEquals(2, sets().size)
        assertEquals(40.0, sets()[1].weightKg, 0.0)
        assertTrue(sets()[1].isWarmup)
    }

    @Test
    fun `typed kilograms are stored as typed`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 0.0, 0)

        viewModel.onSetValuesChange(id, "82,5", "8")

        assertEquals(82.5, sets().single().weightKg, 1e-9)
        assertEquals(8, sets().single().reps)
    }

    @Test
    fun `typed pounds are converted to kilograms for storage`() = runTest {
        collectAll()
        settings.unit.value = WeightUnit.LB
        val id = repository.addSet(benchEntryId, 0.0, 0)

        viewModel.onSetValuesChange(id, "135", "5")

        assertEquals(UnitConverter.lbToKg(135.0), sets().single().weightKg, 1e-9)
    }

    @Test
    fun `invalid text never overwrites stored values`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onSetValuesChange(id, "abc", "x")
        viewModel.onSetValuesChange(id, "-1", "-3")
        viewModel.onSetValuesChange(id, "1e300", "99999999999")

        assertEquals(80.0, sets().single().weightKg, 0.0)
        assertEquals(8, sets().single().reps)
    }

    @Test
    fun `one invalid field does not stop the other from being saved`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onSetValuesChange(id, "85", "99999999999")
        assertEquals(85.0, sets().single().weightKg, 1e-9)
        assertEquals(8, sets().single().reps)

        viewModel.onSetValuesChange(id, "abc", "6")
        assertEquals(85.0, sets().single().weightKg, 1e-9)
        assertEquals(6, sets().single().reps)
    }

    @Test
    fun `typed cardio values are stored as seconds, meters and calories`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 0.0, 0)

        viewModel.onCardioValuesChange(id, "30", "5,2", "320")

        val set = sets().single()
        assertEquals(1_800, set.durationSeconds)
        assertEquals(5_200.0, set.distanceMeters, 1e-6)
        assertEquals(320, set.calories)
        assertEquals("Cardio values do not touch weight or reps", 0.0, set.weightKg, 0.0)
    }

    @Test
    fun `typed miles are converted to meters when the unit is pounds`() = runTest {
        collectAll()
        settings.unit.value = WeightUnit.LB
        val id = repository.addSet(benchEntryId, 0.0, 0)

        viewModel.onCardioValuesChange(id, "", "3", "")

        assertEquals(3 * UnitConverter.METERS_PER_MILE, sets().single().distanceMeters, 1e-6)
    }

    @Test
    fun `invalid cardio text never overwrites stored values and one bad field does not block the others`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 0.0, 0, durationSeconds = 600, distanceMeters = 2_000.0, calories = 150)

        viewModel.onCardioValuesChange(id, "abc", "-1", "x")
        assertEquals(600, sets().single().durationSeconds)
        assertEquals(2_000.0, sets().single().distanceMeters, 0.0)
        assertEquals(150, sets().single().calories)

        viewModel.onCardioValuesChange(id, "20", "abc", "200")
        assertEquals(1_200, sets().single().durationSeconds)
        assertEquals(2_000.0, sets().single().distanceMeters, 0.0)
        assertEquals(200, sets().single().calories)
    }

    @Test
    fun `add set and duplicate set carry the cardio values over`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 0.0, 0, durationSeconds = 900, distanceMeters = 3_000.0, calories = 210)

        viewModel.onAddSet(benchEntryId)
        viewModel.onDuplicateSet(id)

        sets().drop(1).forEach { added ->
            assertEquals(900, added.durationSeconds)
            assertEquals(3_000.0, added.distanceMeters, 0.0)
            assertEquals(210, added.calories)
        }
        assertEquals(3, sets().size)
    }

    @Test
    fun `a value for a set that no longer exists is ignored`() = runTest {
        collectAll()

        viewModel.onSetValuesChange(999_999L, "80", "8")

        assertTrue(sets().isEmpty())
    }

    @Test
    fun `clearing a field stores zero`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onSetValuesChange(id, "", "")

        assertEquals(0.0, sets().single().weightKg, 0.0)
        assertEquals(0, sets().single().reps)
    }

    @Test
    fun `warm-up and completed toggle back and forth`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onToggleWarmup(sets().single())
        assertTrue(sets().single().isWarmup)
        viewModel.onToggleWarmup(sets().single())
        assertFalse(sets().single().isWarmup)

        viewModel.onToggleCompleted(sets().single())
        assertNotNull(sets().single().completedAt)
        viewModel.onToggleCompleted(sets().single())
        assertNull(sets().single().completedAt)
        assertEquals(id, sets().single().id)
    }

    @Test
    fun `ticking a cardio set does not start the rest countdown, but jump rope sets do`() = runTest {
        collectAll()
        settings.rest.value = RestTimerSettings(enabled = true, seconds = 90)
        fun setTracking(tracking: TrackingType) {
            repository.workout.value = repository.workout.value!!.let { w ->
                w.copy(exercises = w.exercises.map { it.copy(exercise = it.exercise.copy(tracking = tracking)) })
            }
        }
        repository.addSet(benchEntryId, 0.0, 0, durationSeconds = 1_800)

        setTracking(TrackingType.CARDIO)
        viewModel.onToggleCompleted(sets().single())
        assertTrue(restTimer.started.isEmpty())
        assertTrue(sets().single().isCompleted)

        viewModel.onToggleCompleted(sets().single())
        setTracking(TrackingType.TIME_SKIPS)
        viewModel.onToggleCompleted(sets().single())
        assertEquals(listOf(90), restTimer.started)
    }

    @Test
    fun `ticking a set starts the rest countdown with the default rest time`() = runTest {
        collectAll()
        settings.rest.value = RestTimerSettings(enabled = true, seconds = 120)
        repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onToggleCompleted(sets().single())

        assertEquals(listOf(120), restTimer.started)
    }

    @Test
    fun `unticking a set does not start or stop the countdown`() = runTest {
        collectAll()
        repository.addSet(benchEntryId, 80.0, 8)
        viewModel.onToggleCompleted(sets().single())
        restTimer.started.clear()

        viewModel.onToggleCompleted(sets().single())

        assertTrue(restTimer.started.isEmpty())
        assertEquals(0, restTimer.stopCount)
    }

    @Test
    fun `with the rest timer switched off ticking a set starts nothing`() = runTest {
        collectAll()
        settings.rest.value = RestTimerSettings(enabled = false, seconds = 90)
        repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onToggleCompleted(sets().single())

        assertTrue(restTimer.started.isEmpty())
        assertNotNull("the set is still ticked", sets().single().completedAt)
    }

    @Test
    fun `ticking a set of a finished workout does not start the countdown`() = runTest {
        repository.workout.value = emptyWorkout.copy(endedAt = 7_500L)
        collectAll()
        repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onToggleCompleted(sets().single())

        assertTrue(restTimer.started.isEmpty())
    }

    @Test
    fun `finishing the workout cancels the countdown`() = runTest {
        collectAll()
        viewModel.onFinish { }
        assertEquals(1, restTimer.stopCount)
    }

    @Test
    fun `discarding the workout cancels the countdown`() = runTest {
        collectAll()
        viewModel.onDiscard { }
        assertEquals(1, restTimer.stopCount)
    }

    @Test
    fun `the rest buttons are passed to the timer`() = runTest {
        collectAll()

        viewModel.onRestAdjust(15)
        viewModel.onRestAdjust(-15)
        viewModel.onRestSkip()

        assertEquals(listOf(15, -15), restTimer.adjustments)
        assertEquals(1, restTimer.stopCount)
    }

    @Test
    fun `the rest bar follows the timer state`() = runTest {
        clock.now = 10_000L
        collectAll()
        assertEquals(RestTimerUiState.Hidden, viewModel.restState.value)

        restTimer.state.value = RestTimerState.Running(endsAtMillis = 40_000L, totalMillis = 60_000L)
        val running = viewModel.restState.value as RestTimerUiState.Running
        assertEquals(30_000L, running.remainingMillis)
        assertEquals(0.5f, running.fractionLeft, 0.0001f)

        restTimer.state.value = RestTimerState.Finished
        assertEquals(RestTimerUiState.Finished, viewModel.restState.value)

        restTimer.state.value = RestTimerState.Idle
        assertEquals(RestTimerUiState.Hidden, viewModel.restState.value)
    }

    @Test
    fun `set note is saved trimmed and a blank note clears it`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onSaveSetNote(id, "  felt heavy ")
        assertEquals("felt heavy", sets().single().note)

        viewModel.onSaveSetNote(id, "   ")
        assertNull(sets().single().note)
    }

    @Test
    fun `delete set removes it`() = runTest {
        collectAll()
        val id = repository.addSet(benchEntryId, 80.0, 8)

        viewModel.onDeleteSet(id)

        assertTrue(sets().isEmpty())
    }

    @Test
    fun `removing an exercise takes it out of the workout`() = runTest {
        collectAll()

        viewModel.onRemoveExercise(benchEntryId)

        assertTrue(repository.workout.value!!.exercises.isEmpty())
    }

    @Test
    fun `an exercise chosen in the picker is added to the end of the workout`() = runTest {
        collectAll()

        viewModel.onExercisePicked(7L)
        viewModel.onExercisePicked(8L)

        val exercises = repository.workout.value!!.exercises
        assertEquals(listOf("Bench", "Exercise 7", "Exercise 8"), exercises.map { it.exercise.name })
    }

    @Test
    fun `rename trims and a blank name clears it`() = runTest {
        collectAll()

        viewModel.onRename("  Legs ")
        assertEquals("Legs", repository.workout.value!!.name)

        viewModel.onRename("   ")
        assertNull(repository.workout.value!!.name)
    }

    @Test
    fun `changing the date keeps the name`() = runTest {
        collectAll()

        viewModel.onDateChange(LocalDate.of(2026, 12, 1))

        assertEquals(LocalDate.of(2026, 12, 1), repository.workout.value!!.date)
        assertEquals("Push day", repository.workout.value!!.name)
    }

    @Test
    fun `finish marks the workout finished then reports done`() = runTest {
        collectAll()
        var done = false

        viewModel.onFinish { done = true }

        assertTrue(repository.finished)
        assertTrue(done)
    }

    @Test
    fun `a second tap on finish or discard is ignored so the screen is only closed once`() = runTest {
        collectAll()
        var closed = 0

        viewModel.onFinish { closed++ }
        viewModel.onFinish { closed++ }
        viewModel.onDiscard { closed++ }

        assertEquals(1, closed)
        assertTrue(repository.finished)
        assertFalse("discard must not run after finish", repository.deleted)
    }

    @Test
    fun `discard deletes the workout then reports done`() = runTest {
        collectAll()
        var done = false

        viewModel.onDiscard { done = true }

        assertTrue(repository.deleted)
        assertTrue(done)
    }

    @Test
    fun `elapsed time counts from the start while in progress`() = runTest {
        settings.showTime.value = true
        clock.now = 9_000L
        collectAll()

        assertEquals(5_000L, viewModel.elapsedMillis.value)
    }

    @Test
    fun `elapsed time of a finished workout is fixed`() = runTest {
        settings.showTime.value = true
        repository.workout.value = emptyWorkout.copy(endedAt = 7_500L)
        clock.now = 99_000L
        collectAll()

        assertEquals(3_500L, viewModel.elapsedMillis.value)
    }

    @Test
    fun `workout time is off by default and then nothing is timed`() = runTest {
        clock.now = 9_000L
        collectAll()

        assertFalse((viewModel.uiState.value as ActiveWorkoutUiState.Content).showWorkoutTime)
        assertEquals(0L, viewModel.elapsedMillis.value)
    }

    @Test
    fun `switching workout time on starts the clock and off stops it`() = runTest {
        clock.now = 9_000L
        collectAll()

        settings.showTime.value = true
        assertTrue((viewModel.uiState.value as ActiveWorkoutUiState.Content).showWorkoutTime)
        assertEquals(5_000L, viewModel.elapsedMillis.value)

        settings.showTime.value = false
        assertFalse((viewModel.uiState.value as ActiveWorkoutUiState.Content).showWorkoutTime)
        assertEquals(0L, viewModel.elapsedMillis.value)
    }

    @Test
    fun `save as routine trims the name, saves this workout and reports it`() = runTest {
        var saved = false

        val accepted = viewModel.onSaveAsRoutine("  Push day  ") { saved = true }

        assertTrue(accepted)
        assertEquals(listOf(WORKOUT_ID to "Push day"), routines.savedFromWorkout)
        assertTrue(saved)
    }

    @Test
    fun `save as routine cuts an over-long name to the limit`() = runTest {
        viewModel.onSaveAsRoutine("x".repeat(RoutineRules.MAX_NAME_LENGTH + 20)) {}

        assertEquals(RoutineRules.MAX_NAME_LENGTH, routines.savedFromWorkout.single().second.length)
    }

    @Test
    fun `save as routine with a blank name saves nothing and says so`() = runTest {
        var saved = false

        val accepted = viewModel.onSaveAsRoutine("   ") { saved = true }

        assertFalse(accepted)
        assertTrue(routines.savedFromWorkout.isEmpty())
        assertFalse(saved)
    }

    @Test
    fun `save as routine does not report success when the workout is gone`() = runTest {
        routines.createFromWorkoutResult = null
        var saved = false

        viewModel.onSaveAsRoutine("Push day") { saved = true }

        assertFalse(saved)
    }
}

