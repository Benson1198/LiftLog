package com.liftlog.app.domain.model

import java.time.LocalDate

/**
 * A single set. [weightKg] is always stored in kilograms; convert for display.
 * A set counts as done once [completedAt] is set (epoch millis).
 */
data class WorkoutSet(
    val id: Long = 0,
    val position: Int,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean = false,
    val note: String? = null,
    val completedAt: Long? = null,
) {
    val isCompleted: Boolean get() = completedAt != null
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
