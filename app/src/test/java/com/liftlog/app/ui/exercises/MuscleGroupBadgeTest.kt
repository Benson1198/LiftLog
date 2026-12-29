package com.liftlog.app.ui.exercises

import com.liftlog.app.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleGroupBadgeTest {

    @Test
    fun neighbouringBuiltInGroupsGetDifferentColors() {
        val indexes = MuscleGroup.entries.map { it.accentIndex() }
        indexes.zipWithNext().forEach { (a, b) -> assertTrue(a != b) }
    }

    @Test
    fun aGroupAlwaysGetsTheSameColor() {
        assertEquals(MuscleGroup.custom("Neck").accentIndex(), MuscleGroup.custom("Neck").accentIndex())
    }

    @Test
    fun everyIndexIsInsideThePalette() {
        val groups = MuscleGroup.entries + listOf("Neck", "Grip", "Rotator cuff", "Ü", "").map { MuscleGroup.custom(it) }
        groups.forEach { assertTrue(it.accentIndex() in 0..9) }
    }
}
