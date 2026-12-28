package com.liftlog.app.data.db.relation

import java.time.LocalDate

/** One row of the history summary query. Mapped to [com.liftlog.app.domain.model.WorkoutSummary]. */
data class WorkoutSummaryRow(
    val id: Long,
    val date: LocalDate,
    val name: String?,
    val startedAt: Long,
    val endedAt: Long,
    val exerciseCount: Int,
    val setCount: Int,
    val volumeKg: Double,
)
