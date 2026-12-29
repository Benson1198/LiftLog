package com.liftlog.app.ui.workouts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.repository.PersonalRecordRepository
import com.liftlog.app.domain.repository.RoutineRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import com.liftlog.app.domain.timer.RestTimer
import com.liftlog.app.domain.timer.RestTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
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
    private val restTimer: RestTimer,
    private val clock: Clock,
) : ViewModel() {

    private val workoutId: Long = checkNotNull(savedStateHandle[ARG_WORKOUT_ID]) { "workoutId argument is required" }

    private val workout: Flow<Workout?> = workouts.observeWorkout(workoutId)

    private val records: Flow<Map<Long, List<PersonalRecord>>> =
        personalRecords.observeForWorkout(workoutId).map { list -> list.groupBy { it.setId } }

    /**
     * How each exercise of this workout went the last time, looked up again only when the set of
     * exercises (or the workout's date) changes, not on every typed digit.
     */
    private val previous: Flow<Map<Long, PreviousPerformance>> = workout
        .map { w -> w?.let { it.exercises.map { entry -> entry.exercise.id }.distinct() to it.date } }
        .distinctUntilChanged()
        .mapLatest { key ->
            if (key == null) {
                emptyMap()
            } else {
                val (exerciseIds, date) = key
                exerciseIds
                    .mapNotNull { id -> workouts.previousPerformance(id, workoutId, date)?.let { id to it } }
                    .toMap()
            }
        }

    val uiState: StateFlow<ActiveWorkoutUiState> = combine(
        workout,
        settings.weightUnit,
        records,
        settings.showWorkoutTime,
        previous,
    ) { workout, unit, records, showTime, previous ->
        if (workout == null) {
            ActiveWorkoutUiState.NotFound
        } else {
            ActiveWorkoutUiState.Content(
                workout = workout,
                unit = unit,
                records = records,
                showWorkoutTime = showTime,
                previous = previous,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ActiveWorkoutUiState.Loading,
    )

    /**
     * Time since the workout started, ticking every second while it is in progress. Stays 0 (and
     * does not tick) while the "Workout time" setting is off.
     * Kept apart from [uiState] so the clock does not redraw the whole screen each second.
     */
    val elapsedMillis: StateFlow<Long> = settings.showWorkoutTime
        .flatMapLatest { show ->
            // With the clock switched off nothing ticks at all.
            if (show) workout.filterNotNull().flatMapLatest { w -> elapsedFlow(w) } else flowOf(0L)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0L,
        )

    /** The rest countdown, ticking a few times a second while it runs. Separate from [uiState] on purpose. */
    val restState: StateFlow<RestTimerUiState> = restTimer.state
        .flatMapLatest { state -> restUiFlow(state) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = RestTimerUiState.Hidden,
        )

    // --- Rest timer ---------------------------------------------------------------------------

    /** Adds or removes seconds on the running countdown (the +/- buttons). */
    fun onRestAdjust(deltaSeconds: Int) = restTimer.adjust(deltaSeconds)

    /** Skips the countdown, or dismisses the "rest over" bar. */
    fun onRestSkip() = restTimer.stop()

    // --- Workout ------------------------------------------------------------------------------

    fun onRename(name: String) = updateDetails { w -> Triple(name, w.note, w.date) }

    fun onDateChange(date: LocalDate) = updateDetails { w -> Triple(w.name, w.note, date) }

    /** True once the screen is being closed, so a second tap cannot close it twice. */
    private var leaving = false

    /** Marks the workout finished, then calls [onDone] (to leave the screen). Only the first call counts. */
    fun onFinish(onDone: () -> Unit) {
        if (leaving) return
        leaving = true
        restTimer.stop()
        viewModelScope.launch {
            workouts.finishWorkout(workoutId)
            onDone()
        }
    }

    private val _finishSummary = MutableStateFlow<FinishSummary?>(null)

    /** Set once the workout has been finished with [onFinishWithSummary]; the screen shows it, then leaves. */
    val finishSummary: StateFlow<FinishSummary?> = _finishSummary.asStateFlow()

    /**
     * Marks the workout finished and works out its summary for the "Workout complete" screen (shown
     * until the user closes it). Only the first call counts.
     */
    fun onFinishWithSummary() {
        if (leaving) return
        val content = uiState.value as? ActiveWorkoutUiState.Content ?: return
        leaving = true
        restTimer.stop()
        viewModelScope.launch {
            workouts.finishWorkout(workoutId)
            val now = clock.nowMillis()
            _finishSummary.value = FinishSummary.of(content.workout, content.records, now)
        }
    }

    /** Deletes the whole workout, then calls [onDone]. Only the first call counts. */
    fun onDiscard(onDone: () -> Unit) {
        if (leaving) return
        leaving = true
        restTimer.stop()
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

    /**
     * Adds a working set. It starts from the last set of the exercise in this workout; when there is
     * none yet (or that one is still empty) it starts from the matching set of the last time the
     * exercise was done, so repeating a workout means only ticking and changing what changed.
     */
    fun onAddSet(workoutExerciseId: Long) {
        viewModelScope.launch {
            val content = uiState.value as? ActiveWorkoutUiState.Content
            val entry = content?.workout?.exercises?.firstOrNull { it.id == workoutExerciseId }
            val last = entry?.sets?.lastOrNull()
            val seed = if (last != null && last.hasValues) {
                last
            } else {
                val workingSets = entry?.sets?.count { !it.isWarmup } ?: 0
                content?.previous?.get(entry?.exercise?.id)?.setFor(workingSets) ?: last
            }
            workouts.addSet(
                workoutExerciseId = workoutExerciseId,
                weightKg = seed?.weightKg ?: 0.0,
                reps = seed?.reps ?: 0,
                durationSeconds = seed?.durationSeconds ?: 0,
                distanceMeters = seed?.distanceMeters ?: 0.0,
                calories = seed?.calories ?: 0,
            )
        }
    }

    /** Copies a set (weight, reps and warm-up flag) to the end of its exercise. */
    fun onDuplicateSet(setId: Long) {
        viewModelScope.launch { workouts.duplicateSet(setId) }
    }

    /** A set that was just deleted, kept briefly so the screen can offer "Undo". [id] tells one deletion from the next. */
    data class DeletedSet(val id: Long, val workoutExerciseId: Long, val set: WorkoutSet)

    private val _deletedSet = MutableStateFlow<DeletedSet?>(null)
    val deletedSet: StateFlow<DeletedSet?> = _deletedSet.asStateFlow()
    private var deletions = 0L

    fun onDeleteSet(setId: Long) {
        val entry = (uiState.value as? ActiveWorkoutUiState.Content)
            ?.workout?.exercises?.firstOrNull { e -> e.sets.any { it.id == setId } }
        val set = entry?.sets?.firstOrNull { it.id == setId }
        viewModelScope.launch {
            workouts.deleteSet(setId)
            if (entry != null && set != null) _deletedSet.value = DeletedSet(++deletions, entry.id, set)
        }
    }

    /** Puts the last deleted set back. */
    fun onUndoDeleteSet() {
        val deleted = _deletedSet.value ?: return
        _deletedSet.value = null
        viewModelScope.launch { workouts.restoreSet(deleted.workoutExerciseId, deleted.set) }
    }

    /** The "Undo" offer for deletion [id] timed out or was dismissed. A newer deletion is left alone. */
    fun onDeletedSetDismissed(id: Long) {
        _deletedSet.update { if (it?.id == id) null else it }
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

    /**
     * Saves the typed cardio values: time in minutes, distance in the user's distance unit (km or mi)
     * and calories. As with [onSetValuesChange], each field is judged on its own and text that is not
     * a valid number leaves what is stored alone.
     */
    fun onCardioValuesChange(setId: Long, minutesText: String, distanceText: String, caloriesText: String) {
        viewModelScope.launch {
            val unit = settings.weightUnit.first()
            val seconds = NumberText.parseMinutes(minutesText)
            val meters = NumberText.parseDistanceMeters(distanceText, unit)
            val calories = NumberText.parseCalories(caloriesText)
            if (seconds == null && meters == null && calories == null) return@launch
            val stored = currentSet(setId) ?: return@launch
            workouts.updateSetCardioValues(
                setId = setId,
                durationSeconds = seconds ?: stored.durationSeconds,
                distanceMeters = meters ?: stored.distanceMeters,
                calories = calories ?: stored.calories,
            )
        }
    }

    fun onToggleWarmup(set: WorkoutSet) {
        viewModelScope.launch { workouts.setSetWarmup(set.id, !set.isWarmup) }
    }

    /**
     * Ticks or unticks a set. Ticking a set of a workout in progress starts the rest countdown
     * (if the rest timer is switched on); unticking leaves a running countdown alone.
     */
    fun onToggleCompleted(set: WorkoutSet) {
        val completing = !set.isCompleted
        val content = uiState.value as? ActiveWorkoutUiState.Content
        val inProgress = content?.workout?.isFinished == false
        // A treadmill run or a bike ride is one long effort, so there is nothing to rest between.
        val tracking = content?.workout?.exercises?.firstOrNull { entry -> entry.sets.any { it.id == set.id } }
            ?.exercise?.tracking
        val restsBetweenSets = tracking != TrackingType.CARDIO
        viewModelScope.launch {
            workouts.setSetCompleted(set.id, completing)
            if (completing && inProgress && restsBetweenSets) {
                val rest = settings.restTimer.first()
                if (rest.enabled) restTimer.start(rest.seconds)
            }
        }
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

    private fun restUiFlow(state: RestTimerState): Flow<RestTimerUiState> = when (state) {
        RestTimerState.Idle -> flowOf(RestTimerUiState.Hidden)
        RestTimerState.Finished -> flowOf(RestTimerUiState.Finished)
        is RestTimerState.Running -> flow {
            while (true) {
                val remaining = (state.endsAtMillis - clock.nowMillis()).coerceAtLeast(0L)
                emit(RestTimerUiState.Running(remaining, state.totalMillis))
                delay(REST_TICK_MILLIS)
            }
        }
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
        private const val REST_TICK_MILLIS = 250L
    }
}
