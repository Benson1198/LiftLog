package com.liftlog.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.liftlog.app.data.db.dao.BackupDao
import com.liftlog.app.data.db.dao.BodyWeightDao
import com.liftlog.app.data.db.dao.ExerciseDao
import com.liftlog.app.data.db.dao.PersonalRecordDao
import com.liftlog.app.data.db.dao.ProgressDao
import com.liftlog.app.data.db.dao.RoutineDao
import com.liftlog.app.data.db.dao.WorkoutDao
import com.liftlog.app.data.db.entity.BodyWeightEntity
import com.liftlog.app.data.db.entity.CustomMuscleGroupEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.RoutineEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        BodyWeightEntity::class,
        PersonalRecordEntity::class,
        CustomMuscleGroupEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class LiftLogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun routineDao(): RoutineDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun personalRecordDao(): PersonalRecordDao
    abstract fun progressDao(): ProgressDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val NAME = "liftlog.db"
    }
}
