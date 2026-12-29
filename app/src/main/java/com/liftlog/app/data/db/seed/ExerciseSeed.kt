package com.liftlog.app.data.db.seed

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Equipment.BAND
import com.liftlog.app.domain.model.Equipment.BARBELL
import com.liftlog.app.domain.model.Equipment.BODYWEIGHT
import com.liftlog.app.domain.model.Equipment.CABLE
import com.liftlog.app.domain.model.Equipment.DUMBBELL
import com.liftlog.app.domain.model.Equipment.KETTLEBELL
import com.liftlog.app.domain.model.Equipment.MACHINE
import com.liftlog.app.domain.model.Equipment.OTHER
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroup.Companion.ABS
import com.liftlog.app.domain.model.MuscleGroup.Companion.BACK
import com.liftlog.app.domain.model.MuscleGroup.Companion.BICEPS
import com.liftlog.app.domain.model.MuscleGroup.Companion.CALVES
import com.liftlog.app.domain.model.MuscleGroup.Companion.CARDIO
import com.liftlog.app.domain.model.MuscleGroup.Companion.CHEST
import com.liftlog.app.domain.model.MuscleGroup.Companion.FOREARMS
import com.liftlog.app.domain.model.MuscleGroup.Companion.FULL_BODY
import com.liftlog.app.domain.model.MuscleGroup.Companion.GLUTES
import com.liftlog.app.domain.model.MuscleGroup.Companion.HAMSTRINGS
import com.liftlog.app.domain.model.MuscleGroup.Companion.QUADS
import com.liftlog.app.domain.model.MuscleGroup.Companion.SHOULDERS
import com.liftlog.app.domain.model.MuscleGroup.Companion.TRICEPS
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.TrackingType.CARDIO as CARDIO_TRACKING
import com.liftlog.app.domain.model.TrackingType.TIME_SKIPS

data class SeedExercise(
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment,
    val tracking: TrackingType = TrackingType.WEIGHT_REPS,
)

/**
 * Preloaded exercise library. These are data rows (like names in a contacts database),
 * not UI strings; muscle group and equipment labels shown in the UI come from strings.xml.
 * Names must be unique (checked by a unit test).
 */
object ExerciseSeed {
    val all: List<SeedExercise> = listOf(
        // Chest
        SeedExercise("Barbell Bench Press", CHEST, BARBELL),
        SeedExercise("Incline Barbell Bench Press", CHEST, BARBELL),
        SeedExercise("Decline Barbell Bench Press", CHEST, BARBELL),
        SeedExercise("Dumbbell Bench Press", CHEST, DUMBBELL),
        SeedExercise("Incline Dumbbell Bench Press", CHEST, DUMBBELL),
        SeedExercise("Dumbbell Fly", CHEST, DUMBBELL),
        SeedExercise("Cable Crossover", CHEST, CABLE),
        SeedExercise("Chest Press Machine", CHEST, MACHINE),
        SeedExercise("Pec Deck", CHEST, MACHINE),
        SeedExercise("Push-Up", CHEST, BODYWEIGHT),
        SeedExercise("Chest Dip", CHEST, BODYWEIGHT),

        // Back
        SeedExercise("Deadlift", BACK, BARBELL),
        SeedExercise("Rack Pull", BACK, BARBELL),
        SeedExercise("Barbell Row", BACK, BARBELL),
        SeedExercise("T-Bar Row", BACK, BARBELL),
        SeedExercise("Dumbbell Row", BACK, DUMBBELL),
        SeedExercise("Pull-Up", BACK, BODYWEIGHT),
        SeedExercise("Chin-Up", BACK, BODYWEIGHT),
        SeedExercise("Lat Pulldown", BACK, CABLE),
        SeedExercise("Seated Cable Row", BACK, CABLE),
        SeedExercise("Straight-Arm Pulldown", BACK, CABLE),
        SeedExercise("Machine Row", BACK, MACHINE),
        SeedExercise("Hyperextension", BACK, BODYWEIGHT),

        // Shoulders
        SeedExercise("Overhead Press", SHOULDERS, BARBELL),
        SeedExercise("Seated Dumbbell Press", SHOULDERS, DUMBBELL),
        SeedExercise("Arnold Press", SHOULDERS, DUMBBELL),
        SeedExercise("Dumbbell Lateral Raise", SHOULDERS, DUMBBELL),
        SeedExercise("Cable Lateral Raise", SHOULDERS, CABLE),
        SeedExercise("Dumbbell Front Raise", SHOULDERS, DUMBBELL),
        SeedExercise("Rear Delt Fly", SHOULDERS, DUMBBELL),
        SeedExercise("Face Pull", SHOULDERS, CABLE),
        SeedExercise("Upright Row", SHOULDERS, BARBELL),
        SeedExercise("Shoulder Press Machine", SHOULDERS, MACHINE),
        SeedExercise("Barbell Shrug", SHOULDERS, BARBELL),
        SeedExercise("Dumbbell Shrug", SHOULDERS, DUMBBELL),

        // Biceps
        SeedExercise("Barbell Curl", BICEPS, BARBELL),
        SeedExercise("EZ-Bar Curl", BICEPS, BARBELL),
        SeedExercise("Dumbbell Curl", BICEPS, DUMBBELL),
        SeedExercise("Hammer Curl", BICEPS, DUMBBELL),
        SeedExercise("Incline Dumbbell Curl", BICEPS, DUMBBELL),
        SeedExercise("Concentration Curl", BICEPS, DUMBBELL),
        SeedExercise("Cable Curl", BICEPS, CABLE),
        SeedExercise("Preacher Curl Machine", BICEPS, MACHINE),

        // Triceps
        SeedExercise("Close-Grip Bench Press", TRICEPS, BARBELL),
        SeedExercise("Skull Crusher", TRICEPS, BARBELL),
        SeedExercise("Triceps Pushdown", TRICEPS, CABLE),
        SeedExercise("Cable Overhead Triceps Extension", TRICEPS, CABLE),
        SeedExercise("Dumbbell Overhead Triceps Extension", TRICEPS, DUMBBELL),
        SeedExercise("Triceps Kickback", TRICEPS, DUMBBELL),
        SeedExercise("Triceps Dip", TRICEPS, BODYWEIGHT),
        SeedExercise("Bench Dip", TRICEPS, BODYWEIGHT),

        // Forearms
        SeedExercise("Wrist Curl", FOREARMS, BARBELL),
        SeedExercise("Reverse Wrist Curl", FOREARMS, BARBELL),
        SeedExercise("Reverse Curl", FOREARMS, BARBELL),
        SeedExercise("Farmer's Walk", FOREARMS, DUMBBELL),

        // Quads
        SeedExercise("Barbell Back Squat", QUADS, BARBELL),
        SeedExercise("Front Squat", QUADS, BARBELL),
        SeedExercise("Barbell Lunge", QUADS, BARBELL),
        SeedExercise("Goblet Squat", QUADS, DUMBBELL),
        SeedExercise("Bulgarian Split Squat", QUADS, DUMBBELL),
        SeedExercise("Walking Lunge", QUADS, DUMBBELL),
        SeedExercise("Dumbbell Step-Up", QUADS, DUMBBELL),
        SeedExercise("Leg Press", QUADS, MACHINE),
        SeedExercise("Leg Extension", QUADS, MACHINE),
        SeedExercise("Hack Squat", QUADS, MACHINE),
        SeedExercise("Smith Machine Squat", QUADS, MACHINE),
        SeedExercise("Bodyweight Squat", QUADS, BODYWEIGHT),

        // Hamstrings
        SeedExercise("Romanian Deadlift", HAMSTRINGS, BARBELL),
        SeedExercise("Stiff-Leg Deadlift", HAMSTRINGS, BARBELL),
        SeedExercise("Good Morning", HAMSTRINGS, BARBELL),
        SeedExercise("Dumbbell Romanian Deadlift", HAMSTRINGS, DUMBBELL),
        SeedExercise("Lying Leg Curl", HAMSTRINGS, MACHINE),
        SeedExercise("Seated Leg Curl", HAMSTRINGS, MACHINE),
        SeedExercise("Nordic Curl", HAMSTRINGS, BODYWEIGHT),

        // Glutes
        SeedExercise("Barbell Hip Thrust", GLUTES, BARBELL),
        SeedExercise("Sumo Deadlift", GLUTES, BARBELL),
        SeedExercise("Glute Bridge", GLUTES, BODYWEIGHT),
        SeedExercise("Cable Kickback", GLUTES, CABLE),
        SeedExercise("Hip Abduction Machine", GLUTES, MACHINE),
        SeedExercise("Kettlebell Swing", GLUTES, KETTLEBELL),

        // Calves
        SeedExercise("Standing Calf Raise", CALVES, MACHINE),
        SeedExercise("Seated Calf Raise", CALVES, MACHINE),
        SeedExercise("Leg Press Calf Raise", CALVES, MACHINE),
        SeedExercise("Bodyweight Calf Raise", CALVES, BODYWEIGHT),

        // Abs
        SeedExercise("Plank", ABS, BODYWEIGHT),
        SeedExercise("Side Plank", ABS, BODYWEIGHT),
        SeedExercise("Crunch", ABS, BODYWEIGHT),
        SeedExercise("Sit-Up", ABS, BODYWEIGHT),
        SeedExercise("Bicycle Crunch", ABS, BODYWEIGHT),
        SeedExercise("Russian Twist", ABS, BODYWEIGHT),
        SeedExercise("Hanging Leg Raise", ABS, BODYWEIGHT),
        SeedExercise("Cable Crunch", ABS, CABLE),
        SeedExercise("Ab Wheel Rollout", ABS, OTHER),

        // Full body
        SeedExercise("Power Clean", FULL_BODY, BARBELL),
        SeedExercise("Barbell Thruster", FULL_BODY, BARBELL),
        SeedExercise("Kettlebell Clean and Press", FULL_BODY, KETTLEBELL),
        SeedExercise("Burpee", FULL_BODY, BODYWEIGHT),
        SeedExercise("Resistance Band Pull-Apart", SHOULDERS, BAND),

        // Cardio
        // Logged with time, distance and calories (jump rope: time and skips) instead of weight and reps.
        // MIGRATION_2_3 sets the same types for databases created before cardio tracking existed.
        SeedExercise("Treadmill Run", CARDIO, MACHINE, CARDIO_TRACKING),
        SeedExercise("Stationary Bike", CARDIO, MACHINE, CARDIO_TRACKING),
        SeedExercise("Rowing Machine", CARDIO, MACHINE, CARDIO_TRACKING),
        SeedExercise("Elliptical", CARDIO, MACHINE, CARDIO_TRACKING),
        SeedExercise("Jump Rope", CARDIO, OTHER, TIME_SKIPS),
    )
}
