package com.liftlog.app.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import com.liftlog.app.ui.components.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.liftlog.app.R
import com.liftlog.app.domain.model.Routine
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing

/** "ROUTINES" label with a "New routine" button. */
@Composable
fun RoutinesHeader(
    onNewRoutine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.routines_title).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onNewRoutine) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
            Text(
                text = stringResource(R.string.routines_new),
                modifier = Modifier.padding(start = Spacing.Small),
            )
        }
    }
}

@Composable
fun RoutinesEmpty(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.Small),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2),
    ) {
        Text(
            text = stringResource(R.string.routines_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.routines_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A routine: tap the card to edit it, tap Start to begin a workout from it. */
@Composable
fun RoutineCard(
    routine: Routine,
    canStart: Boolean,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedSurfaceCard(modifier = modifier, onClick = onEdit) {
        Row(
            modifier = Modifier
                .padding(start = Spacing.Medium, top = Spacing.Small, end = Spacing.Small, bottom = Spacing.Small)
                .heightIn(min = Spacing.MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = routineSummary(routine),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = routine.exercises.joinToString(", ") { it.exercise.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Several Start buttons are on screen, so screen readers need to hear which routine.
            val startDescription = stringResource(R.string.routine_start_cd, routine.name)
            FilledTonalButton(
                onClick = onStart,
                enabled = canStart,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.semantics { contentDescription = startDescription },
            ) {
                Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                Text(
                    text = stringResource(R.string.routine_start),
                    modifier = Modifier.padding(start = Spacing.Small / 2),
                )
            }
        }
    }
}

/** "3 exercises · 9 sets"; the sets part is left out when no exercise has a target. */
@Composable
private fun routineSummary(routine: Routine): String {
    val exercises = pluralStringResource(
        R.plurals.workouts_active_summary_exercises,
        routine.exercises.size,
        routine.exercises.size,
    )
    val sets = routine.targetSetCount
    return if (sets > 0) {
        exercises + " · " + pluralStringResource(R.plurals.workouts_active_summary_sets, sets, sets)
    } else {
        exercises
    }
}
