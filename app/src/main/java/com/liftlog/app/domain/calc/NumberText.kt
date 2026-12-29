package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.WeightUnit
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

    /** Field text for a stored time: seconds shown as minutes ("90" seconds -> "1.5"); zero is an empty field. */
    fun minutesFieldText(seconds: Int): String = if (seconds == 0) "" else formatWeight(seconds / SECONDS_PER_MINUTE)

    /** Field text for a stored distance in meters, shown in [unit]'s distance unit (km or mi); zero is an empty field. */
    fun distanceFieldText(meters: Double, unit: WeightUnit): String =
        if (meters == 0.0) "" else formatWeight(UnitConverter.metersToDistance(meters, unit))

    /** The largest time accepted in a field: 24 hours, in minutes. */
    const val MAX_TYPED_MINUTES = 1_440.0

    /** The largest distance accepted in a field, in km or mi. */
    const val MAX_TYPED_DISTANCE = 10_000.0

    /** The largest calorie count accepted in a field. */
    const val MAX_TYPED_CALORIES = 100_000

    /**
     * Parses typed minutes (decimals allowed: "1.5" is 90 seconds) into whole seconds. A blank field counts as 0;
     * negatives, non-numbers and more than [MAX_TYPED_MINUTES] return null.
     */
    fun parseMinutes(text: String): Int? {
        val cleaned = text.trim().replace(',', '.')
        if (cleaned.isEmpty()) return 0
        val value = cleaned.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0 || value > MAX_TYPED_MINUTES) return null
        return Math.round(value * SECONDS_PER_MINUTE).toInt()
    }

    /**
     * Parses a typed distance in [unit]'s distance unit (km for kg, miles for lb) into meters. A blank field counts as 0;
     * negatives, non-numbers and more than [MAX_TYPED_DISTANCE] return null.
     */
    fun parseDistanceMeters(text: String, unit: WeightUnit): Double? {
        val cleaned = text.trim().replace(',', '.')
        if (cleaned.isEmpty()) return 0.0
        val value = cleaned.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0 || value > MAX_TYPED_DISTANCE) return null
        return UnitConverter.distanceToMeters(value, unit)
    }

    /** Parses typed calories. A blank field counts as 0; negatives, non-numbers and more than [MAX_TYPED_CALORIES] return null. */
    fun parseCalories(text: String): Int? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return 0
        return cleaned.toIntOrNull()?.takeIf { it in 0..MAX_TYPED_CALORIES }
    }

    private const val SECONDS_PER_MINUTE = 60.0

    /** Parses typed reps. A blank field counts as 0; negatives, non-numbers and more than [MAX_TYPED_REPS] return null. */
    fun parseReps(text: String): Int? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return 0
        return cleaned.toIntOrNull()?.takeIf { it in 0..MAX_TYPED_REPS }
    }
}
