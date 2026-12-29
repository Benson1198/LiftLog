package com.liftlog.app.domain.calc

import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.PersonalRecordType.ESTIMATED_ONE_REP_MAX
import com.liftlog.app.domain.model.PersonalRecordType.REPS_AT_WEIGHT
import com.liftlog.app.domain.model.PersonalRecordType.WEIGHT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalRecordDetectorTest {

    private fun set(weightKg: Double, reps: Int) = RecordSet(weightKg, reps)

    private fun types(candidate: RecordSet, vararg previous: RecordSet): Set<PersonalRecordType> =
        PersonalRecordDetector.detect(candidate, previous.toList()).map { it.type }.toSet()

    @Test
    fun `the first set of an exercise only sets a baseline`() {
        assertTrue(PersonalRecordDetector.detect(set(100.0, 5), emptyList()).isEmpty())
    }

    @Test
    fun `a heavier set with the same reps beats weight, estimated 1RM, but not reps at a new weight`() {
        val records = PersonalRecordDetector.detect(set(105.0, 5), listOf(set(100.0, 5)))

        assertEquals(setOf(WEIGHT, ESTIMATED_ONE_REP_MAX), records.map { it.type }.toSet())
        val estimate = records.single { it.type == ESTIMATED_ONE_REP_MAX }
        assertEquals(OneRepMax.epley(105.0, 5), estimate.value, 1e-9)
        assertEquals(105.0, records.single { it.type == WEIGHT }.value, 0.0)
    }

    @Test
    fun `matching the previous best is not a record`() {
        assertTrue(types(set(100.0, 5), set(100.0, 5)).isEmpty())
    }

    @Test
    fun `lighter and weaker sets are not records`() {
        assertTrue(types(set(90.0, 5), set(100.0, 5)).isEmpty())
    }

    @Test
    fun `more reps at the same weight is a reps record and carries the weight`() {
        val records = PersonalRecordDetector.detect(set(100.0, 8), listOf(set(100.0, 5)))

        val reps = records.single { it.type == REPS_AT_WEIGHT }
        assertEquals(8.0, reps.value, 0.0)
        assertEquals(100.0, reps.weightKg ?: -1.0, 0.0)
        // The extra reps also raise the estimated 1RM, but the weight is not heavier.
        assertTrue(records.any { it.type == ESTIMATED_ONE_REP_MAX })
        assertFalse(records.any { it.type == WEIGHT })
    }

    @Test
    fun `reps are only compared with sets at the same weight`() {
        // 8 reps at 80 kg beats nothing done at 80 kg, so there is no reps record.
        assertFalse(REPS_AT_WEIGHT in types(set(80.0, 8), set(100.0, 5)))
    }

    @Test
    fun `a heavier single can be a weight record without being an estimated 1RM record`() {
        // 100 x 10 estimates a 1RM of about 133 kg, more than a single at 110 kg.
        val result = types(set(110.0, 1), set(100.0, 10))

        assertEquals(setOf(WEIGHT), result)
    }

    @Test
    fun `a lighter set can still be an estimated 1RM record`() {
        val result = types(set(90.0, 15), set(100.0, 5))

        assertEquals(setOf(ESTIMATED_ONE_REP_MAX), result)
    }

    @Test
    fun `the best of all earlier sets is what has to be beaten`() {
        val earlier = arrayOf(set(60.0, 10), set(100.0, 5), set(80.0, 8))

        assertTrue(types(set(100.0, 5), *earlier).isEmpty())
        assertTrue(WEIGHT in types(set(102.5, 3), *earlier))
    }

    @Test
    fun `sets without weight or reps neither count nor are compared`() {
        // A bodyweight-style set with 0 kg cannot set a record.
        assertTrue(types(set(0.0, 20), set(50.0, 5)).isEmpty())
        assertTrue(types(set(50.0, 0), set(50.0, 5)).isEmpty())
        // And earlier empty sets are ignored: with only unusable history there is nothing to beat.
        assertTrue(types(set(50.0, 5), set(0.0, 10), set(60.0, 0)).isEmpty())
    }

    @Test
    fun `weights that differ only by float noise count as the same weight`() {
        val records = PersonalRecordDetector.detect(set(45.35923700000001, 6), listOf(set(45.359237, 5)))

        assertTrue(records.any { it.type == REPS_AT_WEIGHT })
        assertFalse(records.any { it.type == WEIGHT })
    }
}
