package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    /** Exercises matching [filter], sorted by name (case-insensitive). */
    fun observeExercises(filter: ExerciseFilter = ExerciseFilter()): Flow<List<Exercise>>

    suspend fun getExercise(id: Long): Exercise?

    /** True if another exercise already has this [name] (case-insensitive, trimmed). [excludeId] is the exercise being edited. */
    suspend fun nameExists(name: String, excludeId: Long? = null): Boolean

    /** Creates a user exercise and returns its id. [name] is trimmed. */
    suspend fun createCustomExercise(name: String, muscleGroup: MuscleGroup, equipment: Equipment): Long

    /** Updates a user exercise. Preloaded exercises are left unchanged. */
    suspend fun updateCustomExercise(exercise: Exercise)

    /** Deletes a user exercise (and, by cascade, its logged sets). Returns false for preloaded or missing ones. */
    suspend fun deleteCustomExercise(id: Long): Boolean
}
