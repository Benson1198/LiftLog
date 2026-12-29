package com.liftlog.app.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.TrackingType
import java.time.LocalDate

@Entity(
    tableName = "exercise",
    indices = [Index(value = ["name"]), Index(value = ["muscleGroup"])],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val isCustom: Boolean,
    @ColumnInfo(defaultValue = "WEIGHT_REPS") val tracking: TrackingType = TrackingType.WEIGHT_REPS,
)

/**
 * A muscle group the user added. It lists groups that have no exercise yet; a group that does have
 * exercises is also known from the exercises' own `muscleGroup` text (`custom:<name>`).
 */
@Entity(tableName = "custom_muscle_group")
data class CustomMuscleGroupEntity(
    @PrimaryKey val name: String,
)

@Entity(
    tableName = "routine",
)
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "routine_exercise",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["routineId"]), Index(value = ["exerciseId"])],
)
data class RoutineExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val position: Int,
    val targetSets: Int?,
)

@Entity(
    tableName = "workout",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["date"]), Index(value = ["routineId"])],
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val name: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val note: String?,
    val routineId: Long?,
)

@Entity(
    tableName = "workout_exercise",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workoutId"]), Index(value = ["exerciseId"])],
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val exerciseId: Long,
    val position: Int,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workoutExerciseId"])],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutExerciseId: Long,
    val position: Int,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean,
    val note: String?,
    val completedAt: Long?,
    /** Cardio: time, in seconds. */
    @ColumnInfo(defaultValue = "0") val durationSec: Int = 0,
    /** Cardio: distance, in meters. */
    @ColumnInfo(defaultValue = "0") val distanceM: Double = 0.0,
    /** Cardio: calories burned. */
    @ColumnInfo(defaultValue = "0") val calories: Int = 0,
)

@Entity(
    tableName = "body_weight",
    indices = [Index(value = ["date"], unique = true)],
)
data class BodyWeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val weightKg: Double,
)

@Entity(
    tableName = "personal_record",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = WorkoutSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["exerciseId", "type"]), Index(value = ["setId"])],
)
data class PersonalRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val type: PersonalRecordType,
    /** Weight (kg), estimated 1RM (kg) or reps, depending on [type]. */
    val value: Double,
    /** For REPS_AT_WEIGHT records, the weight the reps were done at. */
    val weightKg: Double?,
    val setId: Long,
    val achievedAt: Long,
)
