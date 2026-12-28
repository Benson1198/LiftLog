package com.liftlog.app.ui.routines

import com.liftlog.app.domain.model.Exercise

/** One exercise in the routine being edited. [key] is stable while editing, even for repeated exercises. */
data class DraftExercise(
    val key: Long,
    val exercise: Exercise,
    val targetSets: Int,
)

sealed interface RoutineEditorUiState {
    data object Loading : RoutineEditorUiState

    /** The routine was deleted (or the id is wrong). */
    data object NotFound : RoutineEditorUiState

    data class Content(
        val isNew: Boolean,
        /** The name when the screen opened; the name field starts from it and then owns the text. */
        val initialName: String,
        val exercises: List<DraftExercise>,
        val showNameError: Boolean = false,
        val showExercisesError: Boolean = false,
        val confirmingDiscard: Boolean = false,
        val confirmingDelete: Boolean = false,
    ) : RoutineEditorUiState
}
