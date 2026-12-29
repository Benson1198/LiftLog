package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.ProgressDao
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.SetPoint
import com.liftlog.app.domain.model.WorkoutSet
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

    override fun observeExerciseHistory(exerciseId: Long): Flow<List<ExerciseSession>> =
        dao.observeExerciseSets(exerciseId).map { rows ->
            // Rows arrive grouped by workout, so a new group starts whenever the workout id changes.
            val sessions = mutableListOf<ExerciseSession>()
            for (row in rows) {
                val set = WorkoutSet(
                    position = 0,
                    weightKg = row.weightKg,
                    reps = row.reps,
                    durationSeconds = row.durationSec,
                    distanceMeters = row.distanceM,
                    calories = row.calories,
                )
                val last = sessions.lastOrNull()
                if (last != null && last.workoutId == row.workoutId) {
                    sessions[sessions.lastIndex] = last.copy(sets = last.sets + set.copy(position = last.sets.size))
                } else {
                    sessions += ExerciseSession(row.workoutId, row.date, listOf(set))
                }
            }
            sessions
        }

    override fun observeSetPoints(exerciseId: Long): Flow<List<SetPoint>> =
        dao.observeSetPoints(exerciseId).map { rows ->
            rows.map { SetPoint(date = it.date, weightKg = it.weightKg, reps = it.reps) }
        }
}
