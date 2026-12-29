package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.SetPoint
import kotlinx.coroutines.flow.Flow

interface ProgressRepository {
    /** Exercises with chartable history, the most recently trained first. */
    fun observeExercisesWithHistory(): Flow<List<Exercise>>

    /** Every ticked working set of the exercise grouped by workout, newest workout first. */
    fun observeExerciseHistory(exerciseId: Long): Flow<List<ExerciseSession>>

    /** Working sets logged for the exercise, oldest first. */
    fun observeSetPoints(exerciseId: Long): Flow<List<SetPoint>>
}
