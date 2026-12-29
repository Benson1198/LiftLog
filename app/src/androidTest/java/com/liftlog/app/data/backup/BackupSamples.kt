package com.liftlog.app.data.backup

import com.liftlog.app.data.db.entity.BodyWeightEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.RoutineEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.TrackingType
import java.time.LocalDate

/**
 * A small data set that uses every table, both null and non-null optional values, a workout in
 * progress, and text that needs JSON escaping.
 */
fun sampleBackupData() = BackupData(
    exercises = listOf(
        ExerciseEntity(1, "Bench", MuscleGroup.CHEST, Equipment.BARBELL, isCustom = false),
        ExerciseEntity(2, "Custom \"row\" ünïcode \\ /", MuscleGroup.BACK, Equipment.DUMBBELL, isCustom = true),
        ExerciseEntity(3, "Treadmill", MuscleGroup.CARDIO, Equipment.MACHINE, isCustom = false, tracking = TrackingType.CARDIO),
        ExerciseEntity(4, "Jump Rope", MuscleGroup.CARDIO, Equipment.OTHER, isCustom = false, tracking = TrackingType.TIME_SKIPS),
    ),
    routines = listOf(RoutineEntity(1, "Push")),
    routineExercises = listOf(
        RoutineExerciseEntity(1, routineId = 1, exerciseId = 1, position = 0, targetSets = 3),
        RoutineExerciseEntity(2, routineId = 1, exerciseId = 2, position = 1, targetSets = null),
    ),
    workouts = listOf(
        WorkoutEntity(
            id = 1,
            date = LocalDate.of(2026, 12, 20),
            name = "Push day",
            startedAt = 1_000L,
            endedAt = 5_000L,
            note = "felt good\nsecond line",
            routineId = 1,
        ),
        WorkoutEntity(
            id = 2,
            date = LocalDate.of(2026, 12, 28),
            name = null,
            startedAt = 9_000L,
            endedAt = null,
            note = null,
            routineId = null,
        ),
    ),
    workoutExercises = listOf(
        WorkoutExerciseEntity(1, workoutId = 1, exerciseId = 1, position = 0),
        WorkoutExerciseEntity(2, workoutId = 2, exerciseId = 2, position = 0),
        WorkoutExerciseEntity(3, workoutId = 1, exerciseId = 3, position = 1),
    ),
    sets = listOf(
        WorkoutSetEntity(1, 1, 0, 80.0, 8, isWarmup = false, note = "note", completedAt = 3_000L),
        WorkoutSetEntity(2, 1, 1, 82.5, 5, isWarmup = true, note = null, completedAt = null),
        WorkoutSetEntity(3, 2, 0, 0.0, 0, isWarmup = false, note = null, completedAt = null),
        WorkoutSetEntity(
            4, 3, 0, 0.0, 0, isWarmup = false, note = null, completedAt = 4_000L,
            durationSec = 1_800, distanceM = 5_200.5, calories = 320,
        ),
    ),
    bodyWeights = listOf(
        BodyWeightEntity(1, LocalDate.of(2026, 12, 1), 80.5),
        BodyWeightEntity(2, LocalDate.of(2026, 12, 15), 79.9),
    ),
    personalRecords = listOf(
        PersonalRecordEntity(1, 1, PersonalRecordType.WEIGHT, 80.0, null, setId = 1, achievedAt = 3_000L),
        PersonalRecordEntity(2, 1, PersonalRecordType.REPS_AT_WEIGHT, 8.0, 80.0, setId = 1, achievedAt = 3_000L),
    ),
)
