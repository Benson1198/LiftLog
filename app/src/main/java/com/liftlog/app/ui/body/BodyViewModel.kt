package com.liftlog.app.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.calc.BodyWeightTrend
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.BodyWeightEntry
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.BodyWeightRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.ui.components.DatedValue
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BodyViewModel @Inject constructor(
    private val bodyWeight: BodyWeightRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val range = MutableStateFlow(ProgressRange.ALL)

    val uiState: StateFlow<BodyUiState> = combine(
        bodyWeight.observeEntries(),
        settings.weightUnit,
        range,
    ) { entries, unit, range ->
        if (entries.isEmpty()) {
            BodyUiState.Empty
        } else {
            val points = BodyWeightTrend.series(entries, range, clock.today())
            BodyUiState.Content(
                entries = entries
                    .sortedByDescending { it.date }
                    .map { BodyEntryRow(it.id, it.date, UnitConverter.fromKg(it.weightKg, unit)) },
                unit = unit,
                range = range,
                points = points.map { DatedValue(it.date, UnitConverter.fromKg(it.valueKg, unit)) },
                latest = UnitConverter.fromKg(entries.maxBy { it.date }.weightKg, unit),
                change = BodyWeightTrend.change(points)?.let { UnitConverter.fromKg(it, unit) },
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BodyUiState.Loading,
    )

    private val draft = MutableStateFlow<BodyEditorState?>(null)

    /** The open log / edit sheet, or null. [BodyEditorState.replacesExisting] is kept up to date here. */
    val editor: StateFlow<BodyEditorState?> = combine(draft, bodyWeight.observeEntries()) { draft, entries ->
        draft?.copy(replacesExisting = replaces(entries, draft.date, draft.entryId))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
    )

    fun onRangeSelected(newRange: ProgressRange) {
        range.value = newRange
    }

    /** Opens the sheet for a new reading dated today, starting from the latest weight as a convenience. */
    fun onAddClick() {
        viewModelScope.launch {
            val entries = bodyWeight.observeEntries().first()
            val unit = settings.weightUnit.first()
            val latest = entries.maxByOrNull { it.date }
            draft.value = BodyEditorState(
                entryId = null,
                date = clock.today(),
                today = clock.today(),
                unit = unit,
                initialWeightText = latest?.let { weightText(it.weightKg, unit) }.orEmpty(),
            )
        }
    }

    fun onEntryClick(entry: BodyEntryRow) {
        viewModelScope.launch {
            val unit = settings.weightUnit.first()
            draft.value = BodyEditorState(
                entryId = entry.id,
                date = entry.date,
                today = clock.today(),
                unit = unit,
                initialWeightText = NumberText.formatWeight(entry.weight),
            )
        }
    }

    /** Changes the date. Dates after today are ignored: a reading cannot be from the future. */
    fun onDateChange(date: LocalDate) {
        draft.update { current ->
            if (current == null || date.isAfter(current.today)) current else current.copy(date = date)
        }
    }

    /** The user is typing again, so any earlier "enter a valid weight" message no longer applies. */
    fun onWeightEdited() {
        draft.update { current -> current?.takeIf { it.showError }?.copy(showError = false) ?: current }
    }

    fun onDismiss() {
        draft.value = null
    }

    /** Saves the typed [weightText] (in the user's unit). Invalid input keeps the sheet open with an error. */
    fun onSave(weightText: String) {
        val current = draft.value ?: return
        val typed = NumberText.parseWeight(weightText)
        val kg = typed?.let { UnitConverter.toKg(it, current.unit) }
        if (kg == null || kg <= 0.0 || kg > MAX_WEIGHT_KG) {
            draft.value = current.copy(showError = true)
            return
        }
        viewModelScope.launch {
            bodyWeight.saveWeight(current.date, kg, replacingId = current.entryId)
            draft.value = null
        }
    }

    fun onDeleteClick() {
        draft.update { it?.copy(confirmingDelete = true) }
    }

    fun onDeleteDismiss() {
        draft.update { it?.copy(confirmingDelete = false) }
    }

    fun onDeleteConfirm() {
        val id = draft.value?.entryId ?: return
        viewModelScope.launch {
            bodyWeight.deleteEntry(id)
            draft.value = null
        }
    }

    private fun replaces(entries: List<BodyWeightEntry>, date: LocalDate, editingId: Long?): Boolean =
        entries.any { it.date == date && it.id != editingId }

    private fun weightText(kg: Double, unit: WeightUnit): String =
        NumberText.formatWeight(UnitConverter.fromKg(kg, unit))

    companion object {
        /** Upper limit for a reading. A larger number is almost certainly a typing mistake. */
        const val MAX_WEIGHT_KG = 700.0

        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
