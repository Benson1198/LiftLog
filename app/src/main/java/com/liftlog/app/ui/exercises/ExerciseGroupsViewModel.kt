package com.liftlog.app.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The muscle-group list and its "Add muscle group" dialog. */
@HiltViewModel
class ExerciseGroupsViewModel @Inject constructor(
    private val repository: ExerciseRepository,
) : ViewModel() {

    val uiState: StateFlow<ExerciseGroupsUiState> = repository.observeMuscleGroups()
        .map<_, ExerciseGroupsUiState> { ExerciseGroupsUiState.Content(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ExerciseGroupsUiState.Loading,
        )

    private val query = MutableStateFlow("")

    fun onQueryChange(text: String) {
        query.value = text
    }

    /** Exercises of every muscle group whose name contains the typed text; empty while the field is blank. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<Exercise>> = query
        .flatMapLatest { text ->
            if (text.isBlank()) flowOf(emptyList()) else repository.observeExercises(ExerciseFilter(query = text))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    /** The exercises used in a workout most recently, for one-tap picking. */
    val recent: StateFlow<List<Exercise>> = repository.observeRecentExercises(RECENT_LIMIT)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    private val _addDialog = MutableStateFlow<AddMuscleGroupState?>(null)

    /** Null while the "Add muscle group" dialog is closed. */
    val addDialog: StateFlow<AddMuscleGroupState?> = _addDialog.asStateFlow()

    fun onAddClick() {
        _addDialog.value = AddMuscleGroupState()
    }

    fun onAddDismiss() {
        _addDialog.value = null
    }

    private val _renameDialog = MutableStateFlow<RenameMuscleGroupState?>(null)

    /** Null while the rename dialog is closed. */
    val renameDialog: StateFlow<RenameMuscleGroupState?> = _renameDialog.asStateFlow()

    private val _deleteTarget = MutableStateFlow<MuscleGroup?>(null)

    /** The user group the delete confirmation is open for, or null. */
    val deleteTarget: StateFlow<MuscleGroup?> = _deleteTarget.asStateFlow()

    fun onRenameClick(group: MuscleGroup) {
        if (!group.isBuiltIn) _renameDialog.value = RenameMuscleGroupState(group)
    }

    fun onRenameDismiss() {
        _renameDialog.value = null
    }

    /** Renames the group being edited; the same rejections as adding one keep the dialog open with an error. */
    fun onRenameConfirm(typedName: String, builtInNames: List<String>) {
        val dialog = _renameDialog.value ?: return
        val name = typedName.trim()
        when {
            name.isEmpty() -> _renameDialog.value = dialog.copy(error = MuscleGroupNameError.REQUIRED)
            builtInNames.any { it.trim().equals(name, ignoreCase = true) } ->
                _renameDialog.value = dialog.copy(error = MuscleGroupNameError.TAKEN)
            else -> viewModelScope.launch {
                if (repository.renameMuscleGroup(dialog.group, name)) {
                    _renameDialog.value = null
                } else {
                    _renameDialog.value = dialog.copy(error = MuscleGroupNameError.TAKEN)
                }
            }
        }
    }

    fun onDeleteClick(group: MuscleGroup) {
        if (!group.isBuiltIn) _deleteTarget.value = group
    }

    fun onDeleteDismiss() {
        _deleteTarget.value = null
    }

    /** Deletes the group (only an empty one is removed; the menu offers it only for those). */
    fun onDeleteConfirm() {
        val group = _deleteTarget.value ?: return
        _deleteTarget.value = null
        viewModelScope.launch { repository.deleteMuscleGroup(group) }
    }

    /** The user is typing again, so an earlier error no longer applies. */
    fun onNameEdited() {
        _addDialog.value = _addDialog.value?.copy(error = null)
        _renameDialog.value = _renameDialog.value?.copy(error = null)
    }

    /**
     * Adds a group called [typedName]. A blank name, the name of a built-in group ([builtInNames],
     * which the screen reads from its string resources) or of an existing group keeps the dialog
     * open with an error.
     */
    fun onAddConfirm(typedName: String, builtInNames: List<String>) {
        if (_addDialog.value == null) return
        val name = typedName.trim()
        when {
            name.isEmpty() -> _addDialog.value = AddMuscleGroupState(MuscleGroupNameError.REQUIRED)
            builtInNames.any { it.trim().equals(name, ignoreCase = true) } ->
                _addDialog.value = AddMuscleGroupState(MuscleGroupNameError.TAKEN)
            else -> viewModelScope.launch {
                if (repository.addMuscleGroup(name)) {
                    _addDialog.value = null
                } else {
                    _addDialog.value = AddMuscleGroupState(MuscleGroupNameError.TAKEN)
                }
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val RECENT_LIMIT = 8
    }
}
