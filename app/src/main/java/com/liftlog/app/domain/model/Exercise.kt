package com.liftlog.app.domain.model

data class Exercise(
    val id: Long = 0,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    /** True for exercises the user created; preloaded ones cannot be deleted. */
    val isCustom: Boolean = false,
    /** What a set of this exercise records (weight and reps, or time, distance and calories...). */
    val tracking: TrackingType = TrackingType.WEIGHT_REPS,
)

/** Filters for the exercise list. Null means "any". A blank [query] matches everything. */
data class ExerciseFilter(
    val query: String = "",
    val muscleGroup: MuscleGroup? = null,
    val equipment: Equipment? = null,
)
