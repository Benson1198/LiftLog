package com.liftlog.app.domain.model

import java.time.LocalDate

/**
 * How an exercise went the last time it was done (ticked working sets of the most recent earlier
 * workout), shown as a hint in the workout and used to pre-fill new sets.
 */
data class PreviousPerformance(
    val date: LocalDate,
    val sets: List<WorkoutSet>,
) {
    /** The set to start from for the working set at [index] (0-based): the same one as last time, else the last one. */
    fun setFor(index: Int): WorkoutSet? = sets.getOrNull(index) ?: sets.lastOrNull()
}
