package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.Routine
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakeRoutineRepository
import com.liftlog.app.testing.UnsupportedWorkoutRepository
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeStartRepository : UnsupportedWorkoutRepository() {
    var startCalls = 0
    var startedDate: LocalDate? = null

    /** Held closed to simulate a start that is still being written to the database. */
    val gate = CompletableDeferred<Unit>()
    val active = MutableStateFlow<Workout?>(null)

    override fun observeActiveWorkout(): Flow<Workout?> = active

    val summaries = MutableStateFlow<List<WorkoutSummary>>(emptyList())

    override fun observeWorkoutSummaries(): Flow<List<WorkoutSummary>> = summaries

    var repeatedSourceId: Long? = null

    override suspend fun startWorkoutFromPrevious(sourceId: Long, date: LocalDate): Long? {
        repeatedSourceId = sourceId
        startedDate = date
        return 55L
    }

    override suspend fun startWorkout(date: LocalDate, name: String?): Long {
        startCalls++
        startedDate = date
        gate.await()
        return 42L
    }

    var routineStartCalls = 0
    var startedRoutineId: Long? = null

    override suspend fun startWorkoutFromRoutine(routineId: Long, date: LocalDate): Long {
        routineStartCalls++
        startedRoutineId = routineId
        startedDate = date
        gate.await()
        return 77L
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutsViewModelTest {

    private val today = LocalDate.of(2026, 12, 28)
    private lateinit var repository: FakeStartRepository
    private lateinit var routines: FakeRoutineRepository
    private lateinit var viewModel: WorkoutsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeStartRepository()
        routines = FakeRoutineRepository()
        viewModel = WorkoutsViewModel(repository, routines, FakeClock(todayDate = today))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `starting a workout uses today's date and reports the new id`() = runTest {
        repository.gate.complete(Unit)
        val ids = mutableListOf<Long>()

        viewModel.onStartWorkout { ids += it }

        assertEquals(listOf(42L), ids)
        assertEquals(today, repository.startedDate)
    }

    @Test
    fun `taps while a start is still under way are ignored`() = runTest {
        val ids = mutableListOf<Long>()

        viewModel.onStartWorkout { ids += it }
        viewModel.onStartWorkout { ids += it }
        viewModel.onStartWorkout { ids += it }
        assertEquals(1, repository.startCalls)

        repository.gate.complete(Unit)

        assertEquals(listOf(42L), ids)
    }

    @Test
    fun `a later tap after the first start finished works again`() = runTest {
        repository.gate.complete(Unit)
        val ids = mutableListOf<Long>()

        viewModel.onStartWorkout { ids += it }
        viewModel.onStartWorkout { ids += it }

        assertEquals(2, repository.startCalls)
        assertEquals(listOf(42L, 42L), ids)
    }

    @Test
    fun `starting a routine uses today's date and reports the new id`() = runTest {
        repository.gate.complete(Unit)
        val ids = mutableListOf<Long>()

        viewModel.onStartRoutine(5L) { ids += it }

        assertEquals(listOf(77L), ids)
        assertEquals(5L, repository.startedRoutineId)
        assertEquals(today, repository.startedDate)
    }

    @Test
    fun `repeat last starts from the newest finished workout`() = runTest {
        repository.summaries.value = listOf(
            WorkoutSummary(9L, today.minusDays(1), "Push", 1_000L, 5_000L, 3, 9, 4_000.0),
            WorkoutSummary(4L, today.minusDays(5), "Pull", 1_000L, 5_000L, 3, 9, 4_000.0),
        )
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.homeStats.collect() }
        val ids = mutableListOf<Long>()

        viewModel.onRepeatLast { ids += it }

        assertEquals(listOf(55L), ids)
        assertEquals(9L, repository.repeatedSourceId)
        assertEquals(today, repository.startedDate)
        collector.cancel()
    }

    @Test
    fun `repeat last does nothing when there is no finished workout`() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.homeStats.collect() }
        val ids = mutableListOf<Long>()

        viewModel.onRepeatLast { ids += it }

        assertEquals(emptyList<Long>(), ids)
        collector.cancel()
    }

    @Test
    fun `taps on routines and on the start button share one in-flight guard`() = runTest {
        val ids = mutableListOf<Long>()

        viewModel.onStartRoutine(5L) { ids += it }
        viewModel.onStartRoutine(6L) { ids += it }
        viewModel.onStartWorkout { ids += it }
        assertEquals(1, repository.routineStartCalls)
        assertEquals(0, repository.startCalls)

        repository.gate.complete(Unit)

        assertEquals(listOf(77L), ids)
    }

    @Test
    fun `routines are listed once loaded`() = runTest {
        val routine = Routine(id = 1, name = "Push day", exercises = emptyList())
        routines.routines.value = listOf(routine)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.routinesState.collect() }

        assertEquals(RoutinesUiState.Content(listOf(routine)), viewModel.routinesState.value)
    }

    @Test
    fun `the active card counts ticked working sets with reps like History does`() {
        val exercise = Exercise(1, "Bench", MuscleGroup.CHEST, Equipment.BARBELL)
        val workout = Workout(
            id = 1,
            date = today,
            name = null,
            startedAt = 0,
            endedAt = null,
            note = null,
            routineId = null,
            exercises = listOf(
                WorkoutExercise(
                    id = 1,
                    exercise = exercise,
                    position = 0,
                    sets = listOf(
                        WorkoutSet(1, 0, 40.0, 10, isWarmup = true, completedAt = 1L), // warm-up, not counted
                        WorkoutSet(2, 1, 80.0, 8, completedAt = 1L),
                        WorkoutSet(3, 2, 80.0, 0, completedAt = 1L), // empty, not counted
                        WorkoutSet(4, 3, 82.5, 6, completedAt = 1L),
                        WorkoutSet(5, 4, 82.5, 6), // typed but never ticked, not counted
                    ),
                ),
                WorkoutExercise(id = 2, exercise = exercise, position = 1, sets = emptyList()),
            ),
        )

        val state = WorkoutsUiState.Active(workout)

        assertEquals(2, state.exerciseCount)
        assertEquals(2, state.setCount)
    }
}
