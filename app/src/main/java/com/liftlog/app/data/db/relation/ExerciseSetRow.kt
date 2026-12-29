package com.liftlog.app.data.db.relation

import java.time.LocalDate

/** One ticked working set of an exercise, with the workout it belongs to (for the exercise's history page). */
data class ExerciseSetRow(
    val workoutId: Long,
    val date: LocalDate,
    val weightKg: Double,
    val reps: Int,
    val durationSec: Int,
    val distanceM: Double,
    val calories: Int,
)
