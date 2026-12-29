package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.ExerciseDao
import com.liftlog.app.data.db.entity.CustomMuscleGroupEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.data.mapper.toEntity
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroupSummary
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.repository.ExerciseRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class ExerciseRepositoryImpl @Inject constructor(
    private val dao: ExerciseDao,
) : ExerciseRepository {

    override fun observeExercises(filter: ExerciseFilter): Flow<List<Exercise>> =
        dao.observeFiltered(
            query = escapeLike(filter.query.trim()),
            muscleGroup = filter.muscleGroup,
            equipment = filter.equipment,
        ).map { list -> list.map { it.toDomain() } }

    override fun observeRecentExercises(limit: Int): Flow<List<Exercise>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    override fun observeMuscleGroups(): Flow<List<MuscleGroupSummary>> =
        combine(dao.observeGroupCounts(), dao.observeCustomGroupNames()) { counts, customNames ->
            val countByKey = counts.associate { it.groupKey to it.exerciseCount }
            // A user group is known from its own table and from exercises that carry its key.
            val customGroups = (customNames.map { MuscleGroup.custom(it) } +
                counts.mapNotNull { MuscleGroup.fromKeyOrNull(it.groupKey) }.filterNot { it.isBuiltIn })
                .distinct()
                .sortedBy { it.customName.orEmpty().lowercase() }
            (MuscleGroup.entries + customGroups).map { group ->
                MuscleGroupSummary(group, countByKey[group.key] ?: 0)
            }
        }

    /** Compared in Kotlin so that case is ignored for every alphabet. */
    override suspend fun addMuscleGroup(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val known = dao.getCustomGroupNames() +
            dao.getGroupKeysInUse().mapNotNull { MuscleGroup.fromKeyOrNull(it)?.customName }
        if (known.any { it.trim().equals(trimmed, ignoreCase = true) }) return false
        return dao.insertCustomGroup(CustomMuscleGroupEntity(trimmed)) != -1L
    }

    override suspend fun renameMuscleGroup(group: MuscleGroup, newName: String): Boolean {
        val oldName = group.customName ?: return false
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed == oldName) return true
        val others = (dao.getCustomGroupNames() +
            dao.getGroupKeysInUse().mapNotNull { MuscleGroup.fromKeyOrNull(it)?.customName })
            .filter { it != oldName }
        if (others.any { it.trim().equals(trimmed, ignoreCase = true) }) return false
        dao.renameCustomGroup(oldName, trimmed)
        return true
    }

    override suspend fun deleteMuscleGroup(group: MuscleGroup): Boolean {
        val name = group.customName ?: return false
        return dao.deleteEmptyCustomGroup(name)
    }

    override suspend fun getExercise(id: Long): Exercise? = dao.getById(id)?.toDomain()

    /** Compared in Kotlin so that case is ignored for every alphabet, not just ASCII like SQLite does. */
    override suspend fun nameExists(name: String, excludeId: Long?): Boolean {
        val wanted = name.trim()
        return dao.getIdsAndNames().any { it.id != excludeId && it.name.trim().equals(wanted, ignoreCase = true) }
    }

    override suspend fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
        tracking: TrackingType,
    ): Long = dao.insert(
        ExerciseEntity(
            name = name.trim(),
            muscleGroup = muscleGroup,
            equipment = equipment,
            isCustom = true,
            tracking = tracking,
        ),
    )

    override suspend fun updateCustomExercise(exercise: Exercise) {
        val existing = dao.getById(exercise.id) ?: return
        if (!existing.isCustom) return
        dao.update(exercise.copy(name = exercise.name.trim(), isCustom = true).toEntity())
    }

    override suspend fun deleteCustomExercise(id: Long): Boolean = dao.deleteCustom(id) > 0

    private companion object {
        /** Makes `%`, `_` and `\` match themselves in a `LIKE ... ESCAPE '\'` query. */
        fun escapeLike(text: String): String =
            text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    }
}
