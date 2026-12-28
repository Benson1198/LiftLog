package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.BodyWeightEntry
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface BodyWeightRepository {
    /** All readings, oldest first. */
    fun observeEntries(): Flow<List<BodyWeightEntry>>

    /**
     * Saves the weight for [date], replacing any earlier reading for that date.
     * Pass [replacingId] when editing a reading so it is changed or moved rather than duplicated.
     */
    suspend fun saveWeight(date: LocalDate, weightKg: Double, replacingId: Long? = null)

    suspend fun deleteEntry(id: Long)
}
