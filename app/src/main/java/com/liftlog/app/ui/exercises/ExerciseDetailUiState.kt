package com.liftlog.app.ui.exercises

import com.liftlog.app.domain.calc.ExerciseChartKind
import com.liftlog.app.domain.calc.ExerciseStats
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.components.DatedValue
import java.time.LocalDate

sealed interface ExerciseDetailUiState {
    data object Loading : ExerciseDetailUiState

    /** The exercise no longer exists (for example it was deleted). */
    data object NotFound : ExerciseDetailUiState

    data class Content(
        val exercise: Exercise,
        val unit: WeightUnit,
        val today: LocalDate,
        val stats: ExerciseStats,
        val chartKind: ExerciseChartKind,
        /** Oldest first, in the unit shown to the user (kg/lb, km/mi, minutes or skips). */
        val chartPoints: List<DatedValue>,
        /** Newest first. */
        val sessions: List<ExerciseSession>,
    ) : ExerciseDetailUiState {
        val hasHistory: Boolean get() = sessions.isNotEmpty()
    }
}
