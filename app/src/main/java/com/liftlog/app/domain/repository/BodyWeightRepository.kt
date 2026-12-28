package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.BodyWeightEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface BodyWeightRepository {
    /** All readings, oldest first. */
    fun observeEntries(): Flow<List<BodyWeightEntry>>

    /** Saves the weight for [date], replacing any earlier reading for that date. */
    suspend fun saveWeight(date: LocalDate, weightKg: Double)

    suspend fun deleteEntry(id: Long)
}
