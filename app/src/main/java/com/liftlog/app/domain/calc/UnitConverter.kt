package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.WeightUnit

/** Converts between kilograms (how weights are stored) and the unit shown to the user. */
object UnitConverter {
    const val POUNDS_PER_KILOGRAM = 2.2046226218

    fun kgToLb(kg: Double): Double = kg * POUNDS_PER_KILOGRAM

    fun lbToKg(lb: Double): Double = lb / POUNDS_PER_KILOGRAM

    /** Stored kilograms to the value shown in [unit]. */
    fun fromKg(kg: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> kg
        WeightUnit.LB -> kgToLb(kg)
    }

    /** A value the user typed in [unit] to kilograms for storage. */
    fun toKg(value: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> value
        WeightUnit.LB -> lbToKg(value)
    }
}
