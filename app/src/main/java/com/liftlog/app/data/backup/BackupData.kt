package com.liftlog.app.data.backup

import com.liftlog.app.data.db.entity.BodyWeightEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.RoutineEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity
import com.liftlog.app.domain.model.BackupSummary

/** Every row of every table, keeping the ids so that the references between rows survive a restore. */
data class BackupData(
    val exercises: List<ExerciseEntity>,
    val routines: List<RoutineEntity>,
    val routineExercises: List<RoutineExerciseEntity>,
    val workouts: List<WorkoutEntity>,
    val workoutExercises: List<WorkoutExerciseEntity>,
    val sets: List<WorkoutSetEntity>,
    val bodyWeights: List<BodyWeightEntity>,
    val personalRecords: List<PersonalRecordEntity>,
) {
    fun summary() = BackupSummary(
        exercises = exercises.size,
        routines = routines.size,
        workouts = workouts.size,
        sets = sets.size,
        bodyWeights = bodyWeights.size,
    )
}
