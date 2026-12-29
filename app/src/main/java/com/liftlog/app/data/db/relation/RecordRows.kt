package com.liftlog.app.data.db.relation

/** What the personal-record check needs to know about the set that changed. */
data class RecordCandidateRow(
    val exerciseId: Long,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean,
    val completedAt: Long?,
)

/** Weight and reps of an earlier set of the same exercise. */
data class RecordSetRow(
    val weightKg: Double,
    val reps: Int,
)
