package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.PersonalRecord
import kotlinx.coroutines.flow.Flow

interface PersonalRecordRepository {
    /** Records set by the sets of one workout. Kept up to date as sets are ticked, edited or removed. */
    fun observeForWorkout(workoutId: Long): Flow<List<PersonalRecord>>

    /** Records ever set on one exercise, newest first. */
    fun observeForExercise(exerciseId: Long): Flow<List<PersonalRecord>>
}
