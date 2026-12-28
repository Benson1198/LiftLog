package com.liftlog.app.ui.routines

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.repository.ExerciseRepository
import com.liftlog.app.domain.repository.RoutineRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Edits a routine as a draft that is only written to the database on Save. The routine name is
 * owned by the screen's text field and handed over when it matters (save, back), so typing never
 * round-trips through this ViewModel.
 */
@HiltViewModel
class RoutineEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val routines: RoutineRepository,
    private val exercises: ExerciseRepository,
) : ViewModel() {

    private val routineId: Long = checkNotNull(savedStateHandle[ARG_ROUTINE_ID]) { "routineId argument is required" }
    private val isNew = routineId == NEW_ROUTINE_ID

    private val _uiState = MutableStateFlow<RoutineEditorUiState>(RoutineEditorUiState.Loading)
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    private var initialName = ""
    private var initialExercises: List<Pair<Long, Int>> = emptyList()
    private var nextKey = 0L

    /** True once the screen is being closed, so a second tap cannot close it (or save) twice. */
    private var leaving = false

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        if (isNew) {
            _uiState.value = RoutineEditorUiState.Content(isNew = true, initialName = "", exercises = emptyList())
            return
        }
        val routine = routines.observeRoutine(routineId).first()
        if (routine == null) {
            _uiState.value = RoutineEditorUiState.NotFound
            return
        }
        val draft = routine.exercises.map { entry ->
            DraftExercise(
                key = nextKey++,
                exercise = entry.exercise,
                targetSets = (entry.targetSets ?: RoutineRules.DEFAULT_TARGET_SETS)
                    .coerceIn(RoutineRules.MIN_TARGET_SETS, RoutineRules.MAX_TARGET_SETS),
            )
        }
        initialName = routine.name
        initialExercises = draft.toPairs()
        _uiState.value = RoutineEditorUiState.Content(isNew = false, initialName = routine.name, exercises = draft)
    }

    // --- Editing ------------------------------------------------------------------------------

    /** The user typed in the name field: any "enter a name" error is out of date. */
    fun onNameEdited() = updateContent { it.copy(showNameError = false) }

    /** Adds the exercise chosen in the picker to the end of the routine. */
    fun onExercisePicked(exerciseId: Long) {
        viewModelScope.launch {
            val exercise = exercises.getExercise(exerciseId) ?: return@launch
            updateContent { content ->
                content.copy(
                    exercises = content.exercises + DraftExercise(
                        key = nextKey++,
                        exercise = exercise,
                        targetSets = RoutineRules.DEFAULT_TARGET_SETS,
                    ),
                    showExercisesError = false,
                )
            }
        }
    }

    fun onRemoveExercise(key: Long) = updateContent { content ->
        content.copy(exercises = content.exercises.filterNot { it.key == key })
    }

    /** Moves an exercise one place up ([delta] -1) or down (+1); moving past either end does nothing. */
    fun onMoveExercise(key: Long, delta: Int) = updateContent { content ->
        val from = content.exercises.indexOfFirst { it.key == key }
        val to = from + delta
        if (from < 0 || to !in content.exercises.indices) {
            content
        } else {
            val moved = content.exercises.toMutableList()
            moved.add(to, moved.removeAt(from))
            content.copy(exercises = moved)
        }
    }

    /** Changes an exercise's target sets by [delta], staying within the allowed range. */
    fun onTargetSetsChange(key: Long, delta: Int) = updateContent { content ->
        content.copy(
            exercises = content.exercises.map { draft ->
                if (draft.key == key) {
                    draft.copy(
                        targetSets = (draft.targetSets + delta)
                            .coerceIn(RoutineRules.MIN_TARGET_SETS, RoutineRules.MAX_TARGET_SETS),
                    )
                } else {
                    draft
                }
            },
        )
    }

    // --- Leaving ------------------------------------------------------------------------------

    /**
     * Saves the routine, then calls [onDone]. A routine needs a name and at least one exercise;
     * if either is missing the matching error is shown and nothing is saved.
     */
    fun onSave(typedName: String, onDone: () -> Unit) {
        val content = currentContent() ?: return
        val name = typedName.trim().take(RoutineRules.MAX_NAME_LENGTH)
        val nameMissing = name.isEmpty()
        val exercisesMissing = content.exercises.isEmpty()
        if (nameMissing || exercisesMissing) {
            updateContent { it.copy(showNameError = nameMissing, showExercisesError = exercisesMissing) }
            return
        }
        if (leaving) return
        leaving = true
        viewModelScope.launch {
            val pairs = content.exercises.map { Pair<Long, Int?>(it.exercise.id, it.targetSets) }
            if (isNew) routines.createRoutine(name, pairs) else routines.updateRoutine(routineId, name, pairs)
            onDone()
        }
    }

    /** Back was pressed: leave at once, or ask first when there are unsaved changes. */
    fun onBackClick(typedName: String, onDone: () -> Unit) {
        val content = currentContent() ?: return close(onDone)
        if (isDirty(content, typedName)) {
            updateContent { it.copy(confirmingDiscard = true) }
        } else {
            close(onDone)
        }
    }

    fun onDiscardConfirmed(onDone: () -> Unit) = close(onDone)

    fun onDiscardDismissed() = updateContent { it.copy(confirmingDiscard = false) }

    fun onDeleteClick() = updateContent { if (isNew) it else it.copy(confirmingDelete = true) }

    fun onDeleteDismissed() = updateContent { it.copy(confirmingDelete = false) }

    /** Deletes the routine (workouts already logged from it stay), then calls [onDone]. */
    fun onDeleteConfirmed(onDone: () -> Unit) {
        if (isNew || leaving) return
        leaving = true
        viewModelScope.launch {
            routines.deleteRoutine(routineId)
            onDone()
        }
    }

    // --- Helpers ------------------------------------------------------------------------------

    private fun close(onDone: () -> Unit) {
        if (leaving) return
        leaving = true
        onDone()
    }

    private fun isDirty(content: RoutineEditorUiState.Content, typedName: String): Boolean =
        typedName.trim() != initialName.trim() || content.exercises.toPairs() != initialExercises

    private fun currentContent(): RoutineEditorUiState.Content? = _uiState.value as? RoutineEditorUiState.Content

    private fun updateContent(transform: (RoutineEditorUiState.Content) -> RoutineEditorUiState.Content) {
        _uiState.update { if (it is RoutineEditorUiState.Content) transform(it) else it }
    }

    private fun List<DraftExercise>.toPairs(): List<Pair<Long, Int>> = map { it.exercise.id to it.targetSets }

    companion object {
        const val ARG_ROUTINE_ID = "routineId"

        /** Route id meaning "a routine that does not exist yet". Real ids start at 1. */
        const val NEW_ROUTINE_ID = 0L
    }
}
