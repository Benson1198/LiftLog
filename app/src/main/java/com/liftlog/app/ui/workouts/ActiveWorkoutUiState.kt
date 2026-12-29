package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WeightUnit

sealed interface ActiveWorkoutUiState {
    data object Loading : ActiveWorkoutUiState

    /** The workout id does not exist (for example it was deleted). */
    data object NotFound : ActiveWorkoutUiState

    data class Content(
        val workout: Workout,
        val unit: WeightUnit,
        /** Personal records set by this workout's sets, grouped by set id. */
        val records: Map<Long, List<PersonalRecord>> = emptyMap(),
        /** The "Workout time" setting: whether the running clock is shown on the header card. */
        val showWorkoutTime: Boolean = false,
        /** How each exercise (by exercise id) went last time, for the hint line and placeholders. Missing = never done. */
        val previous: Map<Long, PreviousPerformance> = emptyMap(),
    ) : ActiveWorkoutUiState
}
