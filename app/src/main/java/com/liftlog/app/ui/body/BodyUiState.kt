package com.liftlog.app.ui.body

import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.components.DatedValue
import java.time.LocalDate

/** One reading in the list, with the weight already converted to the user's unit. */
data class BodyEntryRow(
    val id: Long,
    val date: LocalDate,
    val weight: Double,
)

sealed interface BodyUiState {
    data object Loading : BodyUiState

    /** No readings yet. */
    data object Empty : BodyUiState

    data class Content(
        /** Newest first. */
        val entries: List<BodyEntryRow>,
        val unit: WeightUnit,
        val range: ProgressRange,
        /** Readings inside [range], oldest first, in [unit]. Empty if the range holds none. */
        val points: List<DatedValue>,
        /** Most recent reading overall (not limited to the range). */
        val latest: Double,
        /** Last minus first reading inside the range, in [unit]; null with fewer than two readings. */
        val change: Double?,
    ) : BodyUiState
}

/**
 * State of the log / edit sheet. [entryId] is null when adding a new reading.
 * [initialWeightText] only seeds the text field; the field owns the text after that.
 */
data class BodyEditorState(
    val entryId: Long?,
    val date: LocalDate,
    val today: LocalDate,
    val unit: WeightUnit,
    val initialWeightText: String,
    val showError: Boolean = false,
    /** Another reading already exists on [date], so saving replaces it. */
    val replacesExisting: Boolean = false,
    val confirmingDelete: Boolean = false,
) {
    val isEditing: Boolean get() = entryId != null
}
