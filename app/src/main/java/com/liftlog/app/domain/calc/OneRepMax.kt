package com.liftlog.app.domain.calc

/** Estimated one-rep max. */
object OneRepMax {

    /**
     * Epley formula: weight x (1 + reps / 30). A single rep is the weight itself.
     * Returns 0 for a non-positive weight or no reps. Accuracy drops for very high rep counts.
     */
    fun epley(weight: Double, reps: Int): Double = when {
        weight <= 0.0 || reps <= 0 -> 0.0
        reps == 1 -> weight
        else -> weight * (1.0 + reps / EPLEY_DIVISOR)
    }

    private const val EPLEY_DIVISOR = 30.0
}
