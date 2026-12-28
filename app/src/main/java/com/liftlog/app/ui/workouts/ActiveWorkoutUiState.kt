package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WeightUnit

sealed interface ActiveWorkoutUiState {
    data object Loading : ActiveWorkoutUiState

    /** The workout id does not exist (for example it was deleted). */
    data object NotFound : ActiveWorkoutUiState

    data class Content(
        val workout: Workout,
        val unit: WeightUnit,
    ) : ActiveWorkoutUiState
}
