package com.liftlog.app.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.repository.RoutineRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class WorkoutsViewModel @Inject constructor(
    private val workouts: WorkoutRepository,
    routines: RoutineRepository,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<WorkoutsUiState> = workouts.observeActiveWorkout()
        .map { active -> if (active == null) WorkoutsUiState.Idle else WorkoutsUiState.Active(active) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = WorkoutsUiState.Loading,
        )

    val routinesState: StateFlow<RoutinesUiState> = routines.observeRoutines()
        .map<_, RoutinesUiState> { RoutinesUiState.Content(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = RoutinesUiState.Loading,
        )

    /** The numbers for the card at the top of the tab; null until the first load. */
    val homeStats: StateFlow<HomeStats?> = workouts.observeWorkoutSummaries()
        .map<_, HomeStats?> { finished -> HomeStatsCalculator.compute(finished, clock.today()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    private var starting = false

    /**
     * Starts a workout that repeats the newest finished one (same exercises and sets, nothing ticked)
     * and reports its id. If a workout is already in progress that one is reported instead.
     */
    fun onRepeatLast(onStarted: (workoutId: Long) -> Unit) {
        val last = homeStats.value?.last ?: return
        start(onStarted) { workouts.startWorkoutFromPrevious(last.id, clock.today()) }
    }

    /**
     * Starts a workout dated today and reports its id so the screen can open it. Taps that
     * arrive while a start is already under way are ignored.
     */
    fun onStartWorkout(onStarted: (workoutId: Long) -> Unit) = start(onStarted) { workouts.startWorkout(clock.today()) }

    /**
     * Starts a workout from routine [routineId] (named after it, with its exercises and target
     * sets) and reports its id. If a workout is already in progress that one is reported instead.
     */
    fun onStartRoutine(routineId: Long, onStarted: (workoutId: Long) -> Unit) =
        start(onStarted) { workouts.startWorkoutFromRoutine(routineId, clock.today()) }

    /** Runs [create] and reports the workout it returns; a null result (nothing was started) reports nothing. */
    private fun start(onStarted: (Long) -> Unit, create: suspend () -> Long?) {
        if (starting) return
        starting = true
        viewModelScope.launch {
            try {
                create()?.let(onStarted)
            } finally {
                starting = false
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
