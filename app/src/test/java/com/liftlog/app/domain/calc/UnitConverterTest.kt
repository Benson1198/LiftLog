package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitConverterTest {

    @Test
    fun `one kilogram is about 2_2046 pounds`() {
        assertEquals(2.2046226218, UnitConverter.kgToLb(1.0), 1e-9)
    }

    @Test
    fun `45 lb plate is about 20_4117 kg`() {
        assertEquals(20.4117, UnitConverter.lbToKg(45.0), 1e-3)
    }

    @Test
    fun `100 kg is about 220_46 lb`() {
        assertEquals(220.46, UnitConverter.kgToLb(100.0), 1e-2)
    }

    @Test
    fun `zero stays zero both ways`() {
        assertEquals(0.0, UnitConverter.kgToLb(0.0), 0.0)
        assertEquals(0.0, UnitConverter.lbToKg(0.0), 0.0)
    }

    @Test
    fun `converting to pounds and back returns the original`() {
        listOf(0.5, 20.0, 82.5, 142.25, 500.0).forEach { kg ->
            assertEquals(kg, UnitConverter.lbToKg(UnitConverter.kgToLb(kg)), 1e-9)
        }
    }

    @Test
    fun `kilogram unit leaves values untouched`() {
        assertEquals(82.5, UnitConverter.fromKg(82.5, WeightUnit.KG), 0.0)
        assertEquals(82.5, UnitConverter.toKg(82.5, WeightUnit.KG), 0.0)
    }

    @Test
    fun `pound unit converts for display and for storage`() {
        assertEquals(UnitConverter.kgToLb(60.0), UnitConverter.fromKg(60.0, WeightUnit.LB), 0.0)
        assertEquals(UnitConverter.lbToKg(135.0), UnitConverter.toKg(135.0, WeightUnit.LB), 0.0)
    }

    @Test
    fun `a typed pound value shows back unchanged after a storage round trip`() {
        listOf(45.0, 135.0, 225.0, 317.5).forEach { typedLb ->
            val storedKg = UnitConverter.toKg(typedLb, WeightUnit.LB)
            val shown = NumberText.formatWeight(UnitConverter.fromKg(storedKg, WeightUnit.LB))
            assertEquals(NumberText.formatWeight(typedLb), shown)
        }
    }
}
