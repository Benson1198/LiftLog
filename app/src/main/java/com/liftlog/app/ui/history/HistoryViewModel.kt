package com.liftlog.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.model.WorkoutSummary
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
    settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val mode = MutableStateFlow(HistoryMode.CALENDAR)
    private val month = MutableStateFlow(YearMonth.from(clock.today()))
    private val selectedDate = MutableStateFlow<LocalDate?>(clock.today())

    val uiState: StateFlow<HistoryUiState> = combine(
        workouts.observeWorkoutSummaries(),
        settings.weightUnit,
        mode,
        month,
        selectedDate,
    ) { summaries, unit, mode, month, selected ->
        HistoryUiState.Content(
            mode = mode,
            unit = unit,
            workouts = summaries,
            month = month,
            selectedDate = selected,
            today = clock.today(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HistoryUiState.Loading,
    )

    private val _pendingDelete = MutableStateFlow<WorkoutSummary?>(null)

    /** The workout the user asked to delete and has not confirmed yet. */
    val pendingDelete: StateFlow<WorkoutSummary?> = _pendingDelete.asStateFlow()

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
