package com.liftlog.app.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.calc.ProgressCalculator
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.repository.ProgressRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.ui.components.DatedValue
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val selectedExerciseId = MutableStateFlow<Long?>(null)
    private val metric = MutableStateFlow(ProgressMetric.MAX_WEIGHT)
    private val range = MutableStateFlow(ProgressRange.THREE_MONTHS)

    val uiState: StateFlow<ProgressUiState> = progress.observeExercisesWithHistory()
        .flatMapLatest { exercises ->
            if (exercises.isEmpty()) flowOf(ProgressUiState.Empty) else content(exercises)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ProgressUiState.Loading,
        )

    fun onExerciseSelected(exercise: Exercise) {
        selectedExerciseId.value = exercise.id
    }

    fun onMetricSelected(newMetric: ProgressMetric) {
        metric.value = newMetric
    }

    fun onRangeSelected(newRange: ProgressRange) {
        range.value = newRange
    }

    /** The chart for the chosen exercise (the most recently trained one until the user picks). */
    private fun content(exercises: List<Exercise>): Flow<ProgressUiState> =
        selectedExerciseId.flatMapLatest { id ->
            val selected = exercises.firstOrNull { it.id == id } ?: exercises.first()
            combine(
                progress.observeSetPoints(selected.id),
                settings.weightUnit,
                metric,
                range,
            ) { sets, unit, metric, range ->
                val points = ProgressCalculator.series(sets, metric, range, clock.today())
                    .map { DatedValue(it.date, UnitConverter.fromKg(it.valueKg, unit)) }
                ProgressUiState.Content(
                    exercises = exercises,
                    selected = selected,
                    metric = metric,
                    range = range,
                    unit = unit,
                    points = points,
                )
            }
        }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
