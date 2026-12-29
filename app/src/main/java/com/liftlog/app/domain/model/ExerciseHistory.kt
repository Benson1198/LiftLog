package com.liftlog.app.domain.model

import java.time.LocalDate

/** The ticked working sets of one exercise in one workout. */
data class ExerciseSession(
    val workoutId: Long,
    val date: LocalDate,
    val sets: List<WorkoutSet>,
)
