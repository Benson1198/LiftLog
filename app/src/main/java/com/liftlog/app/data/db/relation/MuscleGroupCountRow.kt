package com.liftlog.app.data.db.relation

/** How many exercises are stored under one `muscleGroup` text value. */
data class MuscleGroupCountRow(
    val groupKey: String,
    val exerciseCount: Int,
)
