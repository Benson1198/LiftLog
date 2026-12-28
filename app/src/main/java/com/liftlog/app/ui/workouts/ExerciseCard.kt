package com.liftlog.app.ui.workouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.ui.theme.Spacing

/** An outlined card with the shared look of the workout screens: charcoal fill, thin border, rounded corners. */
@Composable
fun OutlinedSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
    ) {
        content()
    }
}

@Composable
fun ExerciseCard(
    entry: WorkoutExercise,
    unit: WeightUnit,
    setActions: SetActions,
    onAddSet: () -> Unit,
    onRemove: () -> Unit,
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
                    modifier = Modifier.weight(1f),
                )
                ExerciseMenu(name = entry.exercise.name, onRemove = onRemove)
            }

            if (entry.sets.isNotEmpty()) {
                SetHeaderRow(unit = unit)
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
                        actions = setActions,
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
