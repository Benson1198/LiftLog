package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.PersonalRecordDao
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.repository.PersonalRecordRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class PersonalRecordRepositoryImpl @Inject constructor(
    private val dao: PersonalRecordDao,
) : PersonalRecordRepository {

    override fun observeForWorkout(workoutId: Long): Flow<List<PersonalRecord>> =
        dao.observeForWorkout(workoutId).map { list -> list.map { it.toDomain() } }

    override fun observeForExercise(exerciseId: Long): Flow<List<PersonalRecord>> =
        dao.observeForExercise(exerciseId).map { list -> list.map { it.toDomain() } }
}
