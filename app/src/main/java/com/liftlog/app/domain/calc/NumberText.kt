package com.liftlog.app.domain.calc

import java.math.BigDecimal
import java.math.RoundingMode

/** Turning numbers into field text and back, shared by every weight and reps input. */
object NumberText {

    /** Shows [value] with at most two decimals and no trailing zeros: 82.5 -> "82.5", 80.0 -> "80". */
    fun formatWeight(value: Double): String {
        if (!value.isFinite()) return "0"
        // valueOf uses the shortest decimal form (1.005, not 1.00499999...), so rounding matches what people expect.
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }

    /** Field text for a stored value; zero shows as an empty field so the placeholder is visible. */
    fun weightFieldText(value: Double): String = if (value == 0.0) "" else formatWeight(value)

    fun repsFieldText(value: Int): String = if (value == 0) "" else value.toString()

    /** The largest weight accepted in a field, in whatever unit the user types. */
    const val MAX_TYPED_WEIGHT = 100_000.0

    /** The largest rep count accepted in a field. */
    const val MAX_TYPED_REPS = 10_000

    /**
     * Parses a typed weight. A blank field counts as 0. Accepts "," as the decimal separator.
     * Returns null for anything that is not a number from 0 to [MAX_TYPED_WEIGHT].
     */
    fun parseWeight(text: String): Double? {
        val cleaned = text.trim().replace(',', '.')
        if (cleaned.isEmpty()) return 0.0
        val value = cleaned.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() && it >= 0.0 && it <= MAX_TYPED_WEIGHT }
    }

    /** Parses typed reps. A blank field counts as 0; negatives, non-numbers and more than [MAX_TYPED_REPS] return null. */
    fun parseReps(text: String): Int? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return 0
        return cleaned.toIntOrNull()?.takeIf { it in 0..MAX_TYPED_REPS }
    }
}
