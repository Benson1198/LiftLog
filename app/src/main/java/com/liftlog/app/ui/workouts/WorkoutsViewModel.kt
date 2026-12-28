package com.liftlog.app.ui.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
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
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<WorkoutsUiState> = workouts.observeActiveWorkout()
        .map { active -> if (active == null) WorkoutsUiState.Idle else WorkoutsUiState.Active(active) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = WorkoutsUiState.Loading,
        )

    /** Starts a workout dated today and reports its id so the screen can open it. */
    fun onStartWorkout(onStarted: (workoutId: Long) -> Unit) {
        viewModelScope.launch {
            onStarted(workouts.startWorkout(clock.today()))
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
