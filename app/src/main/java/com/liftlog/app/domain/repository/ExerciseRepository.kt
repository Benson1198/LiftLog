package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroupSummary
import com.liftlog.app.domain.model.TrackingType
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    /** Exercises matching [filter], sorted by name (case-insensitive). */
    fun observeExercises(filter: ExerciseFilter = ExerciseFilter()): Flow<List<Exercise>>

    /** The exercises used in a workout most recently, newest first, at most [limit]. */
    fun observeRecentExercises(limit: Int): Flow<List<Exercise>>

    /**
     * Every muscle group with its exercise count: the built-in groups in their usual order, then
     * the user-added ones by name. Updates when exercises or groups change.
     */
    fun observeMuscleGroups(): Flow<List<MuscleGroupSummary>>

    /**
     * Adds a user muscle group called [name] (trimmed). Returns false, adding nothing, if a user
     * group with that name (case-insensitive) already exists or the name is blank.
     */
    suspend fun addMuscleGroup(name: String): Boolean

    /**
     * Renames the user group [group] to [newName] (trimmed), moving its exercises with it. Returns false, changing
     * nothing, if [group] is built in, the name is blank or another group already has it (case-insensitive; a change
     * of letter case on the group itself is fine).
     */
    suspend fun renameMuscleGroup(group: MuscleGroup, newName: String): Boolean

    /** Deletes the user group [group] if it has no exercises. Returns false, changing nothing, otherwise or for a built-in group. */
    suspend fun deleteMuscleGroup(group: MuscleGroup): Boolean

    suspend fun getExercise(id: Long): Exercise?

    /** True if another exercise already has this [name] (case-insensitive, trimmed). [excludeId] is the exercise being edited. */
    suspend fun nameExists(name: String, excludeId: Long? = null): Boolean

    /** Creates a user exercise and returns its id. [name] is trimmed. */
    suspend fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
        tracking: TrackingType = TrackingType.WEIGHT_REPS,
    ): Long

    /** Updates a user exercise. Preloaded exercises are left unchanged. */
    suspend fun updateCustomExercise(exercise: Exercise)

    /** Deletes a user exercise (and, by cascade, its logged sets). Returns false for preloaded or missing ones. */
    suspend fun deleteCustomExercise(id: Long): Boolean
}
