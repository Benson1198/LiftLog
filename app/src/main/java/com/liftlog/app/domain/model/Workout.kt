package com.liftlog.app.domain.model

import java.time.LocalDate

/**
 * A single set. [weightKg] is always stored in kilograms; convert for display.
 * A set counts as done once [completedAt] is set (epoch millis).
 * Cardio sets use [durationSeconds], [distanceMeters] and [calories]; skips are stored in [reps].
 * Fields an exercise does not track stay 0.
 */
data class WorkoutSet(
    val id: Long = 0,
    val position: Int,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean = false,
    val note: String? = null,
    val completedAt: Long? = null,
    val durationSeconds: Int = 0,
    val distanceMeters: Double = 0.0,
    val calories: Int = 0,
) {
    val isCompleted: Boolean get() = completedAt != null

    /** True once anything has been filled in; empty sets do not count as a set done. */
    val hasValues: Boolean get() = reps > 0 || durationSeconds > 0 || distanceMeters > 0.0 || calories > 0
}

data class WorkoutExercise(
    val id: Long,
    val exercise: Exercise,
    val position: Int,
    val sets: List<WorkoutSet>,
)

data class Workout(
    val id: Long,
    val date: LocalDate,
    val name: String?,
    val startedAt: Long,
    /** Null while the workout is still in progress. */
    val endedAt: Long?,
    val note: String?,
    val routineId: Long?,
    val exercises: List<WorkoutExercise>,
) {
    val isFinished: Boolean get() = endedAt != null
}
