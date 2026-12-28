package com.liftlog.app.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun HistoryScreen(
    onOpenWorkout: (workoutId: Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingDelete by viewModel.pendingDelete.collectAsStateWithLifecycle()

    val content = uiState as? HistoryUiState.Content
    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = stringResource(R.string.nav_history),
                actions = {
                    if (content?.mode == HistoryMode.CALENDAR) {
                        IconButton(onClick = viewModel::onGoToToday) {
                            Icon(
                                imageVector = Icons.Outlined.Today,
                                contentDescription = stringResource(R.string.history_go_to_today),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            when (val state = uiState) {
                HistoryUiState.Loading -> Unit
                is HistoryUiState.Content -> {
                    ModeToggle(selected = state.mode, onSelected = viewModel::onModeSelected)
                    if (state.isEmpty) {
                        EmptyState(
                            icon = Icons.Outlined.History,
                            title = stringResource(R.string.history_empty_title),
                            body = stringResource(R.string.history_empty_body),
                        )
                    } else {
                        when (state.mode) {
                            HistoryMode.CALENDAR -> CalendarContent(
                                state = state,
                                onDateSelected = viewModel::onDateSelected,
                                onPreviousMonth = viewModel::onPreviousMonth,
                                onNextMonth = viewModel::onNextMonth,
                                onOpen = onOpenWorkout,
                                onDelete = viewModel::onDeleteRequested,
                            )
                            HistoryMode.LIST -> ListContent(
                                state = state,
                                onOpen = onOpenWorkout,
                                onDelete = viewModel::onDeleteRequested,
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingDelete != null) {
        ConfirmDialog(
            title = stringResource(R.string.workout_delete_title),
            message = stringResource(R.string.workout_discard_message),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = viewModel::onDeleteConfirmed,
            onDismiss = viewModel::onDeleteDismissed,
        )
    }
}

@Composable
private fun ModeToggle(
    selected: HistoryMode,
    onSelected: (HistoryMode) -> Unit,
) {
    val modes = HistoryMode.entries
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
    ) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                label = {
                    Text(
                        text = stringResource(
                            if (mode == HistoryMode.CALENDAR) R.string.history_mode_calendar else R.string.history_mode_list,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun CalendarContent(
    state: HistoryUiState.Content,
    onDateSelected: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpen: (Long) -> Unit,
    onDelete: (WorkoutSummary) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = Spacing.Small),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        item(key = "calendar") {
            // Almost edge to edge: seven cells must each stay at least 48dp wide, even on a 360dp phone.
            CalendarMonthView(
                modifier = Modifier.padding(horizontal = Spacing.Small / 2),
                month = state.month,
                selectedDate = state.selectedDate,
                today = state.today,
                datesWithWorkouts = state.datesWithWorkouts,
                onDateSelected = onDateSelected,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
            )
        }
        item(key = "day-title") {
            val date = state.selectedDate
            Text(
                text = if (date == null) {
                    stringResource(R.string.history_select_a_day)
                } else {
                    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.getDefault()))
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Spacing.Medium, end = Spacing.Medium, top = Spacing.Small),
            )
        }
        if (state.selectedDate != null && state.selectedWorkouts.isEmpty()) {
            item(key = "no-workouts") {
                Text(
                    text = stringResource(R.string.history_no_workouts_on_day),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.Medium),
                )
            }
        }
        items(items = state.selectedWorkouts, key = { it.id }) { workout ->
            WorkoutSummaryCard(
                modifier = Modifier.padding(horizontal = Spacing.Medium),
                summary = workout,
                unit = state.unit,
                showDate = false,
                onOpen = { onOpen(workout.id) },
                onDelete = { onDelete(workout) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListContent(
    state: HistoryUiState.Content,
    onOpen: (Long) -> Unit,
    onDelete: (WorkoutSummary) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Spacing.Medium, vertical = Spacing.Small),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        state.sections.forEach { section ->
            stickyHeader(key = "month-${section.month}") {
                // Opaque so cards scroll cleanly underneath the pinned header.
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = section.month
                            .format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()))
                            .uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = Spacing.Small),
                    )
                }
            }
            items(items = section.workouts, key = { it.id }) { workout ->
                WorkoutSummaryCard(
                    summary = workout,
                    unit = state.unit,
                    showDate = true,
                    onOpen = { onOpen(workout.id) },
                    onDelete = { onDelete(workout) },
                )
            }
        }
    }
}
