package com.liftlog.app.data.db.relation

import java.time.LocalDate

/** A logged working set with its workout's date. Mapped to [com.liftlog.app.domain.model.SetPoint]. */
data class SetPointRow(
    val date: LocalDate,
    val weightKg: Double,
    val reps: Int,
)
