package com.liftlog.app.domain.model

import java.time.LocalDate

/** One body weight reading per date, in kilograms. */
data class BodyWeightEntry(
    val id: Long = 0,
    val date: LocalDate,
    val weightKg: Double,
)
