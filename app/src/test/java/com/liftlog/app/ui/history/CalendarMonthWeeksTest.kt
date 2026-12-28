package com.liftlog.app.ui.history

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMonthWeeksTest {

    @Test
    fun `december 2026 starts on a tuesday, so a monday-first grid has one leading blank`() {
        val weeks = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.MONDAY)

        assertNull(weeks[0][0])
        assertEquals(LocalDate.of(2026, 12, 1), weeks[0][1])
        assertEquals(5, weeks.size)
    }

    @Test
    fun `the same month with a sunday-first grid has two leading blanks`() {
        val weeks = monthWeeks(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)

        assertNull(weeks[0][0])
        assertNull(weeks[0][1])
        assertEquals(LocalDate.of(2026, 12, 1), weeks[0][2])
    }

    @Test
    fun `every row has seven cells and every day appears exactly once in order`() {
        listOf(
            YearMonth.of(2026, 2),
            YearMonth.of(2024, 2),
            YearMonth.of(2026, 12),
            YearMonth.of(2027, 5),
        ).forEach { month ->
            listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY, DayOfWeek.SATURDAY).forEach { first ->
                val weeks = monthWeeks(month, first)
                assertTrue(weeks.all { it.size == 7 })
                val days = weeks.flatten().filterNotNull()
                assertEquals((1..month.lengthOfMonth()).map { month.atDay(it) }, days)
            }
        }
    }

    @Test
    fun `a month that starts on the first weekday has no leading blanks`() {
        // 1 June 2026 is a Monday.
        val weeks = monthWeeks(YearMonth.of(2026, 6), DayOfWeek.MONDAY)

        assertEquals(LocalDate.of(2026, 6, 1), weeks[0][0])
    }

    @Test
    fun `february 2027 fits exactly four weeks in a monday-first grid`() {
        // 1 Feb 2027 is a Monday and the month has 28 days.
        val weeks = monthWeeks(YearMonth.of(2027, 2), DayOfWeek.MONDAY)

        assertEquals(4, weeks.size)
        assertEquals(LocalDate.of(2027, 2, 28), weeks.last().last())
    }
}
