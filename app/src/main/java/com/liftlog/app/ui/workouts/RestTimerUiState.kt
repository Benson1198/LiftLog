package com.liftlog.app.ui.workouts

/** What the rest bar on the workout screen shows. Kept apart from the workout state so it can tick on its own. */
sealed interface RestTimerUiState {
    data object Hidden : RestTimerUiState

    data class Running(val remainingMillis: Long, val totalMillis: Long) : RestTimerUiState {
        /** Share of the rest still to go, 1 at the start and 0 at the end. */
        val fractionLeft: Float
            get() = if (totalMillis <= 0L) 0f else (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f)
    }

    data object Finished : RestTimerUiState
}
