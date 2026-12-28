package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.ProgressDao
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.SetPoint
import com.liftlog.app.domain.repository.ProgressRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ProgressRepositoryImpl @Inject constructor(
    private val dao: ProgressDao,
) : ProgressRepository {

    override fun observeExercisesWithHistory(): Flow<List<Exercise>> =
        dao.observeExercisesWithHistory().map { list -> list.map { it.toDomain() } }

    override fun observeSetPoints(exerciseId: Long): Flow<List<SetPoint>> =
        dao.observeSetPoints(exerciseId).map { rows ->
            rows.map { SetPoint(date = it.date, weightKg = it.weightKg, reps = it.reps) }
        }
}
