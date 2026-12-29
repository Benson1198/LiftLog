package com.liftlog.app.ui.exercises

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.TrackingType

/** String resource of a built-in group's name; null for a group the user added. The domain layer stays free of Android resources. */
@StringRes
private fun MuscleGroup.builtInLabelRes(): Int? = when (this) {
    MuscleGroup.CHEST -> R.string.muscle_chest
    MuscleGroup.BACK -> R.string.muscle_back
    MuscleGroup.SHOULDERS -> R.string.muscle_shoulders
    MuscleGroup.BICEPS -> R.string.muscle_biceps
    MuscleGroup.TRICEPS -> R.string.muscle_triceps
    MuscleGroup.FOREARMS -> R.string.muscle_forearms
    MuscleGroup.QUADS -> R.string.muscle_quads
    MuscleGroup.HAMSTRINGS -> R.string.muscle_hamstrings
    MuscleGroup.GLUTES -> R.string.muscle_glutes
    MuscleGroup.CALVES -> R.string.muscle_calves
    MuscleGroup.ABS -> R.string.muscle_abs
    MuscleGroup.FULL_BODY -> R.string.muscle_full_body
    MuscleGroup.CARDIO -> R.string.muscle_cardio
    else -> null
}

/** The name to show for a muscle group: the typed name for a user group, the translated name for a built-in one. */
@Composable
fun MuscleGroup.label(): String {
    customName?.let { return it }
    val res = builtInLabelRes() ?: return key
    return stringResource(res)
}

/** Names of the built-in groups, so a user group cannot be given the same name as one of them. */
@Composable
fun builtInMuscleGroupLabels(): List<String> = MuscleGroup.entries.map { it.label() }

/** What the exercise logs per set, as shown in the exercise editor. */
@StringRes
fun TrackingType.labelRes(): Int = when (this) {
    TrackingType.WEIGHT_REPS -> R.string.tracking_weight_reps
    TrackingType.CARDIO -> R.string.tracking_cardio
    TrackingType.TIME_SKIPS -> R.string.tracking_time_skips
}

@StringRes
fun Equipment.labelRes(): Int = when (this) {
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
    Equipment.KETTLEBELL -> R.string.equipment_kettlebell
    Equipment.BAND -> R.string.equipment_band
    Equipment.OTHER -> R.string.equipment_other
}
