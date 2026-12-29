package com.liftlog.app.ui.exercises

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroupSummary
import com.liftlog.app.domain.model.TrackingType

/** The muscle-group list, the first screen of the library and of the exercise picker. */
sealed interface ExerciseGroupsUiState {
    data object Loading : ExerciseGroupsUiState

    data class Content(val groups: List<MuscleGroupSummary>) : ExerciseGroupsUiState
}

enum class MuscleGroupNameError { REQUIRED, TAKEN }

/** The "Add muscle group" dialog. The name field owns its text; [error] is the last rejection, if any. */
data class AddMuscleGroupState(val error: MuscleGroupNameError? = null)

/** The exercises of one muscle group, for the screen opened from the group list. */
sealed interface ExerciseLibraryUiState {
    data object Loading : ExerciseLibraryUiState

    /** [exercises] holds the group's exercises that match [equipment] and [query] (empty if none do). */
    data class Content(
        val group: MuscleGroup,
        val equipment: Equipment?,
        val query: String,
        val exercises: List<Exercise>,
    ) : ExerciseLibraryUiState {
        val hasActiveFilter: Boolean get() = query.isNotBlank() || equipment != null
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
    val tracking: TrackingType = TrackingType.WEIGHT_REPS,
    val nameError: ExerciseNameError? = null,
    val confirmingDelete: Boolean = false,
) {
    val isEditing: Boolean get() = exerciseId != null
}

/** The "Rename muscle group" dialog for [group]. [error] is the last rejection, if any. */
data class RenameMuscleGroupState(val group: MuscleGroup, val error: MuscleGroupNameError? = null)
