package com.liftlog.app.ui.workouts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.liftlog.app.ui.components.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.liftlog.app.R
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing
import java.time.LocalDate

@Composable
fun ExerciseCard(
    entry: WorkoutExercise,
    unit: WeightUnit,
    /** How this exercise went the last time, or null if never. */
    previous: PreviousPerformance?,
    today: LocalDate,
    records: Map<Long, List<PersonalRecord>>,
    isFinished: Boolean,
    setActions: SetActions,
    onAddSet: () -> Unit,
    onRemove: () -> Unit,
    onOpenExercise: () -> Unit,
) {
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClickLabel = stringResource(R.string.exercise_open_hint), onClick = onOpenExercise)
                        .heightIn(min = Spacing.MinTouchTarget)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
                ExerciseMenu(name = entry.exercise.name, onRemove = onRemove)
            }

            if (previous != null) {
                Text(
                    text = previousHintText(previous, entry.exercise.tracking, unit, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (entry.sets.isNotEmpty()) {
                SetHeaderRow(unit = unit, tracking = entry.exercise.tracking)
            }

            // Working sets are numbered 1, 2, 3...; warm-ups show "W" and do not take a number.
            var workingSetNumber = 0
            entry.sets.forEach { set ->
                if (!set.isWarmup) workingSetNumber++
                key(set.id) {
                    SetRow(
                        set = set,
                        number = workingSetNumber.coerceAtLeast(1),
                        unit = unit,
                        tracking = entry.exercise.tracking,
                        records = records[set.id].orEmpty(),
                        isFinished = isFinished,
                        actions = setActions,
                        // Empty fields show last time's value for the same working set as a hint.
                        previousSet = if (set.isWarmup) null else previous?.setFor(workingSetNumber - 1),
                    )
                }
            }

            OutlinedButton(
                onClick = onAddSet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.MinTouchTarget),
                shape = MaterialTheme.shapes.small,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    // Decorative: the button text names the action.
                    contentDescription = null,
                )
                Text(
                    text = stringResource(R.string.set_add),
                    modifier = Modifier.padding(start = Spacing.Small),
                )
            }
        }
    }
}

@Composable
private fun ExerciseMenu(
    name: String,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.exercise_more, name),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.exercise_remove), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    expanded = false
                    onRemove()
                },
            )
        }
    }
}
