package com.liftlog.app.data.mapper

import com.liftlog.app.data.db.entity.BodyWeightEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity
import com.liftlog.app.data.db.relation.RoutineExerciseWithExercise
import com.liftlog.app.data.db.relation.RoutineWithExercises
import com.liftlog.app.data.db.relation.WorkoutExerciseWithDetails
import com.liftlog.app.data.db.relation.WorkoutSummaryRow
import com.liftlog.app.data.db.relation.WorkoutWithDetails
import com.liftlog.app.domain.model.BodyWeightEntry
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.Routine
import com.liftlog.app.domain.model.RoutineExercise
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.model.WorkoutSummary

fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    muscleGroup = muscleGroup,
    equipment = equipment,
    isCustom = isCustom,
    tracking = tracking,
)

fun Exercise.toEntity() = ExerciseEntity(
    id = id,
    name = name,
    muscleGroup = muscleGroup,
    equipment = equipment,
    isCustom = isCustom,
    tracking = tracking,
)

fun PersonalRecordEntity.toDomain() = PersonalRecord(
    id = id,
    exerciseId = exerciseId,
    type = type,
    value = value,
    weightKg = weightKg,
    setId = setId,
    achievedAt = achievedAt,
)

fun WorkoutSetEntity.toDomain() = WorkoutSet(
    id = id,
    position = position,
    weightKg = weightKg,
    reps = reps,
    isWarmup = isWarmup,
    note = note,
    completedAt = completedAt,
    durationSeconds = durationSec,
    distanceMeters = distanceM,
    calories = calories,
)

fun WorkoutExerciseWithDetails.toDomain() = WorkoutExercise(
    id = workoutExercise.id,
    exercise = exercise.toDomain(),
    position = workoutExercise.position,
    sets = sets.sortedBy { it.position }.map { it.toDomain() },
)

fun WorkoutWithDetails.toDomain() = Workout(
    id = workout.id,
    date = workout.date,
    name = workout.name,
    startedAt = workout.startedAt,
    endedAt = workout.endedAt,
    note = workout.note,
    routineId = workout.routineId,
    exercises = exercises.sortedBy { it.workoutExercise.position }.map { it.toDomain() },
)

fun RoutineExerciseWithExercise.toDomain() = RoutineExercise(
    id = routineExercise.id,
    exercise = exercise.toDomain(),
    position = routineExercise.position,
    targetSets = routineExercise.targetSets,
)

fun RoutineWithExercises.toDomain() = Routine(
    id = routine.id,
    name = routine.name,
    exercises = exercises.sortedBy { it.routineExercise.position }.map { it.toDomain() },
)

fun WorkoutSummaryRow.toDomain() = WorkoutSummary(
    id = id,
    date = date,
    name = name,
    startedAt = startedAt,
    endedAt = endedAt,
    exerciseCount = exerciseCount,
    setCount = setCount,
    volumeKg = volumeKg,
)

fun BodyWeightEntity.toDomain() = BodyWeightEntry(id = id, date = date, weightKg = weightKg)
