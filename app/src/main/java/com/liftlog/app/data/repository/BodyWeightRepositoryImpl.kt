package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.BodyWeightDao
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.domain.model.BodyWeightEntry
import com.liftlog.app.domain.repository.BodyWeightRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class BodyWeightRepositoryImpl @Inject constructor(
    private val dao: BodyWeightDao,
) : BodyWeightRepository {

    override fun observeEntries(): Flow<List<BodyWeightEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun saveWeight(date: LocalDate, weightKg: Double, replacingId: Long?) =
        dao.save(date, weightKg, replacingId)

    override suspend fun deleteEntry(id: Long) = dao.delete(id)
}
