package com.liftlog.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.domain.repository.RoutineRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val workouts: WorkoutRepository,
    private val routines: RoutineRepository,
    settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val mode = MutableStateFlow(HistoryMode.CALENDAR)
    private val month = MutableStateFlow(YearMonth.from(clock.today()))
    private val selectedDate = MutableStateFlow<LocalDate?>(clock.today())

    private val display = combine(settings.weightUnit, settings.showWorkoutTime) { unit, showTime -> unit to showTime }

    val uiState: StateFlow<HistoryUiState> = combine(
        workouts.observeWorkoutSummaries(),
        display,
        mode,
        month,
        selectedDate,
    ) { summaries, (unit, showTime), mode, month, selected ->
        HistoryUiState.Content(
            mode = mode,
            unit = unit,
            workouts = summaries,
            month = month,
            selectedDate = selected,
            today = clock.today(),
            showDuration = showTime,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HistoryUiState.Loading,
    )

    private val _pendingDelete = MutableStateFlow<WorkoutSummary?>(null)

    /** The workout the user asked to delete and has not confirmed yet. */
    val pendingDelete: StateFlow<WorkoutSummary?> = _pendingDelete.asStateFlow()

    private val _pendingCopy = MutableStateFlow<WorkoutSummary?>(null)

    /** The workout whose "copy to a date" picker is open. */
    val pendingCopy: StateFlow<WorkoutSummary?> = _pendingCopy.asStateFlow()

    private val _pendingRoutine = MutableStateFlow<WorkoutSummary?>(null)

    /** The workout whose "save as routine" name dialog is open. */
    val pendingRoutine: StateFlow<WorkoutSummary?> = _pendingRoutine.asStateFlow()

    private val _message = MutableStateFlow<HistoryMessage?>(null)

    /** Result of the last copy / save-as-routine, until [onMessageShown]. */
    val message: StateFlow<HistoryMessage?> = _message.asStateFlow()

    fun onModeSelected(newMode: HistoryMode) {
        mode.value = newMode
    }

    fun onPreviousMonth() = showMonth(month.value.minusMonths(1))

    fun onNextMonth() = showMonth(month.value.plusMonths(1))

    /** Jumps back to the current month with today selected. */
    fun onGoToToday() {
        val today = clock.today()
        month.value = YearMonth.from(today)
        selectedDate.value = today
    }

    fun onDateSelected(date: LocalDate) {
        selectedDate.value = date
    }

    fun onDeleteRequested(workout: WorkoutSummary) {
        _pendingDelete.value = workout
    }

    fun onDeleteDismissed() {
        _pendingDelete.value = null
    }

    fun onDeleteConfirmed() {
        val target = _pendingDelete.value ?: return
        _pendingDelete.value = null
        viewModelScope.launch { workouts.deleteWorkout(target.id) }
    }

    // --- Copy to another date -----------------------------------------------------------------

    fun onCopyRequested(workout: WorkoutSummary) {
        _pendingCopy.value = workout
    }

    fun onCopyDismissed() {
        _pendingCopy.value = null
    }

    /**
     * Copies the workout whose picker is open to [date] and closes the picker. The calendar then
     * jumps to that day so the copy is right there. Only the first call after the picker opened counts.
     */
    fun onCopyToDate(date: LocalDate) {
        val source = _pendingCopy.value ?: return
        _pendingCopy.value = null
        viewModelScope.launch {
            if (workouts.copyWorkout(source.id, date) != null) {
                month.value = YearMonth.from(date)
                selectedDate.value = date
                _message.value = HistoryMessage.Copied(date)
            }
        }
    }

    // --- Save as routine ----------------------------------------------------------------------

    fun onSaveAsRoutineRequested(workout: WorkoutSummary) {
        _pendingRoutine.value = workout
    }

    fun onSaveAsRoutineDismissed() {
        _pendingRoutine.value = null
    }

    /**
     * Saves the exercises of the workout whose dialog is open (working-set counts become target
     * sets) as a routine called [name]. A blank name saves nothing, keeps the dialog open and returns false.
     */
    fun onSaveAsRoutineConfirmed(name: String): Boolean {
        val source = _pendingRoutine.value ?: return true
        val trimmed = name.trim().take(RoutineRules.MAX_NAME_LENGTH)
        if (trimmed.isEmpty()) return false
        _pendingRoutine.value = null
        viewModelScope.launch {
            if (routines.createRoutineFromWorkout(source.id, trimmed) != null) {
                _message.value = HistoryMessage.SavedAsRoutine
            }
        }
        return true
    }

    fun onMessageShown() {
        _message.value = null
    }

    /** Moves the calendar; the day selection is cleared unless the new month is the current one. */
    private fun showMonth(newMonth: YearMonth) {
        month.value = newMonth
        val today = clock.today()
        selectedDate.update { if (newMonth == YearMonth.from(today)) today else null }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
