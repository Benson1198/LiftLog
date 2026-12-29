package com.liftlog.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.liftlog.app.R
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.units.shortLabelRes
import com.liftlog.app.ui.workouts.durationMinutes
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToLong

/**
 * One finished workout. Tap to open it; the three-dots menu offers Open, Copy workout (to another
 * date), Save as routine and Delete. The duration is shown only when [showDuration] is on.
 */
@Composable
fun WorkoutSummaryCard(
    modifier: Modifier = Modifier,
    summary: WorkoutSummary,
    unit: WeightUnit,
    showDate: Boolean,
    showDuration: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onSaveAsRoutine: () -> Unit,
    onDelete: () -> Unit,
) {
    val name = summary.name ?: stringResource(R.string.workout_default_name)
    OutlinedSurfaceCard(modifier = modifier, onClick = onOpen) {
        Row(
            modifier = Modifier.padding(start = Spacing.Medium, top = Spacing.Small, bottom = Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = Spacing.Small),
                verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (showDate) {
                    Text(
                        text = summary.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = summaryLine(summary, unit, showDuration),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SummaryMenu(
                name = name,
                canSaveAsRoutine = summary.exerciseCount > 0,
                onOpen = onOpen,
                onCopy = onCopy,
                onSaveAsRoutine = onSaveAsRoutine,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun SummaryMenu(
    name: String,
    canSaveAsRoutine: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onSaveAsRoutine: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.history_card_more, name),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.history_open)) },
                onClick = {
                    expanded = false
                    onOpen()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.history_copy_workout)) },
                onClick = {
                    expanded = false
                    onCopy()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_save_as_routine)) },
                enabled = canSaveAsRoutine,
                onClick = {
                    expanded = false
                    onSaveAsRoutine()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_delete), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

/** "5 exercises · 12 sets · 4,250 kg · 52 min". Volume is left out when zero; duration when zero or switched off. */
@Composable
private fun summaryLine(summary: WorkoutSummary, unit: WeightUnit, showDuration: Boolean): String {
    val parts = mutableListOf(
        pluralStringResource(R.plurals.workouts_active_summary_exercises, summary.exerciseCount, summary.exerciseCount),
        pluralStringResource(R.plurals.workouts_active_summary_sets, summary.setCount, summary.setCount),
    )
    if (summary.volumeKg > 0.0) {
        val volume = UnitConverter.fromKg(summary.volumeKg, unit).roundToLong()
        parts += stringResource(
            R.string.value_with_unit,
            NumberFormat.getIntegerInstance().format(volume),
            stringResource(unit.shortLabelRes()),
        )
    }
    val minutes = if (showDuration) durationMinutes(summary.durationMillis) else 0L
    if (minutes > 0) {
        parts += if (minutes >= MINUTES_PER_HOUR) {
            stringResource(R.string.history_duration_hours_minutes, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
        } else {
            stringResource(R.string.history_duration_minutes, minutes)
        }
    }
    return parts.joinToString(separator = " · ")
}

private const val MINUTES_PER_HOUR = 60L
