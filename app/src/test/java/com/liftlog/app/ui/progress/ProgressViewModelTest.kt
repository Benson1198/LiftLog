package com.liftlog.app.ui.progress

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.SetPoint
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.repository.ProgressRepository
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakeSettingsRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeProgressRepository(
    exercises: List<Exercise>,
    sets: Map<Long, List<SetPoint>>,
) : ProgressRepository {
    val exercises = MutableStateFlow(exercises)
    val sets = MutableStateFlow(sets)

    override fun observeExercisesWithHistory(): Flow<List<Exercise>> = exercises

    override fun observeSetPoints(exerciseId: Long): Flow<List<SetPoint>> =
        sets.map { it[exerciseId].orEmpty() }

    override fun observeExerciseHistory(exerciseId: Long): Flow<List<ExerciseSession>> =
        sets.map { emptyList() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val today = LocalDate.of(2026, 12, 28)
    private val bench = Exercise(1, "Bench Press", MuscleGroup.CHEST, Equipment.BARBELL)
    private val squat = Exercise(2, "Squat", MuscleGroup.QUADS, Equipment.BARBELL)

    private fun set(daysAgo: Long, weight: Double, reps: Int) = SetPoint(today.minusDays(daysAgo), weight, reps)

    private lateinit var repository: FakeProgressRepository
    private lateinit var settings: FakeSettingsRepository
    private lateinit var viewModel: ProgressViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeProgressRepository(
            exercises = listOf(bench, squat),
            sets = mapOf(
                1L to listOf(set(40, 80.0, 5), set(10, 90.0, 5), set(0, 100.0, 3)),
                2L to listOf(set(5, 120.0, 5)),
            ),
        )
        settings = FakeSettingsRepository()
        viewModel = ProgressViewModel(repository, settings, FakeClock(todayDate = today))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    private fun content() = viewModel.uiState.value as ProgressUiState.Content

    @Test
    fun `starts on the first exercise with max weight over three months`() = runTest {
        collectState()

        val state = content()
        assertEquals(bench, state.selected)
        assertEquals(ProgressMetric.MAX_WEIGHT, state.metric)
        assertEquals(ProgressRange.THREE_MONTHS, state.range)
        assertEquals(listOf(bench, squat), state.exercises)
        assertEquals(listOf(80.0, 90.0, 100.0), state.points.map { it.value })
    }

    @Test
    fun `best and latest come from the plotted points`() = runTest {
        collectState()

        assertEquals(100.0, content().best!!, 0.0)
        assertEquals(100.0, content().latest!!, 0.0)

        viewModel.onRangeSelected(ProgressRange.ONE_MONTH)
        assertEquals(listOf(90.0, 100.0), content().points.map { it.value })
    }

    @Test
    fun `choosing another exercise shows its sets`() = runTest {
        collectState()

        viewModel.onExerciseSelected(squat)

        assertEquals(squat, content().selected)
        assertEquals(listOf(120.0), content().points.map { it.value })
    }

    @Test
    fun `switching metric recalculates the points`() = runTest {
        collectState()

        viewModel.onMetricSelected(ProgressMetric.VOLUME)
        assertEquals(listOf(400.0, 450.0, 300.0), content().points.map { it.value })

        viewModel.onMetricSelected(ProgressMetric.ESTIMATED_ONE_REP_MAX)
        // 80x5 = 93.33, 90x5 = 105, 100x3 = 110
        assertEquals(93.3333, content().points[0].value, 1e-3)
        assertEquals(105.0, content().points[1].value, 1e-9)
        assertEquals(110.0, content().points[2].value, 1e-9)
    }

    @Test
    fun `values are shown in pounds when that is the unit`() = runTest {
        collectState()

        settings.unit.value = WeightUnit.LB

        assertEquals(WeightUnit.LB, content().unit)
        assertEquals(UnitConverter.kgToLb(100.0), content().best!!, 1e-9)
    }

    @Test
    fun `a range without data gives no points and no stats`() = runTest {
        repository.sets.value = mapOf(1L to listOf(set(200, 80.0, 5)))
        collectState()

        assertTrue(content().points.isEmpty())
        assertNull(content().best)
        assertNull(content().latest)

        viewModel.onRangeSelected(ProgressRange.ALL)
        assertEquals(1, content().points.size)
    }

    @Test
    fun `no exercise history shows the empty state`() = runTest {
        repository.exercises.value = emptyList()
        collectState()

        assertEquals(ProgressUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `a selected exercise that disappears falls back to the first one`() = runTest {
        collectState()
        viewModel.onExerciseSelected(squat)

        repository.exercises.value = listOf(bench)

        assertEquals(bench, content().selected)
    }
}
