package com.liftlog.app.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.domain.model.Equipment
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val repository: ExerciseRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(ExerciseFilter())

    val uiState: StateFlow<ExerciseLibraryUiState> = filter
        .flatMapLatest { current ->
            repository.observeExercises(current).map { exercises ->
                ExerciseLibraryUiState.Content(current, exercises.toSections())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ExerciseLibraryUiState.Loading,
        )

    private val _editor = MutableStateFlow<ExerciseEditorState?>(null)

    /** Null while the add/edit sheet is closed. */
    val editor: StateFlow<ExerciseEditorState?> = _editor.asStateFlow()

    // --- Search and filters -------------------------------------------------------------------

    fun onQueryChange(query: String) = filter.update { it.copy(query = query) }

    /** Selecting the active group again clears it. */
    fun onMuscleGroupClick(group: MuscleGroup) =
        filter.update { it.copy(muscleGroup = if (it.muscleGroup == group) null else group) }

    /** Selecting the active equipment again clears it. */
    fun onEquipmentClick(equipment: Equipment) =
        filter.update { it.copy(equipment = if (it.equipment == equipment) null else equipment) }

    fun onClearFilters() = filter.update { ExerciseFilter() }

    // --- Add / edit sheet ---------------------------------------------------------------------

    fun onAddClick() {
        val current = filter.value
        _editor.value = ExerciseEditorState(
            muscleGroup = current.muscleGroup ?: MuscleGroup.CHEST,
            equipment = current.equipment ?: Equipment.BARBELL,
        )
    }

    /** Only user-created exercises can be edited; preloaded ones are ignored. */
    fun onExerciseClick(exercise: Exercise) {
        if (!exercise.isCustom) return
        _editor.value = ExerciseEditorState(
            exerciseId = exercise.id,
            name = exercise.name,
            muscleGroup = exercise.muscleGroup,
            equipment = exercise.equipment,
        )
    }

    /** The user is typing again, so an earlier name error no longer applies. */
    fun onEditorNameEdited() = updateEditor { it.copy(nameError = null) }

    fun onEditorMuscleGroupSelected(group: MuscleGroup) = updateEditor { it.copy(muscleGroup = group) }

    fun onEditorEquipmentSelected(equipment: Equipment) = updateEditor { it.copy(equipment = equipment) }

    fun onEditorDismiss() {
        _editor.value = null
    }

    /** Saves the exercise with the [typedName] from the field. A blank or duplicate name keeps the sheet open with an error. */
    fun onSaveClick(typedName: String) {
        val state = _editor.value ?: return
        val name = typedName.trim()
        viewModelScope.launch {
            when {
                name.isEmpty() -> updateEditor { it.copy(nameError = ExerciseNameError.REQUIRED) }
                repository.nameExists(name, state.exerciseId) ->
                    updateEditor { it.copy(nameError = ExerciseNameError.TAKEN) }
                state.exerciseId == null -> {
                    repository.createCustomExercise(name, state.muscleGroup, state.equipment)
                    _editor.value = null
                }
                else -> {
                    repository.updateCustomExercise(
                        Exercise(
                            id = state.exerciseId,
                            name = name,
                            muscleGroup = state.muscleGroup,
                            equipment = state.equipment,
                            isCustom = true,
                        ),
                    )
                    _editor.value = null
                }
            }
        }
    }

    // --- Delete -------------------------------------------------------------------------------

    fun onDeleteClick() = updateEditor { it.copy(confirmingDelete = true) }

    fun onDeleteDismiss() = updateEditor { it.copy(confirmingDelete = false) }

    fun onDeleteConfirm() {
        val id = _editor.value?.exerciseId ?: return
        viewModelScope.launch {
            repository.deleteCustomExercise(id)
            _editor.value = null
        }
    }

    private fun updateEditor(transform: (ExerciseEditorState) -> ExerciseEditorState) =
        _editor.update { current -> current?.let(transform) }

    private fun List<Exercise>.toSections(): List<ExerciseSection> =
        groupBy { it.muscleGroup }
            .toSortedMap(compareBy { it.ordinal })
            .map { (group, exercises) -> ExerciseSection(group, exercises) }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
