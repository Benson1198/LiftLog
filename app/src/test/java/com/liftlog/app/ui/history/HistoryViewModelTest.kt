package com.liftlog.app.ui.history

import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakeRoutineRepository
import com.liftlog.app.testing.FakeSettingsRepository
import com.liftlog.app.testing.UnsupportedWorkoutRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeHistoryRepository(initial: List<WorkoutSummary>) : UnsupportedWorkoutRepository() {
    val summaries = MutableStateFlow(initial)
    val deletedIds = mutableListOf<Long>()

    override fun observeWorkoutSummaries(): Flow<List<WorkoutSummary>> = summaries

    override suspend fun deleteWorkout(id: Long) {
        deletedIds += id
        summaries.value = summaries.value.filterNot { it.id == id }
    }

    val copies = mutableListOf<Pair<Long, LocalDate>>()
    var copyResult: Long? = 500L

    override suspend fun copyWorkout(sourceId: Long, date: LocalDate): Long? {
        copies += sourceId to date
        return copyResult
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val today = LocalDate.of(2026, 12, 28)

    private fun summary(id: Long, date: LocalDate, volumeKg: Double = 1_000.0) = WorkoutSummary(
        id = id,
        date = date,
        name = "Workout $id",
        startedAt = 1_000L,
        endedAt = 3_601_000L,
        exerciseCount = 3,
        setCount = 9,
        volumeKg = volumeKg,
    )

    // Newest first, as the repository returns them.
    private val dec28 = summary(4, LocalDate.of(2026, 12, 28))
    private val dec20a = summary(3, LocalDate.of(2026, 12, 20))
    private val dec20b = summary(2, LocalDate.of(2026, 12, 20))
    private val nov30 = summary(1, LocalDate.of(2026, 11, 30))

    private lateinit var repository: FakeHistoryRepository
    private lateinit var routines: FakeRoutineRepository
    private lateinit var settings: FakeSettingsRepository
    private lateinit var clock: FakeClock
    private lateinit var viewModel: HistoryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeHistoryRepository(listOf(dec28, dec20a, dec20b, nov30))
        settings = FakeSettingsRepository()
        clock = FakeClock(todayDate = today)
        routines = FakeRoutineRepository()
        viewModel = HistoryViewModel(repository, routines, settings, clock)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    private fun content() = viewModel.uiState.value as HistoryUiState.Content

    @Test
    fun `starts on the calendar at the current month with today selected`() = runTest {
        collectState()

        val state = content()
        assertEquals(HistoryMode.CALENDAR, state.mode)
        assertEquals(YearMonth.of(2026, 12), state.month)
        assertEquals(today, state.selectedDate)
        assertEquals(WeightUnit.KG, state.unit)
        assertEquals(today, state.today)
    }

    @Test
    fun `dates with workouts are collected for the calendar dots`() = runTest {
        collectState()

        assertEquals(
            setOf(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 20), LocalDate.of(2026, 11, 30)),
            content().datesWithWorkouts,
        )
    }

    @Test
    fun `selecting a day lists that day's workouts, several if there are several`() = runTest {
        collectState()

        viewModel.onDateSelected(LocalDate.of(2026, 12, 20))
        assertEquals(listOf(3L, 2L), content().selectedWorkouts.map { it.id })

        viewModel.onDateSelected(LocalDate.of(2026, 12, 21))
        assertTrue(content().selectedWorkouts.isEmpty())
    }

    @Test
    fun `changing month clears the selection unless it is the current month`() = runTest {
        collectState()

        viewModel.onPreviousMonth()
        assertEquals(YearMonth.of(2026, 11), content().month)
        assertNull(content().selectedDate)

        viewModel.onNextMonth()
        assertEquals(YearMonth.of(2026, 12), content().month)
        assertEquals(today, content().selectedDate)

        viewModel.onNextMonth()
        assertEquals(YearMonth.of(2027, 1), content().month)
        assertNull(content().selectedDate)
    }

    @Test
    fun `go to today returns to the current month with today selected`() = runTest {
        collectState()
        viewModel.onPreviousMonth()
        viewModel.onPreviousMonth()

        viewModel.onGoToToday()

        assertEquals(YearMonth.of(2026, 12), content().month)
        assertEquals(today, content().selectedDate)
    }

    @Test
    fun `list view groups workouts by month, newest month first`() = runTest {
        collectState()
        viewModel.onModeSelected(HistoryMode.LIST)

        val sections = content().sections
        assertEquals(HistoryMode.LIST, content().mode)
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)), sections.map { it.month })
        assertEquals(listOf(4L, 3L, 2L), sections[0].workouts.map { it.id })
        assertEquals(listOf(1L), sections[1].workouts.map { it.id })
    }

    @Test
    fun `an empty history is reported as empty`() = runTest {
        repository.summaries.value = emptyList()
        collectState()

        assertTrue(content().isEmpty)
        assertTrue(content().sections.isEmpty())
    }

    @Test
    fun `the weight unit follows the setting`() = runTest {
        collectState()

        settings.unit.value = WeightUnit.LB

        assertEquals(WeightUnit.LB, content().unit)
    }

    @Test
    fun `delete asks for confirmation and nothing is deleted until confirmed`() = runTest {
        collectState()

        viewModel.onDeleteRequested(dec28)
        assertEquals(dec28, viewModel.pendingDelete.value)
        assertTrue(repository.deletedIds.isEmpty())

        viewModel.onDeleteDismissed()
        assertNull(viewModel.pendingDelete.value)
        assertTrue(repository.deletedIds.isEmpty())
    }

    @Test
    fun `confirming a delete removes the workout and clears the request`() = runTest {
        collectState()
        viewModel.onDateSelected(LocalDate.of(2026, 12, 28))

        viewModel.onDeleteRequested(dec28)
        viewModel.onDeleteConfirmed()

        assertEquals(listOf(4L), repository.deletedIds)
        assertNull(viewModel.pendingDelete.value)
        assertTrue(content().selectedWorkouts.isEmpty())
        assertFalse(content().datesWithWorkouts.contains(LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun `confirming with nothing requested does nothing`() = runTest {
        collectState()

        viewModel.onDeleteConfirmed()

        assertTrue(repository.deletedIds.isEmpty())
    }

    @Test
    fun `picking a date copies the workout there, jumps the calendar to it and reports it`() = runTest {
        collectState()
        val target = LocalDate.of(2027, 1, 5)

        viewModel.onCopyRequested(dec28)
        assertEquals(dec28, viewModel.pendingCopy.value)
        viewModel.onCopyToDate(target)

        assertEquals(listOf(4L to target), repository.copies)
        assertNull(viewModel.pendingCopy.value)
        assertEquals(YearMonth.of(2027, 1), content().month)
        assertEquals(target, content().selectedDate)
        assertEquals(HistoryMessage.Copied(target), viewModel.message.value)

        viewModel.onMessageShown()
        assertNull(viewModel.message.value)
    }

    @Test
    fun `cancelling the copy picker copies nothing`() = runTest {
        collectState()

        viewModel.onCopyRequested(dec28)
        viewModel.onCopyDismissed()
        viewModel.onCopyToDate(LocalDate.of(2027, 1, 5))

        assertTrue(repository.copies.isEmpty())
        assertNull(viewModel.message.value)
    }

    @Test
    fun `a second date tap after the copy started does not copy twice`() = runTest {
        collectState()

        viewModel.onCopyRequested(dec28)
        viewModel.onCopyToDate(LocalDate.of(2027, 1, 5))
        viewModel.onCopyToDate(LocalDate.of(2027, 1, 6))

        assertEquals(1, repository.copies.size)
    }

    @Test
    fun `a copy of a workout that is gone changes nothing and says nothing`() = runTest {
        collectState()
        repository.copyResult = null

        viewModel.onCopyRequested(dec28)
        viewModel.onCopyToDate(LocalDate.of(2027, 1, 5))

        assertEquals(YearMonth.of(2026, 12), content().month)
        assertNull(viewModel.message.value)
    }

    @Test
    fun `save as routine uses the typed name trimmed and reports success`() = runTest {
        collectState()

        viewModel.onSaveAsRoutineRequested(dec28)
        assertEquals(dec28, viewModel.pendingRoutine.value)
        val accepted = viewModel.onSaveAsRoutineConfirmed("  Push day  ")

        assertTrue(accepted)
        assertEquals(listOf(4L to "Push day"), routines.savedFromWorkout)
        assertNull(viewModel.pendingRoutine.value)
        assertEquals(HistoryMessage.SavedAsRoutine, viewModel.message.value)
    }

    @Test
    fun `save as routine with a blank name saves nothing and keeps the dialog open`() = runTest {
        collectState()

        viewModel.onSaveAsRoutineRequested(dec28)
        val accepted = viewModel.onSaveAsRoutineConfirmed("   ")

        assertFalse(accepted)
        assertTrue(routines.savedFromWorkout.isEmpty())
        assertEquals(dec28, viewModel.pendingRoutine.value)
    }

    @Test
    fun `the workout time setting drives whether history shows durations`() = runTest {
        collectState()
        assertFalse(content().showDuration)

        settings.showTime.value = true

        assertTrue(content().showDuration)
    }
}
