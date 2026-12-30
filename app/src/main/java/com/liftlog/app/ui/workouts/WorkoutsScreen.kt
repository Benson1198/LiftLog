package com.liftlog.app.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import com.liftlog.app.ui.components.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.routines.RoutineEditorViewModel
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.theme.extendedColors
import java.time.LocalDate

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
    val homeStats by viewModel.homeStats.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }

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
            homeStats?.takeIf { it.last != null }?.let { stats ->
                item(key = "stats") { HomeStatsCard(stats) }
                if (!workoutInProgress) {
                    item(key = "repeat") {
                        RepeatLastCard(
                            last = stats.last!!,
                            today = today,
                            onClick = { viewModel.onRepeatLast(onStarted = onOpenWorkout) },
                        )
                    }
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

/** This week at a glance: workouts, sets and the weekly streak. */
@Composable
private fun HomeStatsCard(stats: HomeStats) {
    OutlinedSurfaceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.Medium, horizontal = Spacing.Small),
        ) {
            StatCell(
                value = stats.workoutsThisWeek.toString(),
                label = stringResource(R.string.home_workouts_this_week),
                modifier = Modifier.weight(1f),
            )
            StatCell(
                value = stats.setsThisWeek.toString(),
                label = stringResource(R.string.home_sets_this_week),
                modifier = Modifier.weight(1f),
            )
            StatCell(
                value = stats.weekStreak.toString(),
                label = stringResource(R.string.home_week_streak),
                modifier = Modifier.weight(1f),
                highlighted = stats.weekStreak > 0,
            )
        }
    }
}

@Composable
private fun StatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (highlighted) {
                // Decorative: the number and its label say it all.
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.extendedColors.personalRecord,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) MaterialTheme.extendedColors.personalRecord else MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** One tap to do the last workout again: same exercises and sets, nothing ticked. */
@Composable
private fun RepeatLastCard(
    last: WorkoutSummary,
    today: LocalDate,
    onClick: () -> Unit,
) {
    val name = last.name ?: stringResource(R.string.workout_default_name)
    OutlinedSurfaceCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.repeat_last_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.repeat_last_body, name, relativeDateText(last.date, today)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Filled.Replay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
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
