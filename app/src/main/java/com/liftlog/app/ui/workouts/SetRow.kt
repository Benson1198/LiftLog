package com.liftlog.app.ui.workouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.Pace
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.theme.extendedColors
import com.liftlog.app.ui.units.distanceLabelRes
import com.liftlog.app.ui.units.shortLabelRes
import kotlinx.coroutines.flow.drop

/** Everything a set row can ask the ViewModel to do. */
class SetActions(
    val onValuesChange: (setId: Long, weightText: String, repsText: String) -> Unit,
    val onCardioValuesChange: (setId: Long, minutesText: String, distanceText: String, caloriesText: String) -> Unit,
    val onToggleWarmup: (WorkoutSet) -> Unit,
    val onToggleCompleted: (WorkoutSet) -> Unit,
    val onDuplicate: (setId: Long) -> Unit,
    val onEditNote: (WorkoutSet) -> Unit,
    val onDelete: (setId: Long) -> Unit,
)

/** Width of the set-number cell, the done button and the more button. Also the 48dp touch target. */
private val CellSize: Dp = Spacing.MinTouchTarget
private val ColumnGap: Dp = 4.dp
private val FieldHeight: Dp = 56.dp

/**
 * Column captions above the set rows. Lines up with [SetRow]: SET, KG/LB, REPS for strength;
 * SET, MIN, KM/MI, KCAL for cardio; SET, MIN, SKIPS for jump rope.
 */
@Composable
fun SetHeaderRow(unit: WeightUnit, tracking: TrackingType) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ColumnGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderLabel(text = stringResource(R.string.set_header_set), modifier = Modifier.width(CellSize))
        if (tracking.tracksWeight) {
            HeaderLabel(text = stringResource(unit.shortLabelRes()), modifier = Modifier.weight(1f))
        }
        if (tracking.tracksTime) {
            HeaderLabel(text = stringResource(R.string.set_header_time), modifier = Modifier.weight(1f))
        }
        if (tracking.tracksDistance) {
            HeaderLabel(text = stringResource(unit.distanceLabelRes()), modifier = Modifier.weight(1f))
        }
        if (tracking.tracksCalories) {
            HeaderLabel(text = stringResource(R.string.set_header_calories), modifier = Modifier.weight(1f))
        }
        if (tracking.tracksReps) {
            val repsLabel = if (tracking == TrackingType.TIME_SKIPS) R.string.set_header_skips else R.string.set_header_reps
            HeaderLabel(text = stringResource(repsLabel), modifier = Modifier.weight(1f))
        }
        // Space for the done and more buttons.
        Box(modifier = Modifier.width(CellSize * 2 + ColumnGap))
    }
}

@Composable
private fun HeaderLabel(text: String, modifier: Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

/**
 * One set: number or warm-up marker, weight, reps, done toggle and a menu.
 * [number] is the working-set number (warm-ups show "W" instead).
 * Typed text lives in this row's own field state and is saved on every change.
 */
@Composable
fun SetRow(
    set: WorkoutSet,
    number: Int,
    unit: WeightUnit,
    tracking: TrackingType,
    records: List<PersonalRecord>,
    isFinished: Boolean,
    actions: SetActions,
    previousSet: WorkoutSet? = null,
) {
    val weightState = rememberTextFieldState(
        NumberText.weightFieldText(UnitConverter.fromKg(set.weightKg, unit)),
    )
    val repsState = rememberTextFieldState(NumberText.repsFieldText(set.reps))
    val minutesState = rememberTextFieldState(NumberText.minutesFieldText(set.durationSeconds))
    val distanceState = rememberTextFieldState(NumberText.distanceFieldText(set.distanceMeters, unit))
    val caloriesState = rememberTextFieldState(NumberText.repsFieldText(set.calories))
    val hints = rememberFieldHints(previousSet, unit)

    val onValuesChange by rememberUpdatedState(actions.onValuesChange)
    val onCardioValuesChange by rememberUpdatedState(actions.onCardioValuesChange)
    LaunchedEffect(set.id, tracking) {
        snapshotFlow {
            listOf(
                weightState.text.toString(),
                repsState.text.toString(),
                minutesState.text.toString(),
                distanceState.text.toString(),
                caloriesState.text.toString(),
            )
        }
            .drop(1) // The initial text is what is already stored.
            .collect { (weight, reps, minutes, distance, calories) ->
                // Only the fields this exercise shows are saved; the others stay as stored.
                if (tracking.tracksWeight || tracking.tracksReps) onValuesChange(set.id, weight, reps)
                if (tracking.tracksTime || tracking.tracksDistance || tracking.tracksCalories) {
                    onCardioValuesChange(set.id, minutes, distance, calories)
                }
            }
    }

    val extended = MaterialTheme.extendedColors
    val fieldContainer = if (set.isWarmup) extended.warmupContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val fieldContent = if (set.isWarmup) extended.warmup else MaterialTheme.colorScheme.onSurface

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ColumnGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SetLabel(
                isWarmup = set.isWarmup,
                number = number,
                onClick = { actions.onToggleWarmup(set) },
            )
            // Three fields (time, distance, calories) are narrower, so they use a slightly smaller number size.
            val compact = tracking == TrackingType.CARDIO
            if (tracking.tracksWeight) {
                NumberField(
                    state = weightState,
                    keyboardType = KeyboardType.Decimal,
                    containerColor = fieldContainer,
                    contentColor = fieldContent,
                    compact = compact,
                    description = stringResource(R.string.set_weight_cd, stringResource(unit.shortLabelRes()), number),
                    placeholder = hints.weight,
                    modifier = Modifier.weight(1f),
                )
            }
            if (tracking.tracksTime) {
                NumberField(
                    state = minutesState,
                    keyboardType = KeyboardType.Decimal,
                    containerColor = fieldContainer,
                    contentColor = fieldContent,
                    compact = compact,
                    description = stringResource(R.string.set_time_cd, number),
                    placeholder = hints.minutes,
                    modifier = Modifier.weight(1f),
                )
            }
            if (tracking.tracksDistance) {
                NumberField(
                    state = distanceState,
                    keyboardType = KeyboardType.Decimal,
                    containerColor = fieldContainer,
                    contentColor = fieldContent,
                    compact = compact,
                    description = stringResource(R.string.set_distance_cd, stringResource(unit.distanceLabelRes()), number),
                    placeholder = hints.distance,
                    modifier = Modifier.weight(1f),
                )
            }
            if (tracking.tracksCalories) {
                NumberField(
                    state = caloriesState,
                    keyboardType = KeyboardType.Number,
                    containerColor = fieldContainer,
                    contentColor = fieldContent,
                    compact = compact,
                    description = stringResource(R.string.set_calories_cd, number),
                    placeholder = hints.calories,
                    modifier = Modifier.weight(1f),
                )
            }
            if (tracking.tracksReps) {
                NumberField(
                    state = repsState,
                    keyboardType = KeyboardType.Number,
                    containerColor = fieldContainer,
                    contentColor = fieldContent,
                    compact = compact,
                    description = stringResource(
                        if (tracking == TrackingType.TIME_SKIPS) R.string.set_skips_cd else R.string.set_reps_cd,
                        number,
                    ),
                    placeholder = hints.reps,
                    modifier = Modifier.weight(1f),
                )
            }
            DoneButton(
                completed = set.isCompleted,
                number = number,
                onToggle = { actions.onToggleCompleted(set) },
            )
            SetMenu(
                number = number,
                onDuplicate = { actions.onDuplicate(set.id) },
                onEditNote = { actions.onEditNote(set) },
                onDelete = { actions.onDelete(set.id) },
            )
        }
        if (tracking == TrackingType.CARDIO) {
            Pace.secondsPerKm(set.durationSeconds, set.distanceMeters)?.let { secondsPerKm ->
                Text(
                    text = stringResource(
                        R.string.set_pace,
                        stringResource(R.string.pace_value, Pace.format(Pace.perUnit(secondsPerKm, unit)), stringResource(unit.distanceLabelRes())),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = CellSize + ColumnGap, top = 2.dp),
                )
            }
        }
        if (records.isNotEmpty()) {
            RecordBadge(records = records, number = number, unit = unit, isFinished = isFinished)
        }
        set.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = CellSize + ColumnGap, top = 2.dp),
            )
        }
    }
}

/** What an empty field shows: last time's value for the same set, or "0" when there is none. */
private class FieldHints(
    val weight: String,
    val reps: String,
    val minutes: String,
    val distance: String,
    val calories: String,
)

@Composable
private fun rememberFieldHints(previous: WorkoutSet?, unit: WeightUnit): FieldHints {
    val zero = stringResource(R.string.set_weight_placeholder)
    return remember(previous, unit, zero) {
        fun orZero(text: String) = text.ifEmpty { zero }
        FieldHints(
            weight = orZero(previous?.let { NumberText.weightFieldText(UnitConverter.fromKg(it.weightKg, unit)) }.orEmpty()),
            reps = orZero(previous?.let { NumberText.repsFieldText(it.reps) }.orEmpty()),
            minutes = orZero(previous?.let { NumberText.minutesFieldText(it.durationSeconds) }.orEmpty()),
            distance = orZero(previous?.let { NumberText.distanceFieldText(it.distanceMeters, unit) }.orEmpty()),
            calories = orZero(previous?.let { NumberText.repsFieldText(it.calories) }.orEmpty()),
        )
    }
}

/** Amber "NEW PR" chip (just "PR" once the workout is finished) and what the records were. */
@Composable
private fun RecordBadge(
    records: List<PersonalRecord>,
    number: Int,
    unit: WeightUnit,
    isFinished: Boolean,
) {
    val extended = MaterialTheme.extendedColors
    val unitLabel = stringResource(unit.shortLabelRes())
    val separator = stringResource(R.string.pr_separator)
    // joinToString's lambda is not inline, so the composable text lookups happen in a plain loop.
    val parts = mutableListOf<String>()
    for (record in records.sortedBy { it.type.ordinal }) {
        parts += recordText(record, unit, unitLabel)
    }
    val summary = parts.joinToString(separator)
    val description = stringResource(R.string.pr_summary_cd, number, summary)
    Row(
        modifier = Modifier
            .padding(start = CellSize + ColumnGap, top = 2.dp, bottom = 2.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(if (isFinished) R.string.pr_chip else R.string.pr_chip_new),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = extended.personalRecord,
            modifier = Modifier
                .background(extended.personalRecordContainer, MaterialTheme.shapes.small)
                .border(BorderStroke(1.dp, extended.personalRecord), MaterialTheme.shapes.small)
                .padding(horizontal = Spacing.Small, vertical = 2.dp),
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

@Composable
private fun recordText(record: PersonalRecord, unit: WeightUnit, unitLabel: String): String {
    @Composable
    fun weight(kg: Double) = stringResource(
        R.string.value_with_unit,
        NumberText.formatWeight(UnitConverter.fromKg(kg, unit)),
        unitLabel,
    )
    return when (record.type) {
        PersonalRecordType.WEIGHT -> stringResource(R.string.pr_type_weight)
        PersonalRecordType.ESTIMATED_ONE_REP_MAX -> stringResource(R.string.pr_type_one_rep_max, weight(record.value))
        PersonalRecordType.REPS_AT_WEIGHT ->
            stringResource(R.string.pr_type_reps_at_weight, weight(record.weightKg ?: 0.0))
    }
}

@Composable
private fun SetLabel(
    isWarmup: Boolean,
    number: Int,
    onClick: () -> Unit,
) {
    val description = if (isWarmup) {
        stringResource(R.string.set_label_warmup_cd)
    } else {
        stringResource(R.string.set_label_working_cd, number)
    }
    Box(
        modifier = Modifier
            .size(CellSize)
            .clip(CircleShape)
            .clickable(onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isWarmup) stringResource(R.string.set_warmup_short) else number.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isWarmup) MaterialTheme.extendedColors.warmup else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun NumberField(
    state: TextFieldState,
    keyboardType: KeyboardType,
    containerColor: Color,
    contentColor: Color,
    description: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val textStyle = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
        color = contentColor,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    BasicTextField(
        state = state,
        modifier = modifier
            .height(FieldHeight)
            .semantics { contentDescription = description },
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Next),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(contentColor),
        decorator = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(containerColor, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center,
            ) {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = contentColor.copy(alpha = PLACEHOLDER_ALPHA),
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun DoneButton(
    completed: Boolean,
    number: Int,
    onToggle: () -> Unit,
) {
    val success = MaterialTheme.extendedColors.success
    val outline = MaterialTheme.colorScheme.outline
    val description = if (completed) {
        stringResource(R.string.set_mark_not_done_cd, number)
    } else {
        stringResource(R.string.set_mark_done_cd, number)
    }
    val haptics = LocalHapticFeedback.current
    // The colors fade between the two states; the unfilled fill is the same green fully transparent so no grey shows mid-fade.
    val fill by animateColorAsState(if (completed) success else success.copy(alpha = 0f), tween(DONE_FADE_MILLIS), label = "doneFill")
    val border by animateColorAsState(if (completed) success else outline, tween(DONE_FADE_MILLIS), label = "doneBorder")
    val tick by animateColorAsState(
        if (completed) MaterialTheme.extendedColors.onSuccess else outline,
        tween(DONE_FADE_MILLIS),
        label = "doneTick",
    )
    // A small bounce when a set is ticked; nothing on first display or when un-ticking.
    val scale = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(completed) {
        if (!shown) {
            shown = true
            return@LaunchedEffect
        }
        if (completed) {
            scale.snapTo(DONE_BOUNCE_START)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    Box(
        modifier = Modifier
            .size(CellSize)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(CircleShape)
            .background(fill)
            .border(border = BorderStroke(width = 1.dp, color = border), shape = CircleShape)
            .toggleable(
                value = completed,
                role = Role.Checkbox,
                onValueChange = { nowDone ->
                    haptics.performHapticFeedback(if (nowDone) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    onToggle()
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            // The button carries the description above.
            contentDescription = null,
            tint = tick,
        )
    }
}

private const val DONE_FADE_MILLIS = 160
private const val DONE_BOUNCE_START = 0.82f

@Composable
private fun SetMenu(
    number: Int,
    onDuplicate: () -> Unit,
    onEditNote: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(CellSize)) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.set_more_cd, number),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.set_duplicate)) },
                onClick = {
                    expanded = false
                    onDuplicate()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.set_note_action)) },
                onClick = {
                    expanded = false
                    onEditNote()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.set_delete), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

private const val PLACEHOLDER_ALPHA = 0.4f
