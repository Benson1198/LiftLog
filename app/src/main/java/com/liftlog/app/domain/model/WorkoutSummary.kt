package com.liftlog.app.domain.model

import java.time.LocalDate

/**
 * A finished workout reduced to what the history lists show. Counts and volume cover
 * working sets ticked as done only (warm-ups, 0-rep sets and sets never ticked are left out).
 */
data class WorkoutSummary(
    val id: Long,
    val date: LocalDate,
    val name: String?,
    val startedAt: Long,
    val endedAt: Long,
    val exerciseCount: Int,
    val setCount: Int,
    /** Sum of weight x reps over working sets, in kilograms. */
    val volumeKg: Double,
) {
    val durationMillis: Long get() = (endedAt - startedAt).coerceAtLeast(0L)
}
