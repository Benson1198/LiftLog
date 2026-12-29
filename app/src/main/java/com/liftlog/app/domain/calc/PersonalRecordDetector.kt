package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.PersonalRecordType
import kotlin.math.abs

/** Weight (kg) and reps of one set, as the detector sees it. */
data class RecordSet(
    val weightKg: Double,
    val reps: Int,
)

/** A record the candidate set would set. [weightKg] is only filled for REPS_AT_WEIGHT. */
data class DetectedRecord(
    val type: PersonalRecordType,
    val value: Double,
    val weightKg: Double? = null,
)

/**
 * Decides which personal records a set sets, given the earlier sets of the same exercise.
 *
 * Rules:
 *  - Only sets with weight and reps above 0 take part, on both sides. The caller leaves out
 *    warm-ups and sets that were never ticked as done.
 *  - A record has to beat the previous best; matching it is not a record.
 *  - With no earlier set to beat there is no record: the first time you do an exercise (or the
 *    first time at a given weight, for reps) sets a baseline, not a PR.
 *  - WEIGHT: heavier than any earlier set.
 *  - ESTIMATED_ONE_REP_MAX: higher Epley estimate than any earlier set.
 *  - REPS_AT_WEIGHT: more reps than any earlier set at the same weight.
 */
object PersonalRecordDetector {

    /** Weights closer than this (kg) count as the same weight. */
    private const val SAME_WEIGHT_TOLERANCE_KG = 1e-6

    /** A value must exceed the old best by more than this to count, so rounding noise is not a PR. */
    private const val EPSILON = 1e-9

    fun detect(candidate: RecordSet, previous: List<RecordSet>): List<DetectedRecord> {
        if (!qualifies(candidate)) return emptyList()
        val earlier = previous.filter(::qualifies)
        if (earlier.isEmpty()) return emptyList()

        val records = mutableListOf<DetectedRecord>()

        if (candidate.weightKg > earlier.maxOf { it.weightKg } + EPSILON) {
            records += DetectedRecord(PersonalRecordType.WEIGHT, candidate.weightKg)
        }

        val estimate = OneRepMax.epley(candidate.weightKg, candidate.reps)
        if (estimate > earlier.maxOf { OneRepMax.epley(it.weightKg, it.reps) } + EPSILON) {
            records += DetectedRecord(PersonalRecordType.ESTIMATED_ONE_REP_MAX, estimate)
        }

        val atSameWeight = earlier.filter { abs(it.weightKg - candidate.weightKg) < SAME_WEIGHT_TOLERANCE_KG }
        if (atSameWeight.isNotEmpty() && candidate.reps > atSameWeight.maxOf { it.reps }) {
            records += DetectedRecord(PersonalRecordType.REPS_AT_WEIGHT, candidate.reps.toDouble(), candidate.weightKg)
        }

        return records
    }

    /** A set can only be, or be compared against, a record if it has weight and reps. */
    fun qualifies(set: RecordSet): Boolean = set.weightKg > 0.0 && set.reps > 0
}
