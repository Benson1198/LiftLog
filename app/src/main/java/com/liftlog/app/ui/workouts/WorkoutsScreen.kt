package com.liftlog.app.ui.workouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.theme.Spacing

@Composable
fun WorkoutsScreen(
    onOpenExercises: () -> Unit,
    onOpenWorkout: (workoutId: Long) -> Unit,
    viewModel: WorkoutsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
        when (val state = uiState) {
            WorkoutsUiState.Loading -> Unit
            WorkoutsUiState.Idle -> EmptyState(
                icon = Icons.Outlined.FitnessCenter,
                title = stringResource(R.string.workouts_empty_title),
                body = stringResource(R.string.workouts_empty_body),
                modifier = Modifier.padding(padding),
            )
            is WorkoutsUiState.Active -> ActiveWorkoutSummary(
                state = state,
                onClick = { onOpenWorkout(state.workout.id) },
                modifier = Modifier.padding(padding),
            )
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
    Column(modifier = modifier.padding(Spacing.Medium)) {
        Card(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
        ) {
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
}
