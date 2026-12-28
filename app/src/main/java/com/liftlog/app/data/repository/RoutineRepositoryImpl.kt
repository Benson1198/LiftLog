package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.RoutineDao
import com.liftlog.app.data.db.dao.WorkoutDao
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.domain.model.Routine
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.repository.RoutineRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoutineRepositoryImpl @Inject constructor(
    private val routineDao: RoutineDao,
    private val workoutDao: WorkoutDao,
) : RoutineRepository {

    override fun observeRoutines(): Flow<List<Routine>> =
        routineDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRoutine(id: Long): Flow<Routine?> =
        routineDao.observe(id).map { it?.toDomain() }

    override suspend fun createRoutine(name: String, exercises: List<Pair<Long, Int?>>): Long =
        routineDao.createRoutine(name.trim(), exercises)

    override suspend fun createRoutineFromWorkout(workoutId: Long, name: String): Long? {
        val workout = workoutDao.getWorkout(workoutId) ?: return null
        val exercises = workout.exercises
            .sortedBy { it.workoutExercise.position }
            .map { entry ->
                val workingSets = entry.sets.count { !it.isWarmup }
                entry.workoutExercise.exerciseId to
                    workingSets.coerceAtMost(RoutineRules.MAX_TARGET_SETS).takeIf { it > 0 }
            }
        return routineDao.createRoutine(name.trim(), exercises)
    }

    override suspend fun updateRoutine(id: Long, name: String, exercises: List<Pair<Long, Int?>>): Boolean =
        routineDao.updateRoutine(id, name.trim(), exercises)

    override suspend fun renameRoutine(id: Long, name: String) = routineDao.rename(id, name.trim())

    override suspend fun deleteRoutine(id: Long) = routineDao.delete(id)
}
