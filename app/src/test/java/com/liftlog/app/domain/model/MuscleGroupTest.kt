package com.liftlog.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleGroupTest {

    @Test
    fun `built-in groups keep the keys they were stored under before groups could be added`() {
        assertEquals(
            listOf(
                "CHEST", "BACK", "SHOULDERS", "BICEPS", "TRICEPS", "FOREARMS", "QUADS", "HAMSTRINGS",
                "GLUTES", "CALVES", "ABS", "FULL_BODY", "CARDIO",
            ),
            MuscleGroup.entries.map { it.key },
        )
        assertTrue(MuscleGroup.entries.all { it.isBuiltIn && it.customName == null })
    }

    @Test
    fun `a user group has its own key and name, and never equals a built-in group`() {
        val group = MuscleGroup.custom("  Chest ")

        assertEquals("custom:Chest", group.key)
        assertEquals("Chest", group.customName)
        assertFalse(group.isBuiltIn)
        assertFalse(group == MuscleGroup.CHEST)
    }

    @Test
    fun `fromKeyOrNull accepts built-in keys and well-formed user keys only`() {
        assertEquals(MuscleGroup.BACK, MuscleGroup.fromKeyOrNull("BACK"))
        assertEquals(MuscleGroup.custom("Neck"), MuscleGroup.fromKeyOrNull("custom:Neck"))
        assertNull(MuscleGroup.fromKeyOrNull("NECK"))
        assertNull(MuscleGroup.fromKeyOrNull("custom:"))
        assertNull(MuscleGroup.fromKeyOrNull("custom:  "))
        assertNull(MuscleGroup.fromKeyOrNull("custom: Neck"))
        assertNull(MuscleGroup.fromKeyOrNull(""))
    }
}
