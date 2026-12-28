package com.liftlog.app.domain.model

data class RoutineExercise(
    val id: Long,
    val exercise: Exercise,
    val position: Int,
    val targetSets: Int?,
)

data class Routine(
    val id: Long,
    val name: String,
    val exercises: List<RoutineExercise>,
) {
    /** Sets planned across all exercises; exercises without a target count as 0. */
    val targetSetCount: Int get() = exercises.sumOf { it.targetSets ?: 0 }
}

/** Limits the routine editor enforces. */
object RoutineRules {
    const val MAX_NAME_LENGTH = 60
    const val DEFAULT_TARGET_SETS = 3
    const val MIN_TARGET_SETS = 1
    const val MAX_TARGET_SETS = 20
}
