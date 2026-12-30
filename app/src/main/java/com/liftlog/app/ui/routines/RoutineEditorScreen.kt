package com.liftlog.app.ui.routines

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.liftlog.app.ui.components.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.exercises.label
import com.liftlog.app.ui.exercises.labelRes
import com.liftlog.app.ui.theme.Spacing
import kotlinx.coroutines.flow.drop

@Composable
fun RoutineEditorScreen(
    onBack: () -> Unit,
    onAddExercise: () -> Unit,
    /** Exercise chosen in the picker, handed back by navigation; null when there is none. */
    pickedExerciseId: Long?,
    onPickedExerciseHandled: () -> Unit,
    viewModel: RoutineEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(pickedExerciseId) {
        pickedExerciseId?.let { exerciseId ->
            viewModel.onExercisePicked(exerciseId)
            onPickedExerciseHandled()
        }
    }

    when (val state = uiState) {
        RoutineEditorUiState.Loading -> Box(modifier = Modifier.fillMaxSize())
        RoutineEditorUiState.NotFound -> Scaffold(
            topBar = { LiftLogTopBar(title = stringResource(R.string.routine_editor_title_edit), onBack = onBack) },
        ) { padding ->
            EmptyState(
                icon = Icons.Outlined.FitnessCenter,
                title = stringResource(R.string.routine_not_found),
                body = stringResource(R.string.routine_not_found_body),
                modifier = Modifier.padding(padding),
            )
        }
        is RoutineEditorUiState.Content -> RoutineEditorContent(
            state = state,
            viewModel = viewModel,
            onBack = onBack,
            onAddExercise = onAddExercise,
        )
    }
}

@Composable
private fun RoutineEditorContent(
    state: RoutineEditorUiState.Content,
    viewModel: RoutineEditorViewModel,
    onBack: () -> Unit,
    onAddExercise: () -> Unit,
) {
    // The field owns the typed text; the ViewModel only hears about edits (to clear the error)
    // and gets the text when saving or leaving.
    val nameState = rememberTextFieldState(state.initialName)
    LaunchedEffect(nameState) {
        snapshotFlow { nameState.text.toString() }.drop(1).collect { viewModel.onNameEdited() }
    }

    val handleBack = { viewModel.onBackClick(nameState.text.toString(), onBack) }
    BackHandler(onBack = handleBack)

    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = stringResource(
                    if (state.isNew) R.string.routine_editor_title_new else R.string.routine_editor_title_edit,
                ),
                onBack = handleBack,
                actions = {
                    TextButton(onClick = { viewModel.onSave(nameState.text.toString(), onDone = onBack) }) {
                        Text(text = stringResource(R.string.action_save))
                    }
                    if (!state.isNew) {
                        RoutineMenu(onDelete = viewModel::onDeleteClick)
                    }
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
            item(key = "name") {
                OutlinedTextField(
                    state = nameState,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.routine_name_label)) },
                    isError = state.showNameError,
                    supportingText = if (state.showNameError) {
                        { Text(text = stringResource(R.string.routine_name_error)) }
                    } else {
                        null
                    },
                    inputTransformation = InputTransformation.maxLengthTrim(RoutineRules.MAX_NAME_LENGTH),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = MaterialTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
            if (state.exercises.isEmpty()) {
                item(key = "empty") { NoExercisesHint(isError = state.showExercisesError) }
            }
            items(items = state.exercises, key = { it.key }) { draft ->
                val index = state.exercises.indexOf(draft)
                RoutineExerciseCard(
                    draft = draft,
                    canMoveUp = index > 0,
                    canMoveDown = index < state.exercises.lastIndex,
                    onTargetSetsChange = { delta -> viewModel.onTargetSetsChange(draft.key, delta) },
                    onMove = { delta -> viewModel.onMoveExercise(draft.key, delta) },
                    onRemove = { viewModel.onRemoveExercise(draft.key) },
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

    if (state.confirmingDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.routine_discard_title),
            message = stringResource(R.string.routine_discard_message),
            confirmLabel = stringResource(R.string.routine_discard_confirm),
            onConfirm = { viewModel.onDiscardConfirmed(onDone = onBack) },
            onDismiss = viewModel::onDiscardDismissed,
        )
    }
    if (state.confirmingDelete) {
        ConfirmDialog(
            title = stringResource(R.string.routine_delete_title),
            message = stringResource(R.string.routine_delete_message, state.initialName),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = { viewModel.onDeleteConfirmed(onDone = onBack) },
            onDismiss = viewModel::onDeleteDismissed,
        )
    }
}

@Composable
private fun NoExercisesHint(isError: Boolean) {
    Text(
        text = stringResource(if (isError) R.string.routine_exercises_error else R.string.routine_exercises_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.Small),
    )
}

@Composable
private fun RoutineExerciseCard(
    draft: DraftExercise,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTargetSetsChange: (delta: Int) -> Unit,
    onMove: (delta: Int) -> Unit,
    onRemove: () -> Unit,
) {
    val name = draft.exercise.name
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(start = Spacing.Medium, top = Spacing.Small, end = Spacing.Small, bottom = Spacing.Small),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = draft.exercise.muscleGroup.label() + " · " +
                            stringResource(draft.exercise.equipment.labelRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.routine_remove_exercise, name),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.routine_target_sets_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = { onTargetSetsChange(-1) },
                    enabled = draft.targetSets > RoutineRules.MIN_TARGET_SETS,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = stringResource(R.string.routine_sets_fewer, name),
                    )
                }
                Text(
                    text = pluralStringResource(
                        R.plurals.workouts_active_summary_sets,
                        draft.targetSets,
                        draft.targetSets,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                IconButton(
                    onClick = { onTargetSetsChange(1) },
                    enabled = draft.targetSets < RoutineRules.MAX_TARGET_SETS,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.routine_sets_more, name),
                    )
                }
                Box(modifier = Modifier.weight(1f))
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.routine_move_up, name),
                    )
                }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.routine_move_down, name),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineMenu(onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.routine_more),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.routine_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}
