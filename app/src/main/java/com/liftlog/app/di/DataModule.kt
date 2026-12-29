package com.liftlog.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.liftlog.app.data.db.LiftLogDatabase
import com.liftlog.app.data.db.MIGRATION_1_2
import com.liftlog.app.data.db.MIGRATION_2_3
import com.liftlog.app.data.db.dao.BackupDao
import com.liftlog.app.data.db.dao.BodyWeightDao
import com.liftlog.app.data.db.dao.ExerciseDao
import com.liftlog.app.data.db.dao.PersonalRecordDao
import com.liftlog.app.data.db.dao.ProgressDao
import com.liftlog.app.data.db.dao.RoutineDao
import com.liftlog.app.data.db.dao.WorkoutDao
import com.liftlog.app.data.db.seed.ExerciseSeedCallback
import com.liftlog.app.data.prefs.DataStoreSettingsRepository
import com.liftlog.app.data.prefs.settingsDataStore
import com.liftlog.app.data.repository.BackupRepositoryImpl
import com.liftlog.app.data.repository.BodyWeightRepositoryImpl
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.data.repository.ExerciseRepositoryImpl
import com.liftlog.app.data.repository.PersonalRecordRepositoryImpl
import com.liftlog.app.data.repository.ProgressRepositoryImpl
import com.liftlog.app.data.repository.RoutineRepositoryImpl
import com.liftlog.app.data.repository.SystemClock
import com.liftlog.app.data.repository.WorkoutRepositoryImpl
import com.liftlog.app.domain.repository.BackupRepository
import com.liftlog.app.domain.repository.BodyWeightRepository
import com.liftlog.app.domain.repository.ExerciseRepository
import com.liftlog.app.domain.repository.PersonalRecordRepository
import com.liftlog.app.domain.repository.ProgressRepository
import com.liftlog.app.domain.repository.RoutineRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.settingsDataStore
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LiftLogDatabase =
        Room.databaseBuilder(context, LiftLogDatabase::class.java, LiftLogDatabase.NAME)
            .addCallback(ExerciseSeedCallback)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides fun provideExerciseDao(db: LiftLogDatabase): ExerciseDao = db.exerciseDao()

    @Provides fun provideWorkoutDao(db: LiftLogDatabase): WorkoutDao = db.workoutDao()

    @Provides fun provideRoutineDao(db: LiftLogDatabase): RoutineDao = db.routineDao()

    @Provides fun provideBodyWeightDao(db: LiftLogDatabase): BodyWeightDao = db.bodyWeightDao()

    @Provides fun providePersonalRecordDao(db: LiftLogDatabase): PersonalRecordDao = db.personalRecordDao()

    @Provides fun provideProgressDao(db: LiftLogDatabase): ProgressDao = db.progressDao()

    @Provides fun provideBackupDao(db: LiftLogDatabase): BackupDao = db.backupDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    abstract fun bindRoutineRepository(impl: RoutineRepositoryImpl): RoutineRepository

    @Binds
    abstract fun bindBodyWeightRepository(impl: BodyWeightRepositoryImpl): BodyWeightRepository

    @Binds
    abstract fun bindProgressRepository(impl: ProgressRepositoryImpl): ProgressRepository

    @Binds
    abstract fun bindPersonalRecordRepository(impl: PersonalRecordRepositoryImpl): PersonalRecordRepository

    @Binds
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds
    abstract fun bindClock(impl: SystemClock): Clock
}
