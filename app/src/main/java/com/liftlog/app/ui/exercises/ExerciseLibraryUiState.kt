package com.liftlog.app.ui.exercises

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup

/** Exercises of one muscle group, in display order. */
data class ExerciseSection(
    val muscleGroup: MuscleGroup,
    val exercises: List<Exercise>,
)

sealed interface ExerciseLibraryUiState {
    data object Loading : ExerciseLibraryUiState

    /** [sections] is empty when nothing matches [filter]. */
    data class Content(
        val filter: ExerciseFilter,
        val sections: List<ExerciseSection>,
    ) : ExerciseLibraryUiState {
        val hasActiveFilter: Boolean
            get() = filter.query.isNotBlank() || filter.muscleGroup != null || filter.equipment != null
    }
}

enum class ExerciseNameError { REQUIRED, TAKEN }

/**
 * State of the add/edit sheet. [exerciseId] is null when creating a new exercise.
 * [name] only seeds the text field (and names the exercise in the delete dialog); the field owns the text after that.
 */
data class ExerciseEditorState(
    val exerciseId: Long? = null,
    val name: String = "",
    val muscleGroup: MuscleGroup = MuscleGroup.CHEST,
    val equipment: Equipment = Equipment.BARBELL,
    val nameError: ExerciseNameError? = null,
    val confirmingDelete: Boolean = false,
) {
    val isEditing: Boolean get() = exerciseId != null
}
