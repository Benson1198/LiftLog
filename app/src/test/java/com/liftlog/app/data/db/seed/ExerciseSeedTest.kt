package com.liftlog.app.data.db.seed

import com.liftlog.app.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSeedTest {

    @Test
    fun `seed names are unique ignoring case`() {
        val names = ExerciseSeed.all.map { it.name.lowercase() }
        val duplicates = names.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertEquals("Duplicate seed exercises: $duplicates", emptySet<String>(), duplicates)
    }

    @Test
    fun `seed names are not blank and have no stray whitespace`() {
        ExerciseSeed.all.forEach { seed ->
            assertTrue("Blank name", seed.name.isNotBlank())
            assertEquals("Untrimmed name '${seed.name}'", seed.name.trim(), seed.name)
        }
    }

    @Test
    fun `every muscle group has at least one seed exercise`() {
        val covered = ExerciseSeed.all.map { it.muscleGroup }.toSet()
        assertEquals(MuscleGroup.entries.toSet(), covered)
    }

    @Test
    fun `seed is a reasonably complete library`() {
        assertTrue("Expected at least 80 exercises, got ${ExerciseSeed.all.size}", ExerciseSeed.all.size >= 80)
    }
}
