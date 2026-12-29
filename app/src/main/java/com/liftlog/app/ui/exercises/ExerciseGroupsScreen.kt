package com.liftlog.app.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroupSummary
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.TextInputDialog
import com.liftlog.app.ui.theme.Spacing

/**
 * The first screen of the exercise library and of the exercise picker: only the muscle groups,
 * each with its exercise count, and a button to add a group. Tapping a group opens its exercises.
 */
@Composable
fun ExerciseGroupsScreen(
    onBack: () -> Unit,
    onGroupClick: (MuscleGroup) -> Unit,
    /** True when choosing an exercise for a workout or routine; only changes the title. */
    isPicker: Boolean,
    viewModel: ExerciseGroupsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val addDialog by viewModel.addDialog.collectAsStateWithLifecycle()
    val builtInNames = builtInMuscleGroupLabels()

    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = stringResource(if (isPicker) R.string.exercises_pick_title else R.string.exercises_title),
                onBack = onBack,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::onAddClick,
                icon = {
                    // Decorative: the button text names the action.
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                },
                text = { Text(text = stringResource(R.string.muscle_group_add)) },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            ExerciseGroupsUiState.Loading -> Unit
            is ExerciseGroupsUiState.Content -> LazyColumn(
                modifier = Modifier.padding(padding),
                // Leaves room so the last row is not hidden behind the floating button.
                contentPadding = PaddingValues(bottom = FAB_CLEARANCE),
            ) {
                items(items = state.groups, key = { it.group.key }) { summary ->
                    GroupRow(summary = summary, onClick = { onGroupClick(summary.group) })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    addDialog?.let { dialog ->
        TextInputDialog(
            title = stringResource(R.string.muscle_group_add_title),
            label = stringResource(R.string.muscle_group_name_label),
            initialText = "",
            errorText = dialog.error?.let { stringResource(it.messageRes()) },
            onTextEdited = viewModel::onNameEdited,
            onConfirm = { name -> viewModel.onAddConfirm(name, builtInNames) },
            onDismiss = viewModel::onAddDismiss,
        )
    }
}

@Composable
private fun GroupRow(
    summary: MuscleGroupSummary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = summary.group.label(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = pluralStringResource(R.plurals.exercise_count, summary.exerciseCount, summary.exerciseCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Decorative: the whole row is the button and its text names it.
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun MuscleGroupNameError.messageRes(): Int = when (this) {
    MuscleGroupNameError.REQUIRED -> R.string.muscle_group_error_required
    MuscleGroupNameError.TAKEN -> R.string.muscle_group_error_taken
}

private val FAB_CLEARANCE = Spacing.ExtraLarge * 3
private val ROW_MIN_HEIGHT = Spacing.MinTouchTarget + Spacing.Small
