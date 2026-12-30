package com.liftlog.app.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import com.liftlog.app.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import com.liftlog.app.R
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.ui.theme.Spacing
import kotlinx.coroutines.flow.drop

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditorSheet(
    state: ExerciseEditorState,
    /** Every muscle group the exercise can be filed under (built-in and user-added). */
    groups: List<MuscleGroup>,
    onNameEdited: () -> Unit,
    onMuscleGroupSelected: (MuscleGroup) -> Unit,
    onEquipmentSelected: (Equipment) -> Unit,
    onTrackingSelected: (TrackingType) -> Unit,
    onSave: (name: String) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
) {
    // The field keeps its own text (seeded from the exercise being edited); the ViewModel
    // only hears that the user is typing again, and gets the text when Save is tapped.
    val nameState = rememberTextFieldState(state.name)
    val currentOnNameEdited by rememberUpdatedState(onNameEdited)
    LaunchedEffect(nameState) {
        snapshotFlow { nameState.text.toString() }
            .drop(1) // The first value is the seed text, not an edit.
            .collect { currentOnNameEdited() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // The form is tall, so always open fully instead of stopping at a half-height state.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = stringResource(
                    if (state.isEditing) R.string.exercise_editor_title_edit else R.string.exercise_editor_title_new,
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            OutlinedTextField(
                state = nameState,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.exercise_field_name)) },
                isError = state.nameError != null,
                supportingText = state.nameError?.let { error ->
                    { Text(text = stringResource(error.messageRes())) }
                },
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = MaterialTheme.shapes.small,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            )

            ChipGroup(label = stringResource(R.string.exercise_field_muscle_group)) {
                groups.forEach { group ->
                    FilterChip(
                        selected = group == state.muscleGroup,
                        onClick = { onMuscleGroupSelected(group) },
                        label = { Text(text = group.label()) },
                    )
                }
            }

            ChipGroup(label = stringResource(R.string.exercise_field_equipment)) {
                Equipment.entries.forEach { equipment ->
                    FilterChip(
                        selected = equipment == state.equipment,
                        onClick = { onEquipmentSelected(equipment) },
                        label = { Text(text = stringResource(equipment.labelRes())) },
                    )
                }
            }

            ChipGroup(label = stringResource(R.string.exercise_field_tracking)) {
                TrackingType.entries.forEach { tracking ->
                    FilterChip(
                        selected = tracking == state.tracking,
                        onClick = { onTrackingSelected(tracking) },
                        label = { Text(text = stringResource(tracking.labelRes())) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                if (state.isEditing) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                    Button(onClick = { onSave(nameState.text.toString()) }) {
                        Text(text = stringResource(R.string.action_save))
                    }
                }
            }
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = onDeleteDismiss,
            title = { Text(text = stringResource(R.string.exercise_delete_title)) },
            text = { Text(text = stringResource(R.string.exercise_delete_message, state.name)) },
            confirmButton = {
                TextButton(onClick = onDeleteConfirm) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDeleteDismiss) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(
    label: String,
    chips: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            chips()
        }
    }
}

private fun ExerciseNameError.messageRes(): Int = when (this) {
    ExerciseNameError.REQUIRED -> R.string.exercise_error_name_required
    ExerciseNameError.TAKEN -> R.string.exercise_error_name_taken
}
