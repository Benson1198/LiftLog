package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.WorkoutSummary
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeStatsTest {

    // Tuesday 29 December 2026; its week runs Monday 28 Dec to Sunday 3 Jan.
    private val today = LocalDate.of(2026, 12, 29)

    private fun workout(date: LocalDate, sets: Int = 10, id: Long = date.toEpochDay()) = WorkoutSummary(
        id = id, date = date, name = "W", startedAt = 0, endedAt = 1, exerciseCount = 3, setCount = sets, volumeKg = 1000.0,
    )

    private fun stats(vararg dates: LocalDate) =
        HomeStatsCalculator.compute(dates.sortedDescending().map { workout(it) }, today)

    @Test
    fun `no workouts gives zeros and no last workout`() {
        val result = HomeStatsCalculator.compute(emptyList(), today)
        assertEquals(0, result.workoutsThisWeek)
        assertEquals(0, result.weekStreak)
        assertNull(result.last)
    }

    @Test
    fun `counts this week's workouts and sets, with Monday as the first day`() {
        val result = stats(today, today.minusDays(1), today.minusDays(2)) // Tue, Mon, Sun (last week)
        assertEquals(2, result.workoutsThisWeek)
        assertEquals(20, result.setsThisWeek)
    }

    @Test
    fun `the streak counts consecutive weeks including this one`() {
        val result = stats(today, today.minusWeeks(1), today.minusWeeks(2))
        assertEquals(3, result.weekStreak)
    }

    @Test
    fun `a week with nothing yet does not break the streak, an earlier empty week does`() {
        // Nothing this week yet; last week and the week before had workouts.
        assertEquals(2, stats(today.minusWeeks(1), today.minusWeeks(2)).weekStreak)
        // A gap two weeks ago ends it.
        assertEquals(1, stats(today, today.minusWeeks(2)).weekStreak)
    }

    @Test
    fun `no workout this week or last week means no streak`() {
        assertEquals(0, stats(today.minusWeeks(2), today.minusWeeks(3)).weekStreak)
    }

    @Test
    fun `several workouts in one week count as one week of streak`() {
        assertEquals(1, stats(today, today.minusDays(1)).weekStreak)
    }

    @Test
    fun `workouts dated in the future are ignored and the last workout is the newest one up to today`() {
        val result = stats(today.plusDays(3), today.minusDays(4))
        assertEquals("The future workout is in this week but not counted yet", 0, result.workoutsThisWeek)
        assertEquals(today.minusDays(4), result.last!!.date)
        assertEquals(1, result.weekStreak) // last week's workout
    }

    @Test
    fun `a custom first day of the week moves the boundary`() {
        // With Sunday as the first day, Sunday 27 Dec already belongs to this week.
        val finished = listOf(workout(LocalDate.of(2026, 12, 27)))
        val result = HomeStatsCalculator.compute(finished, today, weekStart = java.time.DayOfWeek.SUNDAY)
        assertEquals(1, result.workoutsThisWeek)
    }
}
