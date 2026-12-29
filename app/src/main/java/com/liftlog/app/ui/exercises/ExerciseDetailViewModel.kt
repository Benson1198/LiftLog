package com.liftlog.app.ui.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.calc.ExerciseChartKind
import com.liftlog.app.domain.calc.ExerciseStatsCalculator
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.ExerciseRepository
import com.liftlog.app.domain.repository.ProgressRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.ui.components.DatedValue
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** One exercise's page: its personal bests, a trend chart and every workout it was done in. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exercises: ExerciseRepository,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    private val exerciseId: Long = checkNotNull(savedStateHandle[ARG_EXERCISE_ID]) { "exerciseId argument is required" }

    val uiState: StateFlow<ExerciseDetailUiState> = flow { emit(exercises.getExercise(exerciseId)) }
        .flatMapLatest<Exercise?, ExerciseDetailUiState> { exercise ->
            if (exercise == null) {
                flowOf(ExerciseDetailUiState.NotFound)
            } else {
                combine(progress.observeExerciseHistory(exerciseId), settings.weightUnit) { sessions, unit ->
                    val chart = ExerciseStatsCalculator.chart(sessions, exercise.tracking)
                    ExerciseDetailUiState.Content(
                        exercise = exercise,
                        unit = unit,
                        today = clock.today(),
                        stats = ExerciseStatsCalculator.stats(sessions),
                        chartKind = chart.kind,
                        chartPoints = chart.points.map { DatedValue(it.date, chartValue(chart.kind, it.value, unit)) },
                        sessions = sessions,
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ExerciseDetailUiState.Loading,
        )

    /** Stored value (kg, m, s or skips) to what the chart shows (kg/lb, km/mi, minutes or skips). */
    private fun chartValue(kind: ExerciseChartKind, value: Double, unit: WeightUnit): Double = when (kind) {
        ExerciseChartKind.ONE_REP_MAX -> UnitConverter.fromKg(value, unit)
        ExerciseChartKind.DISTANCE -> UnitConverter.metersToDistance(value, unit)
        ExerciseChartKind.TIME -> value / SECONDS_PER_MINUTE
        ExerciseChartKind.SKIPS -> value
    }

    companion object {
        const val ARG_EXERCISE_ID = "exerciseId"
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val SECONDS_PER_MINUTE = 60.0
    }
}
