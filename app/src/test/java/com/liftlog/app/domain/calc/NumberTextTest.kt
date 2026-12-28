package com.liftlog.app.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberTextTest {

    @Test
    fun `whole numbers show without decimals`() {
        assertEquals("80", NumberText.formatWeight(80.0))
        assertEquals("0", NumberText.formatWeight(0.0))
    }

    @Test
    fun `decimals are kept up to two places and trimmed`() {
        assertEquals("82.5", NumberText.formatWeight(82.5))
        assertEquals("61.23", NumberText.formatWeight(61.2349))
        assertEquals("100.1", NumberText.formatWeight(100.10))
    }

    @Test
    fun `rounding is half up at the second decimal`() {
        assertEquals("1.01", NumberText.formatWeight(1.005))
        assertEquals("2.5", NumberText.formatWeight(2.499))
    }

    @Test
    fun `zero shows as an empty field`() {
        assertEquals("", NumberText.weightFieldText(0.0))
        assertEquals("", NumberText.repsFieldText(0))
        assertEquals("82.5", NumberText.weightFieldText(82.5))
        assertEquals("8", NumberText.repsFieldText(8))
    }

    @Test
    fun `parseWeight accepts dot and comma decimals`() {
        assertEquals(82.5, NumberText.parseWeight("82.5")!!, 0.0)
        assertEquals(82.5, NumberText.parseWeight("82,5")!!, 0.0)
        assertEquals(100.0, NumberText.parseWeight("  100 ")!!, 0.0)
    }

    @Test
    fun `a blank weight counts as zero`() {
        assertEquals(0.0, NumberText.parseWeight("")!!, 0.0)
        assertEquals(0.0, NumberText.parseWeight("   ")!!, 0.0)
    }

    @Test
    fun `invalid weights are rejected`() {
        assertNull(NumberText.parseWeight("abc"))
        assertNull(NumberText.parseWeight("-5"))
        assertNull(NumberText.parseWeight("1.2.3"))
        assertNull(NumberText.parseWeight("NaN"))
        assertNull(NumberText.parseWeight("Infinity"))
    }

    @Test
    fun `absurdly large values are rejected`() {
        assertEquals(NumberText.MAX_TYPED_WEIGHT, NumberText.parseWeight("100000")!!, 0.0)
        assertNull(NumberText.parseWeight("100001"))
        assertNull(NumberText.parseWeight("1e300"))
        assertEquals(NumberText.MAX_TYPED_REPS, NumberText.parseReps("10000"))
        assertNull(NumberText.parseReps("10001"))
    }

    @Test
    fun `parseReps accepts whole numbers and blank`() {
        assertEquals(8, NumberText.parseReps("8"))
        assertEquals(12, NumberText.parseReps(" 12 "))
        assertEquals(0, NumberText.parseReps(""))
    }

    @Test
    fun `invalid reps are rejected`() {
        assertNull(NumberText.parseReps("-1"))
        assertNull(NumberText.parseReps("8.5"))
        assertNull(NumberText.parseReps("eight"))
        assertNull(NumberText.parseReps("99999999999"))
    }
}
