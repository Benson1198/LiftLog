package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.Routine
import com.liftlog.app.domain.model.Workout

/** The routines section of the Workouts tab. */
sealed interface RoutinesUiState {
    data object Loading : RoutinesUiState

    /** Routines sorted by name; empty when the user has none. */
    data class Content(val routines: List<Routine>) : RoutinesUiState
}

sealed interface WorkoutsUiState {
    data object Loading : WorkoutsUiState

    /** No workout in progress: the tab invites the user to start one. */
    data object Idle : WorkoutsUiState

    data class Active(val workout: Workout) : WorkoutsUiState {
        val exerciseCount: Int get() = workout.exercises.size

        /** Ticked working sets with something filled in, the same rule History uses, so the number does not change when the workout is finished. */
        val setCount: Int
            get() = workout.exercises.sumOf { entry ->
                entry.sets.count { !it.isWarmup && it.hasValues && it.isCompleted }
            }
    }
}
