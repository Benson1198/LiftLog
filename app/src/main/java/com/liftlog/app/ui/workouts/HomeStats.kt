package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.WorkoutSummary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The numbers on the card at the top of the Workouts tab. */
data class HomeStats(
    /** Finished workouts dated this week (up to today). */
    val workoutsThisWeek: Int,
    /** Sets done in those workouts. */
    val setsThisWeek: Int,
    /** Weeks in a row with at least one workout, counting back from this week (or last week if this one is still empty). */
    val weekStreak: Int,
    /** The newest finished workout, if there is one. */
    val last: WorkoutSummary?,
)

object HomeStatsCalculator {

    /**
     * Works out the stats from the finished workouts ([finished], newest first) as of [today].
     * Weeks start on [weekStart]. Workouts dated after [today] are ignored.
     */
    fun compute(
        finished: List<WorkoutSummary>,
        today: LocalDate,
        weekStart: DayOfWeek = DayOfWeek.MONDAY,
    ): HomeStats {
        val past = finished.filter { !it.date.isAfter(today) }
        val thisWeek = startOfWeek(today, weekStart)
        val inThisWeek = past.filter { startOfWeek(it.date, weekStart) == thisWeek }

        val weeks = past.map { startOfWeek(it.date, weekStart) }.toSet()
        var cursor = if (thisWeek in weeks) thisWeek else thisWeek.minusWeeks(1)
        var streak = 0
        while (cursor in weeks) {
            streak++
            cursor = cursor.minusWeeks(1)
        }

        return HomeStats(
            workoutsThisWeek = inThisWeek.size,
            setsThisWeek = inThisWeek.sumOf { it.setCount },
            weekStreak = streak,
            last = past.firstOrNull(),
        )
    }

    private fun startOfWeek(date: LocalDate, weekStart: DayOfWeek): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(weekStart))
}
