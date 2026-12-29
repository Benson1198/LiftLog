package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.liftlog.app.data.backup.BackupData
import com.liftlog.app.data.db.entity.BodyWeightEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.RoutineEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity

/** Reads and rewrites every table at once, for backup and restore. */
@Dao
abstract class BackupDao {

    @Query("SELECT * FROM exercise ORDER BY id")
    protected abstract suspend fun exercises(): List<ExerciseEntity>

    @Query("SELECT * FROM routine ORDER BY id")
    protected abstract suspend fun routines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_exercise ORDER BY id")
    protected abstract suspend fun routineExercises(): List<RoutineExerciseEntity>

    @Query("SELECT * FROM workout ORDER BY id")
    protected abstract suspend fun workouts(): List<WorkoutEntity>

    @Query("SELECT * FROM workout_exercise ORDER BY id")
    protected abstract suspend fun workoutExercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_set ORDER BY id")
    protected abstract suspend fun sets(): List<WorkoutSetEntity>

    @Query("SELECT * FROM body_weight ORDER BY id")
    protected abstract suspend fun bodyWeights(): List<BodyWeightEntity>

    @Query("SELECT * FROM personal_record ORDER BY id")
    protected abstract suspend fun personalRecords(): List<PersonalRecordEntity>

    /** A consistent copy of everything: all tables are read inside one transaction. */
    @Transaction
    open suspend fun snapshot(): BackupData = BackupData(
        exercises = exercises(),
        routines = routines(),
        routineExercises = routineExercises(),
        workouts = workouts(),
        workoutExercises = workoutExercises(),
        sets = sets(),
        bodyWeights = bodyWeights(),
        personalRecords = personalRecords(),
    )

    /**
     * Deletes everything and writes [data] in its place, all in one transaction: if any insert
     * fails, the old data is still there afterwards.
     */
    @Transaction
    open suspend fun replaceAll(data: BackupData) {
        // Children before parents. Deleting exercises last would also cascade, but being explicit
        // keeps this correct if a foreign key is ever changed.
        deletePersonalRecords()
        deleteSets()
        deleteWorkoutExercises()
        deleteWorkouts()
        deleteRoutineExercises()
        deleteRoutines()
        deleteBodyWeights()
        deleteExercises()

        // Parents before children, keeping the ids from the file.
        insertExercises(data.exercises)
        insertRoutines(data.routines)
        insertRoutineExercises(data.routineExercises)
        insertWorkouts(data.workouts)
        insertWorkoutExercises(data.workoutExercises)
        insertSets(data.sets)
        insertBodyWeights(data.bodyWeights)
        insertPersonalRecords(data.personalRecords)
    }

    @Query("DELETE FROM personal_record")
    protected abstract suspend fun deletePersonalRecords()

    @Query("DELETE FROM workout_set")
    protected abstract suspend fun deleteSets()

    @Query("DELETE FROM workout_exercise")
    protected abstract suspend fun deleteWorkoutExercises()

    @Query("DELETE FROM workout")
    protected abstract suspend fun deleteWorkouts()

    @Query("DELETE FROM routine_exercise")
    protected abstract suspend fun deleteRoutineExercises()

    @Query("DELETE FROM routine")
    protected abstract suspend fun deleteRoutines()

    @Query("DELETE FROM body_weight")
    protected abstract suspend fun deleteBodyWeights()

    @Query("DELETE FROM exercise")
    protected abstract suspend fun deleteExercises()

    @Insert
    protected abstract suspend fun insertExercises(rows: List<ExerciseEntity>)

    @Insert
    protected abstract suspend fun insertRoutines(rows: List<RoutineEntity>)

    @Insert
    protected abstract suspend fun insertRoutineExercises(rows: List<RoutineExerciseEntity>)

    @Insert
    protected abstract suspend fun insertWorkouts(rows: List<WorkoutEntity>)

    @Insert
    protected abstract suspend fun insertWorkoutExercises(rows: List<WorkoutExerciseEntity>)

    @Insert
    protected abstract suspend fun insertSets(rows: List<WorkoutSetEntity>)

    @Insert
    protected abstract suspend fun insertBodyWeights(rows: List<BodyWeightEntity>)

    @Insert
    protected abstract suspend fun insertPersonalRecords(rows: List<PersonalRecordEntity>)
}
