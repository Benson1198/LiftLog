package com.liftlog.app.domain.model

/**
 * A personal record set by one logged set. [value] is kilograms for [PersonalRecordType.WEIGHT]
 * and [PersonalRecordType.ESTIMATED_ONE_REP_MAX], and a rep count for
 * [PersonalRecordType.REPS_AT_WEIGHT] (then [weightKg] is the weight the reps were done at).
 */
data class PersonalRecord(
    val id: Long,
    val exerciseId: Long,
    val type: PersonalRecordType,
    val value: Double,
    val weightKg: Double?,
    val setId: Long,
    val achievedAt: Long,
)
