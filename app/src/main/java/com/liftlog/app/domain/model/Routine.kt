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
)
