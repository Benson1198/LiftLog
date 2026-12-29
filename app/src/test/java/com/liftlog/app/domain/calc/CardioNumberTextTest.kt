package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardioNumberTextTest {

    @Test
    fun `minutes parse to whole seconds and accept dot and comma decimals`() {
        assertEquals(1_800, NumberText.parseMinutes("30"))
        assertEquals(90, NumberText.parseMinutes("1.5"))
        assertEquals(90, NumberText.parseMinutes("1,5"))
        assertEquals(100, NumberText.parseMinutes("1.67"))
    }

    @Test
    fun `a blank time is zero and bad times are rejected`() {
        assertEquals(0, NumberText.parseMinutes(""))
        assertEquals(0, NumberText.parseMinutes("  "))
        assertNull(NumberText.parseMinutes("abc"))
        assertNull(NumberText.parseMinutes("-5"))
        assertNull(NumberText.parseMinutes("1441"))
        assertEquals(86_400, NumberText.parseMinutes("1440"))
    }

    @Test
    fun `time shows as minutes and zero is an empty field`() {
        assertEquals("", NumberText.minutesFieldText(0))
        assertEquals("30", NumberText.minutesFieldText(1_800))
        assertEquals("1.5", NumberText.minutesFieldText(90))
    }

    @Test
    fun `distance converts between kilometers or miles and meters`() {
        assertEquals(5_000.0, NumberText.parseDistanceMeters("5", WeightUnit.KG)!!, 1e-9)
        assertEquals(1_609.344, NumberText.parseDistanceMeters("1", WeightUnit.LB)!!, 1e-9)
        assertEquals("5", NumberText.distanceFieldText(5_000.0, WeightUnit.KG))
        assertEquals("1", NumberText.distanceFieldText(1_609.344, WeightUnit.LB))
        assertEquals("", NumberText.distanceFieldText(0.0, WeightUnit.KG))
    }

    @Test
    fun `a typed distance survives a round trip through storage`() {
        val meters = NumberText.parseDistanceMeters("3.25", WeightUnit.LB)!!
        assertEquals("3.25", NumberText.distanceFieldText(meters, WeightUnit.LB))
    }

    @Test
    fun `bad distances are rejected and blank is zero`() {
        assertEquals(0.0, NumberText.parseDistanceMeters("", WeightUnit.KG)!!, 0.0)
        assertNull(NumberText.parseDistanceMeters("x", WeightUnit.KG))
        assertNull(NumberText.parseDistanceMeters("-1", WeightUnit.KG))
        assertNull(NumberText.parseDistanceMeters("10001", WeightUnit.KG))
    }

    @Test
    fun `calories accept whole numbers only`() {
        assertEquals(320, NumberText.parseCalories("320"))
        assertEquals(0, NumberText.parseCalories(""))
        assertNull(NumberText.parseCalories("3.5"))
        assertNull(NumberText.parseCalories("-1"))
        assertNull(NumberText.parseCalories("100001"))
    }

    @Test
    fun `tracking types say which fields they use`() {
        assertTrue(TrackingType.WEIGHT_REPS.tracksWeight && TrackingType.WEIGHT_REPS.tracksReps)
        assertFalse(TrackingType.WEIGHT_REPS.tracksTime)

        val cardio = TrackingType.CARDIO
        assertTrue(cardio.tracksTime && cardio.tracksDistance && cardio.tracksCalories)
        assertFalse(cardio.tracksWeight || cardio.tracksReps)

        val rope = TrackingType.TIME_SKIPS
        assertTrue(rope.tracksTime && rope.tracksReps)
        assertFalse(rope.tracksWeight || rope.tracksDistance || rope.tracksCalories)
    }

    @Test
    fun `a set has values once any field is filled in`() {
        fun set(reps: Int = 0, seconds: Int = 0, meters: Double = 0.0, calories: Int = 0) = WorkoutSet(
            position = 0,
            weightKg = 0.0,
            reps = reps,
            durationSeconds = seconds,
            distanceMeters = meters,
            calories = calories,
        )
        assertFalse(set().hasValues)
        assertTrue(set(reps = 50).hasValues)
        assertTrue(set(seconds = 60).hasValues)
        assertTrue(set(meters = 100.0).hasValues)
        assertTrue(set(calories = 10).hasValues)
    }
}
