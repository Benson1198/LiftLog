package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun observeRoutines(): Flow<List<Routine>>

    fun observeRoutine(id: Long): Flow<Routine?>

    /** Creates a routine from (exerciseId, targetSets) pairs, kept in the given order. */
    suspend fun createRoutine(name: String, exercises: List<Pair<Long, Int?>>): Long

    /** Saves a logged workout as a routine; target sets are its non-warm-up set counts. Null if the workout is gone. */
    suspend fun createRoutineFromWorkout(workoutId: Long, name: String): Long?

    /**
     * Renames routine [id] and replaces its exercises with the given (exerciseId, targetSets)
     * pairs, in order. Returns false if the routine no longer exists.
     */
    suspend fun updateRoutine(id: Long, name: String, exercises: List<Pair<Long, Int?>>): Boolean

    suspend fun renameRoutine(id: Long, name: String)

    suspend fun deleteRoutine(id: Long)
}
