package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.SetPoint
import kotlinx.coroutines.flow.Flow

interface ProgressRepository {
    /** Exercises with chartable history, the most recently trained first. */
    fun observeExercisesWithHistory(): Flow<List<Exercise>>

    /** Working sets logged for the exercise, oldest first. */
    fun observeSetPoints(exerciseId: Long): Flow<List<SetPoint>>
}
