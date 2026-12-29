package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.WeightUnit

/**
 * Converts between kilograms (how weights are stored) and the unit shown to the user.
 * Distances are stored in meters; the unit setting picks kilometers for kg and miles for lb.
 */
object UnitConverter {
    const val POUNDS_PER_KILOGRAM = 2.2046226218
    const val METERS_PER_KILOMETER = 1_000.0
    const val METERS_PER_MILE = 1_609.344

    /** Stored meters to the distance shown in [unit]: kilometers for [WeightUnit.KG], miles for [WeightUnit.LB]. */
    fun metersToDistance(meters: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> meters / METERS_PER_KILOMETER
        WeightUnit.LB -> meters / METERS_PER_MILE
    }

    /** A distance typed in [unit]'s distance unit (km or mi) to meters for storage. */
    fun distanceToMeters(value: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> value * METERS_PER_KILOMETER
        WeightUnit.LB -> value * METERS_PER_MILE
    }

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
