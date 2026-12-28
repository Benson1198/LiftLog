package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.ExerciseDao
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.data.mapper.toEntity
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.repository.ExerciseRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val dao: ExerciseDao,
) : ExerciseRepository {

    override fun observeExercises(filter: ExerciseFilter): Flow<List<Exercise>> =
        dao.observeFiltered(
            query = filter.query.trim(),
            muscleGroup = filter.muscleGroup,
            equipment = filter.equipment,
        ).map { list -> list.map { it.toDomain() } }

    override suspend fun getExercise(id: Long): Exercise? = dao.getById(id)?.toDomain()

    override suspend fun nameExists(name: String, excludeId: Long?): Boolean =
        dao.countByName(name.trim(), excludeId ?: NO_EXCLUDED_ID) > 0

    override suspend fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
    ): Long = dao.insert(
        ExerciseEntity(
            name = name.trim(),
            muscleGroup = muscleGroup,
            equipment = equipment,
            isCustom = true,
        ),
    )

    override suspend fun updateCustomExercise(exercise: Exercise) {
        val existing = dao.getById(exercise.id) ?: return
        if (!existing.isCustom) return
        dao.update(exercise.copy(name = exercise.name.trim(), isCustom = true).toEntity())
    }

    override suspend fun deleteCustomExercise(id: Long): Boolean = dao.deleteCustom(id) > 0

    private companion object {
        /** Row ids start at 1, so -1 never matches an existing exercise. */
        const val NO_EXCLUDED_ID = -1L
    }
}
