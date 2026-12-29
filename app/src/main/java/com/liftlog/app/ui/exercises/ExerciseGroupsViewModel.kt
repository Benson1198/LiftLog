package com.liftlog.app.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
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

    /** The user is typing again, so an earlier error no longer applies. */
    fun onNameEdited() {
        _addDialog.value = _addDialog.value?.copy(error = null)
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
