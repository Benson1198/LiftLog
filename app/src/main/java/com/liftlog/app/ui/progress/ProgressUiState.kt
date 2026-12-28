package com.liftlog.app.ui.progress

import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.components.DatedValue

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
        val points: List<DatedValue>,
    ) : ProgressUiState {
        val best: Double? get() = points.maxOfOrNull { it.value }
        val latest: Double? get() = points.lastOrNull()?.value
    }
}
