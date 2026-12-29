package com.liftlog.app.data.repository

import com.liftlog.app.data.db.dao.RoutineDao
import com.liftlog.app.data.db.dao.WorkoutDao
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity
import com.liftlog.app.data.mapper.toDomain
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.domain.repository.WorkoutRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val workoutDao: WorkoutDao,
    private val routineDao: RoutineDao,
    private val clock: Clock,
) : WorkoutRepository {

    override fun observeWorkout(id: Long): Flow<Workout?> =
        workoutDao.observeWorkout(id).map { it?.toDomain() }

    override fun observeActiveWorkout(): Flow<Workout?> =
        workoutDao.observeActiveWorkout().map { it?.toDomain() }

    override fun observeWorkoutsBetween(start: LocalDate, end: LocalDate): Flow<List<Workout>> =
        workoutDao.observeWorkoutsBetween(start, end).map { list -> list.map { it.toDomain() } }

    override fun observeWorkoutSummaries(): Flow<List<WorkoutSummary>> =
        workoutDao.observeFinishedSummaries().map { rows -> rows.map { it.toDomain() } }

    override fun observeWorkoutDates(): Flow<List<LocalDate>> = workoutDao.observeWorkoutDates()

    override suspend fun startWorkout(date: LocalDate, name: String?): Long =
        workoutDao.insertUnlessActive(newWorkout(date = date, name = name, routineId = null))

    override suspend fun startWorkoutFromRoutine(routineId: Long, date: LocalDate): Long {
        // A routine deleted a moment ago starts a blank workout instead of failing.
        val routine = routineDao.getRoutine(routineId)
            ?: return workoutDao.insertUnlessActive(newWorkout(date = date, name = null, routineId = null))
        return workoutDao.createFromRoutine(
            workout = newWorkout(date = date, name = routine.name, routineId = routine.id),
            routineExercises = routineDao.getRoutineExercises(routine.id),
        )
    }

    override suspend fun finishWorkout(id: Long) {
        workoutDao.setEndedAt(id, clock.nowMillis())
    }

    override suspend fun reopenWorkout(id: Long) {
        workoutDao.setEndedAt(id, null)
    }

    override suspend fun updateWorkoutDetails(id: Long, name: String?, note: String?, date: LocalDate) {
        val existing = workoutDao.getWorkoutEntity(id) ?: return
        workoutDao.updateWorkout(
            existing.copy(
                name = name?.trim()?.takeIf { it.isNotEmpty() },
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                date = date,
            ),
        )
    }

    override suspend fun deleteWorkout(id: Long) = workoutDao.deleteWorkout(id)

    override suspend fun copyWorkout(sourceId: Long, date: LocalDate): Long? {
        // Started and ended at the same moment: the copy was never "timed", so it has no duration.
        val now = clock.nowMillis()
        return workoutDao.copyWorkout(sourceId, date, startedAt = now, endedAt = now)
    }

    override suspend fun startWorkoutFromPrevious(sourceId: Long, date: LocalDate): Long? =
        workoutDao.startFromWorkout(sourceId, date, startedAt = clock.nowMillis())

    override suspend fun previousPerformance(
        exerciseId: Long,
        excludeWorkoutId: Long,
        onOrBefore: LocalDate,
    ): PreviousPerformance? {
        val rows = workoutDao.getPreviousSets(exerciseId, excludeWorkoutId, onOrBefore)
        if (rows.isEmpty()) return null
        return PreviousPerformance(
            date = rows.first().date,
            sets = rows.mapIndexed { index, row ->
                WorkoutSet(
                    position = index,
                    weightKg = row.weightKg,
                    reps = row.reps,
                    durationSeconds = row.durationSec,
                    distanceMeters = row.distanceM,
                    calories = row.calories,
                )
            },
        )
    }

    override suspend fun addExercise(workoutId: Long, exerciseId: Long): Long =
        workoutDao.addExerciseAtEnd(workoutId, exerciseId)

    override suspend fun removeExercise(workoutExerciseId: Long) =
        workoutDao.deleteWorkoutExercise(workoutExerciseId)

    override suspend fun addSet(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
        durationSeconds: Int,
        distanceMeters: Double,
        calories: Int,
    ): Long = workoutDao.addSetAtEnd(
        workoutExerciseId, weightKg, reps, isWarmup, note, durationSeconds, distanceMeters, calories,
    )

    override suspend fun updateSet(
        setId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
    ) = workoutDao.updateSetValuesAndRefreshRecords(
        setId,
        weightKg,
        reps,
        isWarmup,
        note?.trim()?.takeIf { it.isNotEmpty() },
    )

    override suspend fun updateSetWeightAndReps(setId: Long, weightKg: Double, reps: Int) =
        workoutDao.updateWeightAndRepsAndRefreshRecords(setId, weightKg, reps)

    override suspend fun updateSetCardioValues(
        setId: Long,
        durationSeconds: Int,
        distanceMeters: Double,
        calories: Int,
    ) = workoutDao.updateCardioValues(setId, durationSeconds, distanceMeters, calories)

    override suspend fun setSetWarmup(setId: Long, isWarmup: Boolean) =
        workoutDao.updateWarmupAndRefreshRecords(setId, isWarmup)

    override suspend fun setSetNote(setId: Long, note: String?) =
        workoutDao.updateNote(setId, note?.trim()?.takeIf { it.isNotEmpty() })

    override suspend fun setSetCompleted(setId: Long, completed: Boolean) =
        workoutDao.setCompletedAtAndRefreshRecords(setId, if (completed) clock.nowMillis() else null)

    override suspend fun duplicateSet(setId: Long): Long? = workoutDao.duplicateSetAtEnd(setId)

    override suspend fun deleteSet(setId: Long) = workoutDao.deleteSet(setId)

    override suspend fun restoreSet(workoutExerciseId: Long, set: WorkoutSet): Long? = workoutDao.restoreSet(
        workoutExerciseId,
        WorkoutSetEntity(
            workoutExerciseId = workoutExerciseId,
            position = set.position,
            weightKg = set.weightKg,
            reps = set.reps,
            isWarmup = set.isWarmup,
            note = set.note,
            completedAt = set.completedAt,
            durationSec = set.durationSeconds,
            distanceM = set.distanceMeters,
            calories = set.calories,
        ),
    )

    private fun newWorkout(date: LocalDate, name: String?, routineId: Long?) = WorkoutEntity(
        date = date,
        name = name?.trim()?.takeIf { it.isNotEmpty() },
        startedAt = clock.nowMillis(),
        endedAt = null,
        note = null,
        routineId = routineId,
    )
}
