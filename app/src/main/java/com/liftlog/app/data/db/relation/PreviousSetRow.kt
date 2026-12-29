package com.liftlog.app.data.db.relation

import java.time.LocalDate

/** One ticked working set from the last time an exercise was done, with the date of that workout. */
data class PreviousSetRow(
    val date: LocalDate,
    val weightKg: Double,
    val reps: Int,
    val durationSec: Int,
    val distanceM: Double,
    val calories: Int,
)
