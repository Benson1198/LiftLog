package com.liftlog.app.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The exercises of one muscle group (given by the `groupKey` navigation argument), with an equipment filter and the add/edit sheet. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ExerciseRepository,
) : ViewModel() {

    private val group = MuscleGroup(checkNotNull(savedStateHandle[ARG_GROUP_KEY]) { "groupKey argument is required" })

    private val equipment = MutableStateFlow<Equipment?>(null)
    private val query = MutableStateFlow("")

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(equipment, query) { equipment, query ->
        ExerciseFilter(query = query, muscleGroup = group, equipment = equipment)
    }
        .flatMapLatest { filter ->
            repository.observeExercises(filter).map { exercises ->
                ExerciseLibraryUiState.Content(
                    group = group,
                    equipment = filter.equipment,
                    query = filter.query,
                    exercises = exercises,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ExerciseLibraryUiState.Loading,
        )

    /** Every muscle group, for the group choice in the add/edit sheet. */
    val groups: StateFlow<List<MuscleGroup>> = repository.observeMuscleGroups()
        .map { list -> list.map { it.group } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = MuscleGroup.entries,
        )

    private val _editor = MutableStateFlow<ExerciseEditorState?>(null)

    /** Null while the add/edit sheet is closed. */
    val editor: StateFlow<ExerciseEditorState?> = _editor.asStateFlow()

    // --- Search and filter --------------------------------------------------------------------

    fun onQueryChange(text: String) {
        query.value = text
    }

    /** Selecting the active equipment again clears it. */
    fun onEquipmentClick(selected: Equipment) =
        equipment.update { if (it == selected) null else selected }

    fun onClearFilters() {
        equipment.value = null
        query.value = ""
    }

    // --- Add / edit sheet ---------------------------------------------------------------------

    /** Starts a new exercise in this screen's muscle group, with the equipment currently filtered on. */
    fun onAddClick() {
        _editor.value = ExerciseEditorState(
            muscleGroup = group,
            equipment = equipment.value ?: Equipment.BARBELL,
            // New cardio exercises start with time, distance and calories; the user can still change it.
            tracking = if (group == MuscleGroup.CARDIO) TrackingType.CARDIO else TrackingType.WEIGHT_REPS,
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
            tracking = exercise.tracking,
        )
    }

    /** The user is typing again, so an earlier name error no longer applies. */
    fun onEditorNameEdited() = updateEditor { it.copy(nameError = null) }

    fun onEditorMuscleGroupSelected(group: MuscleGroup) = updateEditor { it.copy(muscleGroup = group) }

    fun onEditorEquipmentSelected(equipment: Equipment) = updateEditor { it.copy(equipment = equipment) }

    fun onEditorTrackingSelected(tracking: TrackingType) = updateEditor { it.copy(tracking = tracking) }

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
                    repository.createCustomExercise(name, state.muscleGroup, state.equipment, state.tracking)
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
                            tracking = state.tracking,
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

    companion object {
        /** Navigation argument holding the muscle group's key. */
        const val ARG_GROUP_KEY = "groupKey"

        private const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
