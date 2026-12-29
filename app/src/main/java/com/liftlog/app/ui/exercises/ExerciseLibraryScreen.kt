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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.theme.Spacing

/**
 * The exercises of one muscle group, opened from the group list. At the top: the equipment filter
 * (scrolls sideways) and a search field; "Add exercise" sits in the top bar.
 */
@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    /** When set, the screen is a picker: tapping any exercise calls this with its id. */
    onExercisePicked: ((exerciseId: Long) -> Unit)? = null,
    /** Library only: tapping an exercise opens its page. */
    onExerciseOpen: (exerciseId: Long) -> Unit = {},
    viewModel: ExerciseLibraryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()

    val searchState = rememberTextFieldState()
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }.collect(viewModel::onQueryChange)
    }

    val content = uiState as? ExerciseLibraryUiState.Content
    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = content?.group?.label().orEmpty(),
                onBack = onBack,
                actions = {
                    TextButton(onClick = viewModel::onAddClick) {
                        // Decorative: the text names the action.
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Text(
                            text = stringResource(R.string.exercises_add),
                            modifier = Modifier.padding(start = Spacing.Small),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (content != null) {
                LibraryContent(
                    state = content,
                    searchState = searchState,
                    isPicker = onExercisePicked != null,
                    onEquipmentClick = viewModel::onEquipmentClick,
                    onClearFilters = {
                        searchState.clearText()
                        viewModel.onClearFilters()
                    },
                    onExerciseClick = { exercise ->
                        if (onExercisePicked != null) onExercisePicked(exercise.id) else onExerciseOpen(exercise.id)
                    },
                    onExerciseEdit = viewModel::onExerciseClick,
                )
            }
        }
    }

    editor?.let { editorState ->
        ExerciseEditorSheet(
            state = editorState,
            groups = groups,
            onNameEdited = viewModel::onEditorNameEdited,
            onMuscleGroupSelected = viewModel::onEditorMuscleGroupSelected,
            onEquipmentSelected = viewModel::onEditorEquipmentSelected,
            onTrackingSelected = viewModel::onEditorTrackingSelected,
            onSave = viewModel::onSaveClick,
            onDismiss = viewModel::onEditorDismiss,
            onDelete = viewModel::onDeleteClick,
            onDeleteConfirm = viewModel::onDeleteConfirm,
            onDeleteDismiss = viewModel::onDeleteDismiss,
        )
    }
}

@Composable
private fun LibraryContent(
    state: ExerciseLibraryUiState.Content,
    searchState: TextFieldState,
    isPicker: Boolean,
    onEquipmentClick: (Equipment) -> Unit,
    onClearFilters: () -> Unit,
    onExerciseClick: (Exercise) -> Unit,
    onExerciseEdit: (Exercise) -> Unit,
) {
    EquipmentFilter(selected = state.equipment, onEquipmentClick = onEquipmentClick)
    SearchField(state = searchState)
    if (state.exercises.isEmpty()) {
        if (state.hasActiveFilter) {
            EmptyState(
                icon = Icons.Outlined.FitnessCenter,
                title = stringResource(R.string.exercises_empty_title),
                body = stringResource(R.string.exercises_empty_body),
                action = {
                    TextButton(onClick = onClearFilters) {
                        Text(text = stringResource(R.string.exercises_clear_filters))
                    }
                },
            )
        } else {
            // A group of the user's own that has no exercise yet.
            EmptyState(
                icon = Icons.Outlined.FitnessCenter,
                title = stringResource(R.string.exercises_group_empty_title),
                body = stringResource(R.string.exercises_group_empty_body),
            )
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(items = state.exercises, key = { it.id }) { exercise ->
                ExerciseRow(
                    exercise = exercise,
                    isPicker = isPicker,
                    onClick = { onExerciseClick(exercise) },
                    // Only the user's own exercises can be edited, and only from the library.
                    onEdit = if (exercise.isCustom && !isPicker) ({ onExerciseEdit(exercise) }) else null,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

/** The equipment chips, scrolling sideways. Tapping the selected one clears it. */
@Composable
private fun EquipmentFilter(
    selected: Equipment?,
    onEquipmentClick: (Equipment) -> Unit,
) {
    LazyRow(
        modifier = Modifier.padding(top = Spacing.Small),
        contentPadding = PaddingValues(horizontal = Spacing.Medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        items(Equipment.entries) { equipment ->
            FilterChip(
                selected = equipment == selected,
                onClick = { onEquipmentClick(equipment) },
                label = { Text(text = stringResource(equipment.labelRes())) },
            )
        }
    }
}

/**
 * The field owns its text ([state]) so typing is never overwritten by a slower round trip
 * through the database flow; the screen forwards changes to the ViewModel.
 */
@Composable
internal fun SearchField(state: TextFieldState) {
    OutlinedTextField(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
        placeholder = { Text(text = stringResource(R.string.exercises_search_hint)) },
        leadingIcon = {
            // Decorative: the placeholder describes the field.
            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
        },
        trailingIcon = {
            if (state.text.isNotEmpty()) {
                IconButton(onClick = { state.clearText() }) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.action_clear_search),
                    )
                }
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = MaterialTheme.shapes.small,
    )
}

@Composable
internal fun ExerciseRow(
    exercise: Exercise,
    isPicker: Boolean,
    onClick: () -> Unit,
    /** Second line; the equipment unless the caller wants more (for example the muscle group too). */
    subtitle: String = stringResource(exercise.equipment.labelRes()),
    /** Set for custom exercises in the library: shows a pencil that opens the editor. */
    onEdit: (() -> Unit)? = null,
) {
    // Picking: tap = choose. Library: tap = open the exercise's page.
    val clickLabel = stringResource(if (isPicker) R.string.exercise_pick_hint else R.string.exercise_open_hint)
    Row(
        modifier = Modifier
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .fillMaxWidth()
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(start = Spacing.Medium, end = if (onEdit != null) Spacing.Small else Spacing.Medium, top = Spacing.Small, bottom = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (exercise.isCustom) CustomBadge()
        if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.exercise_edit_cd, exercise.name),
                )
            }
        }
    }
}

@Composable
private fun CustomBadge() {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = stringResource(R.string.exercise_custom_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = Spacing.Small, vertical = Spacing.Small / 2),
        )
    }
}

private val ROW_MIN_HEIGHT = Spacing.MinTouchTarget + Spacing.Small
