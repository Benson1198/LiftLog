package com.liftlog.app.domain.model

/**
 * What is logged for each set of an exercise. The stored names are written to the database and to
 * backups, so do not rename them.
 */
enum class TrackingType {
    /** Strength work: weight and reps. */
    WEIGHT_REPS,

    /** Treadmill, bike, rower...: time, distance and calories. */
    CARDIO,

    /** Jump rope: time and number of skips (stored in the set's reps). */
    TIME_SKIPS,
    ;

    val tracksWeight: Boolean get() = this == WEIGHT_REPS
    val tracksReps: Boolean get() = this == WEIGHT_REPS || this == TIME_SKIPS
    val tracksTime: Boolean get() = this == CARDIO || this == TIME_SKIPS
    val tracksDistance: Boolean get() = this == CARDIO
    val tracksCalories: Boolean get() = this == CARDIO
}
