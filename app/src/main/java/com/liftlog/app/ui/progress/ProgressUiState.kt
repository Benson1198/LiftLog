package com.liftlog.app.ui.progress

import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import java.time.LocalDate

/** A chart point already converted to the user's unit. */
data class ProgressPoint(
    val date: LocalDate,
    val value: Double,
)

sealed interface ProgressUiState {
    data object Loading : ProgressUiState

    /** No exercise has a chartable working set yet. */
    data object Empty : ProgressUiState

    data class Content(
        val exercises: List<Exercise>,
        val selected: Exercise,
        val metric: ProgressMetric,
        val range: ProgressRange,
        val unit: WeightUnit,
        /** Oldest first; empty when the selected range has no sets. */
        val points: List<ProgressPoint>,
    ) : ProgressUiState {
        val best: Double? get() = points.maxOfOrNull { it.value }
        val latest: Double? get() = points.lastOrNull()?.value
    }
}
