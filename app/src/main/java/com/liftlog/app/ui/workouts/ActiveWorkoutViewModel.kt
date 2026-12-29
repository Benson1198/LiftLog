package com.liftlog.app.ui.workouts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.repository.PersonalRecordRepository
import com.liftlog.app.domain.repository.RoutineRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workouts: WorkoutRepository,
    private val routines: RoutineRepository,
    personalRecords: PersonalRecordRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val workoutId: Long = checkNotNull(savedStateHandle[ARG_WORKOUT_ID]) { "workoutId argument is required" }

    private val workout: Flow<Workout?> = workouts.observeWorkout(workoutId)

    private val records: Flow<Map<Long, List<PersonalRecord>>> =
        personalRecords.observeForWorkout(workoutId).map { list -> list.groupBy { it.setId } }

    val uiState: StateFlow<ActiveWorkoutUiState> = combine(
        workout,
        settings.weightUnit,
        records,
    ) { workout, unit, records ->
        if (workout == null) {
            ActiveWorkoutUiState.NotFound
        } else {
            ActiveWorkoutUiState.Content(workout = workout, unit = unit, records = records)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ActiveWorkoutUiState.Loading,
    )

    /**
     * Time since the workout started, ticking every second while it is in progress.
     * Kept apart from [uiState] so the clock does not redraw the whole screen each second.
     */
    val elapsedMillis: StateFlow<Long> = workout
        .filterNotNull()
        .flatMapLatest { w -> elapsedFlow(w) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0L,
        )

    // --- Workout ------------------------------------------------------------------------------

    fun onRename(name: String) = updateDetails { w -> Triple(name, w.note, w.date) }

    fun onDateChange(date: LocalDate) = updateDetails { w -> Triple(w.name, w.note, date) }

    /** True once the screen is being closed, so a second tap cannot close it twice. */
    private var leaving = false

    /** Marks the workout finished, then calls [onDone] (to leave the screen). Only the first call counts. */
    fun onFinish(onDone: () -> Unit) {
        if (leaving) return
        leaving = true
        viewModelScope.launch {
            workouts.finishWorkout(workoutId)
            onDone()
        }
    }

    /** Deletes the whole workout, then calls [onDone]. Only the first call counts. */
    fun onDiscard(onDone: () -> Unit) {
        if (leaving) return
        leaving = true
        viewModelScope.launch {
            workouts.deleteWorkout(workoutId)
            onDone()
        }
    }

    /**
     * Saves this workout's exercises (and its working-set counts as target sets) as a new routine
     * called [name], then calls [onSaved]. A blank name saves nothing and returns false.
     */
    fun onSaveAsRoutine(name: String, onSaved: () -> Unit): Boolean {
        val trimmed = name.trim().take(RoutineRules.MAX_NAME_LENGTH)
        if (trimmed.isEmpty()) return false
        viewModelScope.launch {
            if (routines.createRoutineFromWorkout(workoutId, trimmed) != null) onSaved()
        }
        return true
    }

    // --- Exercises ----------------------------------------------------------------------------

    /** Adds the exercise the user chose in the picker to the end of this workout. */
    fun onExercisePicked(exerciseId: Long) {
        viewModelScope.launch { workouts.addExercise(workoutId, exerciseId) }
    }

    fun onRemoveExercise(workoutExerciseId: Long) {
        viewModelScope.launch { workouts.removeExercise(workoutExerciseId) }
    }

    // --- Sets ---------------------------------------------------------------------------------

    /** Adds a working set that starts with the same weight and reps as the last set of the exercise. */
    fun onAddSet(workoutExerciseId: Long) {
        viewModelScope.launch {
            val last = currentSets(workoutExerciseId).lastOrNull()
            workouts.addSet(
                workoutExerciseId = workoutExerciseId,
                weightKg = last?.weightKg ?: 0.0,
                reps = last?.reps ?: 0,
            )
        }
    }

    /** Copies a set (weight, reps and warm-up flag) to the end of its exercise. */
    fun onDuplicateSet(setId: Long) {
        viewModelScope.launch { workouts.duplicateSet(setId) }
    }

    fun onDeleteSet(setId: Long) {
        viewModelScope.launch { workouts.deleteSet(setId) }
    }

    /**
     * Saves what the user typed. Each field is judged on its own: text that is not a valid
     * number is ignored, so a half-typed value never overwrites what is stored, and it does not
     * stop the other field from being saved. Weight text is in the user's current unit.
     */
    fun onSetValuesChange(setId: Long, weightText: String, repsText: String) {
        val weight = NumberText.parseWeight(weightText)
        val reps = NumberText.parseReps(repsText)
        if (weight == null && reps == null) return
        viewModelScope.launch {
            val stored = currentSet(setId) ?: return@launch
            val unit = settings.weightUnit.first()
            workouts.updateSetWeightAndReps(
                setId = setId,
                weightKg = weight?.let { UnitConverter.toKg(it, unit) } ?: stored.weightKg,
                reps = reps ?: stored.reps,
            )
        }
    }

    fun onToggleWarmup(set: WorkoutSet) {
        viewModelScope.launch { workouts.setSetWarmup(set.id, !set.isWarmup) }
    }

    fun onToggleCompleted(set: WorkoutSet) {
        viewModelScope.launch { workouts.setSetCompleted(set.id, !set.isCompleted) }
    }

    fun onSaveSetNote(setId: Long, note: String) {
        viewModelScope.launch { workouts.setSetNote(setId, note) }
    }

    // --- Helpers ------------------------------------------------------------------------------

    private fun currentSet(setId: Long): WorkoutSet? =
        (uiState.value as? ActiveWorkoutUiState.Content)
            ?.workout?.exercises
            ?.flatMap { it.sets }
            ?.firstOrNull { it.id == setId }

    private fun currentSets(workoutExerciseId: Long): List<WorkoutSet> =
        (uiState.value as? ActiveWorkoutUiState.Content)
            ?.workout?.exercises
            ?.firstOrNull { it.id == workoutExerciseId }
            ?.sets
            .orEmpty()

    private fun updateDetails(transform: (Workout) -> Triple<String?, String?, LocalDate>) {
        val current = (uiState.value as? ActiveWorkoutUiState.Content)?.workout ?: return
        val (name, note, date) = transform(current)
        viewModelScope.launch { workouts.updateWorkoutDetails(workoutId, name, note, date) }
    }

    private fun elapsedFlow(workout: Workout): Flow<Long> {
        val endedAt = workout.endedAt
        return if (endedAt != null) {
            flowOf(endedAt - workout.startedAt)
        } else {
            flow {
                while (true) {
                    emit(clock.nowMillis() - workout.startedAt)
                    delay(TICK_MILLIS)
                }
            }
        }
    }

    companion object {
        /** Navigation argument holding the workout id. */
        const val ARG_WORKOUT_ID = "workoutId"

        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val TICK_MILLIS = 1_000L
    }
}
