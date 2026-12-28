package com.liftlog.app.ui.body

import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.BodyWeightEntry
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.BodyWeightRepository
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakeSettingsRepository
import java.time.LocalDate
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

/** In-memory readings with the same rules as the database: one reading per date. */
private class FakeBodyWeightRepository(initial: List<BodyWeightEntry>) : BodyWeightRepository {
    val entries = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeEntries(): Flow<List<BodyWeightEntry>> = entries

    override suspend fun saveWeight(date: LocalDate, weightKg: Double, replacingId: Long?) {
        var list = entries.value
        val old = replacingId?.let { id -> list.firstOrNull { it.id == id } }
        if (old != null && old.date == date) {
            entries.value = list.map { if (it.id == old.id) it.copy(weightKg = weightKg) else it }
            return
        }
        if (old != null) list = list.filterNot { it.id == old.id }
        list = list.filterNot { it.date == date }
        entries.value = list + BodyWeightEntry(nextId++, date, weightKg)
    }

    override suspend fun deleteEntry(id: Long) {
        entries.value = entries.value.filterNot { it.id == id }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BodyViewModelTest {

    private val today = LocalDate.of(2026, 12, 28)

    private fun entry(id: Long, daysAgo: Long, kg: Double) = BodyWeightEntry(id, today.minusDays(daysAgo), kg)

    private lateinit var repository: FakeBodyWeightRepository
    private lateinit var settings: FakeSettingsRepository
    private lateinit var viewModel: BodyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeBodyWeightRepository(listOf(entry(1, 60, 84.0), entry(2, 20, 82.0), entry(3, 2, 81.5)))
        settings = FakeSettingsRepository()
        viewModel = BodyViewModel(repository, settings, FakeClock(todayDate = today))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectAll() {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(dispatcher) { viewModel.uiState.collect() }
        backgroundScope.launch(dispatcher) { viewModel.editor.collect() }
    }

    private fun content() = viewModel.uiState.value as BodyUiState.Content

    private fun editor() = viewModel.editor.value!!

    @Test
    fun `no readings shows the empty state`() = runTest {
        repository.entries.value = emptyList()
        collectAll()

        assertEquals(BodyUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `readings are listed newest first and charted oldest first`() = runTest {
        collectAll()

        val state = content()
        assertEquals(listOf(3L, 2L, 1L), state.entries.map { it.id })
        assertEquals(listOf(84.0, 82.0, 81.5), state.points.map { it.value })
        assertEquals(81.5, state.latest, 0.0)
        assertEquals(-2.5, state.change!!, 1e-9)
    }

    @Test
    fun `the range limits the chart but latest stays the newest reading overall`() = runTest {
        collectAll()

        viewModel.onRangeSelected(ProgressRange.ONE_MONTH)

        assertEquals(listOf(82.0, 81.5), content().points.map { it.value })
        assertEquals(-0.5, content().change!!, 1e-9)
        assertEquals(3, content().entries.size) // the list is never filtered
    }

    @Test
    fun `a range with no readings has no points and no change but still shows latest`() = runTest {
        repository.entries.value = listOf(entry(1, 400, 90.0))
        collectAll()

        viewModel.onRangeSelected(ProgressRange.ONE_MONTH)

        assertTrue(content().points.isEmpty())
        assertNull(content().change)
        assertEquals(90.0, content().latest, 0.0)
    }

    @Test
    fun `values are converted to pounds`() = runTest {
        collectAll()

        settings.unit.value = WeightUnit.LB

        assertEquals(UnitConverter.kgToLb(81.5), content().latest, 1e-9)
        assertEquals(UnitConverter.kgToLb(-2.5), content().change!!, 1e-9)
        assertEquals(UnitConverter.kgToLb(82.0), content().entries[1].weight, 1e-9)
    }

    @Test
    fun `logging starts today with the latest weight filled in`() = runTest {
        collectAll()

        viewModel.onAddClick()

        val state = editor()
        assertFalse(state.isEditing)
        assertEquals(today, state.date)
        assertEquals("81.5", state.initialWeightText)
    }

    @Test
    fun `logging the first ever reading starts with an empty field`() = runTest {
        repository.entries.value = emptyList()
        collectAll()

        viewModel.onAddClick()

        assertEquals("", editor().initialWeightText)
    }

    @Test
    fun `saving stores the typed weight for the chosen date`() = runTest {
        collectAll()
        viewModel.onAddClick()
        viewModel.onDateChange(today.minusDays(1))

        viewModel.onSave("80,5")

        assertNull(viewModel.editor.value)
        val saved = repository.entries.value.single { it.date == today.minusDays(1) }
        assertEquals(80.5, saved.weightKg, 1e-9)
    }

    @Test
    fun `typed pounds are stored as kilograms`() = runTest {
        settings.unit.value = WeightUnit.LB
        collectAll()
        viewModel.onAddClick()

        viewModel.onSave("180")

        assertEquals(UnitConverter.lbToKg(180.0), repository.entries.value.single { it.date == today }.weightKg, 1e-9)
    }

    @Test
    fun `an invalid weight keeps the sheet open with an error, and typing clears it`() = runTest {
        collectAll()
        viewModel.onAddClick()

        listOf("", "   ", "abc", "0", "-5", "701").forEach { bad ->
            viewModel.onSave(bad)
            assertTrue("'$bad' should be rejected", editor().showError)
        }
        assertEquals(3, repository.entries.value.size)

        viewModel.onWeightEdited()
        assertFalse(editor().showError)
    }

    @Test
    fun `the largest accepted weight is 700 kg`() = runTest {
        collectAll()
        viewModel.onAddClick()

        viewModel.onSave("700")

        assertEquals(700.0, repository.entries.value.single { it.date == today }.weightKg, 0.0)
    }

    @Test
    fun `dates after today cannot be chosen`() = runTest {
        collectAll()
        viewModel.onAddClick()

        viewModel.onDateChange(today.plusDays(1))

        assertEquals(today, editor().date)
    }

    @Test
    fun `saving on a day that already has a reading replaces it`() = runTest {
        collectAll()
        viewModel.onAddClick()
        viewModel.onDateChange(today.minusDays(2))
        assertTrue(editor().replacesExisting)

        viewModel.onSave("79")

        val onThatDay = repository.entries.value.filter { it.date == today.minusDays(2) }
        assertEquals(1, onThatDay.size)
        assertEquals(79.0, onThatDay.single().weightKg, 0.0)
    }

    @Test
    fun `the replace notice follows the chosen date and ignores the reading being edited`() = runTest {
        collectAll()
        viewModel.onAddClick()
        assertFalse(editor().replacesExisting) // nothing logged today

        viewModel.onDateChange(today.minusDays(20))
        assertTrue(editor().replacesExisting)

        viewModel.onEntryClick(content().entries.first { it.id == 2L })
        assertFalse("editing a reading does not 'replace' itself", editor().replacesExisting)
    }

    @Test
    fun `editing opens the reading with its weight and date`() = runTest {
        collectAll()

        viewModel.onEntryClick(content().entries.first { it.id == 2L })

        val state = editor()
        assertTrue(state.isEditing)
        assertEquals(2L, state.entryId)
        assertEquals(today.minusDays(20), state.date)
        assertEquals("82", state.initialWeightText)
    }

    @Test
    fun `editing the weight changes it in place`() = runTest {
        collectAll()
        viewModel.onEntryClick(content().entries.first { it.id == 2L })

        viewModel.onSave("82.4")

        assertEquals(3, repository.entries.value.size)
        assertEquals(82.4, repository.entries.value.single { it.id == 2L }.weightKg, 1e-9)
    }

    @Test
    fun `moving a reading to a free date leaves nothing behind on the old date`() = runTest {
        collectAll()
        viewModel.onEntryClick(content().entries.first { it.id == 2L })
        viewModel.onDateChange(today.minusDays(10))

        viewModel.onSave("82")

        val dates = repository.entries.value.map { it.date }
        assertEquals(3, dates.size)
        assertFalse(today.minusDays(20) in dates)
        assertTrue(today.minusDays(10) in dates)
    }

    @Test
    fun `moving a reading onto a taken date replaces that reading and removes the old one`() = runTest {
        collectAll()
        viewModel.onEntryClick(content().entries.first { it.id == 2L })
        viewModel.onDateChange(today.minusDays(2)) // reading 3 lives here

        viewModel.onSave("80")

        val remaining = repository.entries.value
        assertEquals(2, remaining.size)
        assertEquals(listOf(today.minusDays(60), today.minusDays(2)), remaining.map { it.date }.sorted())
        assertEquals(80.0, remaining.single { it.date == today.minusDays(2) }.weightKg, 0.0)
    }

    @Test
    fun `delete asks first, cancel keeps the reading, confirm removes it`() = runTest {
        collectAll()
        viewModel.onEntryClick(content().entries.first { it.id == 3L })

        viewModel.onDeleteClick()
        assertTrue(editor().confirmingDelete)
        viewModel.onDeleteDismiss()
        assertFalse(editor().confirmingDelete)
        assertEquals(3, repository.entries.value.size)

        viewModel.onDeleteClick()
        viewModel.onDeleteConfirm()

        assertNull(viewModel.editor.value)
        assertEquals(listOf(1L, 2L), repository.entries.value.map { it.id }.sorted())
    }

    @Test
    fun `dismissing discards the draft`() = runTest {
        collectAll()
        viewModel.onAddClick()

        viewModel.onDismiss()

        assertNull(viewModel.editor.value)
        assertEquals(3, repository.entries.value.size)
    }
}
