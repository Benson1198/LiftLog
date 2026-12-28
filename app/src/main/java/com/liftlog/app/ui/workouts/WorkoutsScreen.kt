package com.liftlog.app.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.routines.RoutineEditorViewModel
import com.liftlog.app.ui.theme.Spacing

/** Room left under the list so the last card is not hidden behind the floating button. */
private val FabClearance = 88.dp

@Composable
fun WorkoutsScreen(
    onOpenExercises: () -> Unit,
    onOpenWorkout: (workoutId: Long) -> Unit,
    onOpenRoutine: (routineId: Long) -> Unit,
    viewModel: WorkoutsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val routinesState by viewModel.routinesState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = stringResource(R.string.nav_workouts),
                actions = {
                    IconButton(onClick = onOpenExercises) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ListAlt,
                            contentDescription = stringResource(R.string.exercises_open),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            when (val state = uiState) {
                WorkoutsUiState.Loading -> Unit
                WorkoutsUiState.Idle -> StartFab(
                    label = stringResource(R.string.workouts_start),
                    onClick = { viewModel.onStartWorkout(onStarted = onOpenWorkout) },
                )
                is WorkoutsUiState.Active -> StartFab(
                    label = stringResource(R.string.workouts_resume),
                    onClick = { onOpenWorkout(state.workout.id) },
                )
            }
        },
    ) { padding ->
        val workoutInProgress = uiState is WorkoutsUiState.Active
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.Medium,
                top = Spacing.Medium,
                end = Spacing.Medium,
                bottom = Spacing.Medium + FabClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            (uiState as? WorkoutsUiState.Active)?.let { active ->
                item(key = "active") {
                    ActiveWorkoutSummary(
                        state = active,
                        onClick = { onOpenWorkout(active.workout.id) },
                    )
                }
            }
            item(key = "routines-header") {
                RoutinesHeader(onNewRoutine = { onOpenRoutine(RoutineEditorViewModel.NEW_ROUTINE_ID) })
            }
            when (val routines = routinesState) {
                RoutinesUiState.Loading -> Unit
                is RoutinesUiState.Content -> {
                    if (routines.routines.isEmpty()) {
                        item(key = "routines-empty") { RoutinesEmpty() }
                    } else {
                        if (workoutInProgress) {
                            item(key = "routines-blocked") {
                                Text(
                                    text = stringResource(R.string.routine_start_blocked),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(items = routines.routines, key = { "routine-${it.id}" }) { routine ->
                            RoutineCard(
                                routine = routine,
                                canStart = !workoutInProgress,
                                onEdit = { onOpenRoutine(routine.id) },
                                onStart = { viewModel.onStartRoutine(routine.id, onStarted = onOpenWorkout) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartFab(
    label: String,
    onClick: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = {
            // Decorative: the button text names the action.
            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
        },
        text = { Text(text = label) },
    )
}

@Composable
private fun ActiveWorkoutSummary(
    state: WorkoutsUiState.Active,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedSurfaceCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2),
        ) {
            Text(
                text = stringResource(R.string.workout_label_active).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = state.workout.name ?: stringResource(R.string.workout_default_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = pluralStringResource(
                    R.plurals.workouts_active_summary_exercises,
                    state.exerciseCount,
                    state.exerciseCount,
                ) + " · " + pluralStringResource(
                    R.plurals.workouts_active_summary_sets,
                    state.setCount,
                    state.setCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
