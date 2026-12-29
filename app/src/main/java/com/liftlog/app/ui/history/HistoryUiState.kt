package com.liftlog.app.ui.history

import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSummary
import java.time.LocalDate
import java.time.YearMonth

enum class HistoryMode { CALENDAR, LIST }

/** One-off result of a menu action, shown once as a snackbar. */
sealed interface HistoryMessage {
    /** A workout was copied to [date]. */
    data class Copied(val date: LocalDate) : HistoryMessage

    data object SavedAsRoutine : HistoryMessage
}

/** Workouts of one calendar month, for the list view's section headers. */
data class HistoryMonthSection(
    val month: YearMonth,
    val workouts: List<WorkoutSummary>,
)

sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    /**
     * [workouts] is every finished workout, newest first. [month] is the month shown in the
     * calendar and [selectedDate] the day whose workouts are listed under it (null for none).
     */
    data class Content(
        val mode: HistoryMode,
        val unit: WeightUnit,
        val workouts: List<WorkoutSummary>,
        val month: YearMonth,
        val selectedDate: LocalDate?,
        val today: LocalDate,
        /** The "Workout time" setting: whether cards show how long a workout took. */
        val showDuration: Boolean = false,
    ) : HistoryUiState {
        val isEmpty: Boolean get() = workouts.isEmpty()

        /** Days that have at least one finished workout, for the dots on the calendar. */
        val datesWithWorkouts: Set<LocalDate> = workouts.mapTo(HashSet()) { it.date }

        val selectedWorkouts: List<WorkoutSummary> =
            if (selectedDate == null) emptyList() else workouts.filter { it.date == selectedDate }

        /** Workouts grouped by month, newest month first, for the list view. */
        val sections: List<HistoryMonthSection> = workouts
            .groupBy { YearMonth.from(it.date) }
            .map { (month, items) -> HistoryMonthSection(month, items) }
            .sortedByDescending { it.month }
    }
}
