package com.liftlog.app.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import com.liftlog.app.ui.components.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutExercise
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.TextInputDialog
import com.liftlog.app.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@Composable
fun ActiveWorkoutScreen(
    onBack: () -> Unit,
    onAddExercise: () -> Unit,
    onOpenExercise: (exerciseId: Long) -> Unit,
    /** Exercise chosen in the picker, handed back by navigation; null when there is none. */
    pickedExerciseId: Long?,
    onPickedExerciseHandled: () -> Unit,
    viewModel: ActiveWorkoutViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val elapsedMillis = viewModel.elapsedMillis.collectAsStateWithLifecycle()
    val restState = viewModel.restState.collectAsStateWithLifecycle()

    LaunchedEffect(pickedExerciseId) {
        pickedExerciseId?.let { exerciseId ->
            viewModel.onExercisePicked(exerciseId)
            onPickedExerciseHandled()
        }
    }

    when (val state = uiState) {
        ActiveWorkoutUiState.Loading -> Box(modifier = Modifier.fillMaxSize())
        ActiveWorkoutUiState.NotFound -> Scaffold(
            topBar = { LiftLogTopBar(title = stringResource(R.string.workout_label_finished), onBack = onBack) },
        ) { padding ->
            EmptyState(
                icon = Icons.Outlined.FitnessCenter,
                title = stringResource(R.string.workout_not_found),
                body = stringResource(R.string.workout_not_found_body),
                modifier = Modifier.padding(padding),
            )
        }
        is ActiveWorkoutUiState.Content -> ActiveWorkoutContent(
            state = state,
            elapsedMillis = elapsedMillis,
            restState = restState,
            viewModel = viewModel,
            onBack = onBack,
            onAddExercise = onAddExercise,
            onOpenExercise = onOpenExercise,
        )
    }
}

/** Dialogs the screen can show, held together so only one is open at a time. */
private sealed interface WorkoutDialog {
    data object Rename : WorkoutDialog
    data object Date : WorkoutDialog
    data object Discard : WorkoutDialog
    data object SaveAsRoutine : WorkoutDialog
    data class RemoveExercise(val entry: WorkoutExercise) : WorkoutDialog
    data class SetNote(val set: WorkoutSet) : WorkoutDialog
}

@Composable
private fun ActiveWorkoutContent(
    state: ActiveWorkoutUiState.Content,
    elapsedMillis: State<Long>,
    restState: State<RestTimerUiState>,
    viewModel: ActiveWorkoutViewModel,
    onBack: () -> Unit,
    onAddExercise: () -> Unit,
    onOpenExercise: (exerciseId: Long) -> Unit,
) {
    val workout = state.workout
    var dialog by remember { mutableStateOf<WorkoutDialog?>(null) }
    val today = remember { LocalDate.now() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val routineSavedMessage = stringResource(R.string.workout_saved_as_routine)

    // "Set deleted - Undo": shown until it times out, is dismissed, or another set is deleted.
    val deletedSet by viewModel.deletedSet.collectAsStateWithLifecycle()
    val setDeletedMessage = stringResource(R.string.set_deleted)
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(deletedSet?.id) {
        val deleted = deletedSet ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = setDeletedMessage,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.onUndoDeleteSet()
        } else {
            viewModel.onDeletedSetDismissed(deleted.id)
        }
    }

    val finishSummary by viewModel.finishSummary.collectAsStateWithLifecycle()
    finishSummary?.let { summary ->
        FinishSummaryDialog(
            summary = summary,
            unit = state.unit,
            showDuration = state.showWorkoutTime,
            onDone = onBack,
        )
    }

    val setActions = remember(viewModel) {
        SetActions(
            onValuesChange = viewModel::onSetValuesChange,
            onCardioValuesChange = viewModel::onCardioValuesChange,
            onToggleWarmup = viewModel::onToggleWarmup,
            onToggleCompleted = viewModel::onToggleCompleted,
            onDuplicate = viewModel::onDuplicateSet,
            onEditNote = { set -> dialog = WorkoutDialog.SetNote(set) },
            onDelete = viewModel::onDeleteSet,
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            // Only for a workout in progress; the countdown is app-wide but means nothing on a finished one.
            if (!workout.isFinished) {
                RestTimerBar(
                    state = restState.value,
                    onAdjust = viewModel::onRestAdjust,
                    onSkip = viewModel::onRestSkip,
                )
            }
        },
        topBar = {
            LiftLogTopBar(
                title = stringResource(
                    if (workout.isFinished) R.string.workout_label_finished else R.string.workout_label_active,
                ),
                onBack = onBack,
                actions = {
                    if (!workout.isFinished) {
                        TextButton(onClick = viewModel::onFinishWithSummary) {
                            Text(text = stringResource(R.string.workout_finish))
                        }
                    }
                    WorkoutMenu(
                        isFinished = workout.isFinished,
                        canSaveAsRoutine = workout.exercises.isNotEmpty(),
                        onRename = { dialog = WorkoutDialog.Rename },
                        onChangeDate = { dialog = WorkoutDialog.Date },
                        onSaveAsRoutine = { dialog = WorkoutDialog.SaveAsRoutine },
                        onDiscard = { dialog = WorkoutDialog.Discard },
                    )
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            item(key = "header") {
                WorkoutHeaderCard(
                    workout = workout,
                    today = today,
                    showTime = state.showWorkoutTime,
                    elapsedMillis = elapsedMillis,
                    onRenameClick = { dialog = WorkoutDialog.Rename },
                    onDateClick = { dialog = WorkoutDialog.Date },
                )
            }
            if (workout.exercises.isEmpty()) {
                item(key = "empty") { EmptyWorkoutHint() }
            }
            items(items = workout.exercises, key = { it.id }) { entry ->
                ExerciseCard(
                    entry = entry,
                    unit = state.unit,
                    previous = state.previous[entry.exercise.id],
                    today = today,
                    records = state.records,
                    isFinished = workout.isFinished,
                    setActions = setActions,
                    onAddSet = { viewModel.onAddSet(entry.id) },
                    onRemove = { dialog = WorkoutDialog.RemoveExercise(entry) },
                    onOpenExercise = { onOpenExercise(entry.exercise.id) },
                )
            }
            item(key = "add-exercise") {
                FilledTonalButton(
                    onClick = onAddExercise,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Spacing.MinTouchTarget + Spacing.Small),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Text(
                        text = stringResource(R.string.workout_add_exercise),
                        modifier = Modifier.padding(start = Spacing.Small),
                    )
                }
            }
        }
    }

    WorkoutDialogs(
        dialog = dialog,
        workout = workout,
        onDismiss = { dialog = null },
        viewModel = viewModel,
        onDiscarded = onBack,
        onRoutineSaved = { scope.launch { snackbarHostState.showSnackbar(routineSavedMessage) } },
    )
}

@Composable
private fun EmptyWorkoutHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.Large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        Text(
            text = stringResource(R.string.workout_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.workout_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun WorkoutMenu(
    isFinished: Boolean,
    canSaveAsRoutine: Boolean,
    onRename: () -> Unit,
    onChangeDate: () -> Unit,
    onSaveAsRoutine: () -> Unit,
    onDiscard: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.workout_more),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_rename)) },
                onClick = {
                    expanded = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.workout_change_date)) },
                onClick = {
                    expanded = false
                    onChangeDate()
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
                text = {
                    Text(
                        text = stringResource(if (isFinished) R.string.workout_delete else R.string.workout_discard),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    expanded = false
                    onDiscard()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutDialogs(
    dialog: WorkoutDialog?,
    workout: Workout,
    onDismiss: () -> Unit,
    viewModel: ActiveWorkoutViewModel,
    onDiscarded: () -> Unit,
    onRoutineSaved: () -> Unit,
) {
    when (dialog) {
        null -> Unit
        WorkoutDialog.SaveAsRoutine -> TextInputDialog(
            title = stringResource(R.string.workout_save_as_routine_title),
            label = stringResource(R.string.routine_name_label),
            initialText = workout.name.orEmpty(),
            onConfirm = { name ->
                // A blank name keeps the dialog open instead of silently doing nothing.
                if (viewModel.onSaveAsRoutine(name, onSaved = onRoutineSaved)) onDismiss()
            },
            onDismiss = onDismiss,
        )
        WorkoutDialog.Rename -> TextInputDialog(
            title = stringResource(R.string.workout_rename_title),
            label = stringResource(R.string.workout_name_hint),
            initialText = workout.name.orEmpty(),
            onConfirm = { name ->
                viewModel.onRename(name)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        WorkoutDialog.Date -> {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = workout.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            )
            DatePickerDialog(
                onDismissRequest = onDismiss,
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                viewModel.onDateChange(
                                    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                                )
                            }
                            onDismiss()
                        },
                    ) { Text(text = stringResource(R.string.action_ok)) }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.action_cancel)) }
                },
            ) {
                DatePicker(state = pickerState)
            }
        }
        WorkoutDialog.Discard -> ConfirmDialog(
            title = stringResource(if (workout.isFinished) R.string.workout_delete_title else R.string.workout_discard_title),
            message = stringResource(R.string.workout_discard_message),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDismiss()
                viewModel.onDiscard(onDone = onDiscarded)
            },
            onDismiss = onDismiss,
        )
        is WorkoutDialog.RemoveExercise -> ConfirmDialog(
            title = stringResource(R.string.exercise_remove_title),
            message = stringResource(R.string.exercise_remove_message, dialog.entry.exercise.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                viewModel.onRemoveExercise(dialog.entry.id)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        is WorkoutDialog.SetNote -> TextInputDialog(
            title = stringResource(R.string.set_note_title),
            label = stringResource(R.string.set_note_hint),
            initialText = dialog.set.note.orEmpty(),
            singleLine = false,
            onConfirm = { note ->
                viewModel.onSaveSetNote(dialog.set.id, note)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
    }
}
