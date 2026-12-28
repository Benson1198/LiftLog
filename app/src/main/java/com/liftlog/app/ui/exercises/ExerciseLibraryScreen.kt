package com.liftlog.app.ui.exercises

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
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
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.theme.Spacing

@Composable
fun ExerciseLibraryScreen(
    onBack: () -> Unit,
    /** When set, the screen is a picker: tapping any exercise calls this with its id. */
    onExercisePicked: ((exerciseId: Long) -> Unit)? = null,
    viewModel: ExerciseLibraryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    val searchState = rememberTextFieldState()
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }.collect(viewModel::onQueryChange)
    }

    Scaffold(
        topBar = {
            LiftLogTopBar(
                title = stringResource(
                    if (onExercisePicked != null) R.string.exercises_pick_title else R.string.exercises_title,
                ),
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
                text = { Text(text = stringResource(R.string.exercises_add)) },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            when (val state = uiState) {
                ExerciseLibraryUiState.Loading -> Unit
                is ExerciseLibraryUiState.Content -> LibraryContent(
                    state = state,
                    searchState = searchState,
                    isPicker = onExercisePicked != null,
                    onMuscleGroupClick = viewModel::onMuscleGroupClick,
                    onEquipmentClick = viewModel::onEquipmentClick,
                    onClearFilters = {
                        searchState.clearText()
                        viewModel.onClearFilters()
                    },
                    onExerciseClick = { exercise ->
                        if (onExercisePicked != null) onExercisePicked(exercise.id) else viewModel.onExerciseClick(exercise)
                    },
                )
            }
        }
    }

    editor?.let { editorState ->
        ExerciseEditorSheet(
            state = editorState,
            onNameEdited = viewModel::onEditorNameEdited,
            onMuscleGroupSelected = viewModel::onEditorMuscleGroupSelected,
            onEquipmentSelected = viewModel::onEditorEquipmentSelected,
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
    onMuscleGroupClick: (MuscleGroup) -> Unit,
    onEquipmentClick: (Equipment) -> Unit,
    onClearFilters: () -> Unit,
    onExerciseClick: (Exercise) -> Unit,
) {
    SearchField(state = searchState)
    FilterRows(
        selectedMuscleGroup = state.filter.muscleGroup,
        selectedEquipment = state.filter.equipment,
        onMuscleGroupClick = onMuscleGroupClick,
        onEquipmentClick = onEquipmentClick,
    )
    if (state.sections.isEmpty()) {
        EmptyState(
            icon = Icons.Outlined.FitnessCenter,
            title = stringResource(R.string.exercises_empty_title),
            body = stringResource(R.string.exercises_empty_body),
            action = if (state.hasActiveFilter) {
                {
                    TextButton(onClick = onClearFilters) {
                        Text(text = stringResource(R.string.exercises_clear_filters))
                    }
                }
            } else {
                null
            },
        )
    } else {
        ExerciseList(sections = state.sections, isPicker = isPicker, onExerciseClick = onExerciseClick)
    }
}

/**
 * The field owns its text ([state]) so typing is never overwritten by a slower round trip
 * through the database flow; the screen forwards changes to the ViewModel.
 */
@Composable
private fun SearchField(state: TextFieldState) {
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
private fun FilterRows(
    selectedMuscleGroup: MuscleGroup?,
    selectedEquipment: Equipment?,
    onMuscleGroupClick: (MuscleGroup) -> Unit,
    onEquipmentClick: (Equipment) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.Medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        items(MuscleGroup.entries) { group ->
            FilterChip(
                selected = group == selectedMuscleGroup,
                onClick = { onMuscleGroupClick(group) },
                label = { Text(text = stringResource(group.labelRes())) },
            )
        }
    }
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.Medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        items(Equipment.entries) { equipment ->
            FilterChip(
                selected = equipment == selectedEquipment,
                onClick = { onEquipmentClick(equipment) },
                label = { Text(text = stringResource(equipment.labelRes())) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExerciseList(
    sections: List<ExerciseSection>,
    isPicker: Boolean,
    onExerciseClick: (Exercise) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        // Leaves room so the last row is not hidden behind the floating button.
        contentPadding = PaddingValues(bottom = FAB_CLEARANCE),
    ) {
        sections.forEach { section ->
            stickyHeader(key = "header-${section.muscleGroup.name}") {
                SectionHeader(text = stringResource(section.muscleGroup.labelRes()))
            }
            items(items = section.exercises, key = { it.id }) { exercise ->
                ExerciseRow(
                    exercise = exercise,
                    isPicker = isPicker,
                    onClick = { onExerciseClick(exercise) },
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    // Opaque so rows scroll cleanly underneath the pinned header.
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
        )
    }
}

@Composable
private fun ExerciseRow(
    exercise: Exercise,
    isPicker: Boolean,
    onClick: () -> Unit,
) {
    // In the library only custom exercises are tappable (to edit); when picking, every row is.
    val rowModifier = when {
        isPicker -> Modifier.clickable(onClickLabel = stringResource(R.string.exercise_pick_hint), onClick = onClick)
        exercise.isCustom -> Modifier.clickable(onClickLabel = stringResource(R.string.exercise_edit_hint), onClick = onClick)
        else -> Modifier
    }
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .heightIn(min = ROW_MIN_HEIGHT)
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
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
                text = stringResource(exercise.equipment.labelRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (exercise.isCustom) CustomBadge()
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

private val FAB_CLEARANCE = Spacing.ExtraLarge * 3
private val ROW_MIN_HEIGHT = Spacing.MinTouchTarget + Spacing.Small
