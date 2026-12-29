package com.liftlog.app.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.calc.ExerciseChartKind
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.Pace
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.ExerciseSession
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.ui.components.DateLineChart
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.units.distanceLabelRes
import com.liftlog.app.ui.units.shortLabelRes
import com.liftlog.app.ui.workouts.StatTile
import com.liftlog.app.ui.workouts.relativeDateText
import com.liftlog.app.ui.workouts.setText
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** One exercise's page: personal bests, a trend chart and its full history. */
@Composable
fun ExerciseDetailScreen(
    onBack: () -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val title = (uiState as? ExerciseDetailUiState.Content)?.exercise?.name.orEmpty()

    Scaffold(topBar = { LiftLogTopBar(title = title, onBack = onBack) }) { padding ->
        when (val state = uiState) {
            ExerciseDetailUiState.Loading -> Unit
            ExerciseDetailUiState.NotFound -> EmptyState(
                icon = Icons.Outlined.SearchOff,
                title = stringResource(R.string.exercise_detail_missing_title),
                body = stringResource(R.string.exercise_detail_missing_body),
                modifier = Modifier.padding(padding),
            )
            is ExerciseDetailUiState.Content -> if (state.hasHistory) {
                DetailContent(state, Modifier.padding(padding))
            } else {
                Column(modifier = Modifier.padding(padding)) {
                    DetailHeader(state, Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small))
                    EmptyState(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.exercise_detail_empty_title),
                        body = stringResource(R.string.exercise_detail_empty_body),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailContent(state: ExerciseDetailUiState.Content, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(Spacing.Medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        item { DetailHeader(state) }
        item { BestsSection(state) }
        item { TrendCard(state) }
        item {
            Text(
                text = stringResource(R.string.exercise_detail_history),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        items(state.sessions, key = { it.workoutId }) { session -> SessionCard(session, state) }
    }
}

@Composable
private fun DetailHeader(state: ExerciseDetailUiState.Content, modifier: Modifier = Modifier) {
    val exercise = state.exercise
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        MuscleGroupBadge(group = exercise.muscleGroup)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2)) {
        Text(
            text = stringResource(R.string.exercise_group_and_equipment, exercise.muscleGroup.label(), stringResource(exercise.equipment.labelRes())),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val stats = state.stats
        if (stats.sessionCount > 0) {
            val last = stats.lastDate
            Text(
                text = pluralStringResource(R.plurals.exercise_detail_summary, stats.sessionCount, stats.sessionCount, stats.setCount) +
                    if (last != null) stringResource(R.string.previous_cardio_separator) + stringResource(R.string.exercise_detail_last, relativeDateText(last, state.today)) else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        }
    }
}

@Composable
private fun BestsSection(state: ExerciseDetailUiState.Content) {
    val stats = state.stats
    val withUnit = R.string.value_with_unit
    val tiles = mutableListOf<Pair<String, String>>()
    when (state.exercise.tracking) {
        TrackingType.WEIGHT_REPS -> {
            val kg = stringResource(state.unit.shortLabelRes())
            tiles += stringResource(R.string.best_heaviest) to stringResource(withUnit, NumberText.formatWeight(UnitConverter.fromKg(stats.heaviestKg, state.unit)), kg)
            tiles += stringResource(R.string.best_one_rep_max) to stringResource(withUnit, NumberText.formatWeight(UnitConverter.fromKg(stats.bestOneRepMaxKg, state.unit)), kg)
            tiles += stringResource(R.string.best_most_reps) to NumberFormat.getIntegerInstance().format(stats.mostReps)
        }
        TrackingType.CARDIO -> {
            if (stats.longestDistanceMeters > 0.0) {
                tiles += stringResource(R.string.best_distance) to stringResource(
                    withUnit,
                    NumberText.formatWeight(UnitConverter.metersToDistance(stats.longestDistanceMeters, state.unit)),
                    stringResource(state.unit.distanceLabelRes()),
                )
            }
            if (stats.longestSeconds > 0) {
                tiles += stringResource(R.string.best_time) to stringResource(withUnit, NumberText.minutesFieldText(stats.longestSeconds), stringResource(R.string.unit_min_short))
            }
            stats.bestPaceSecondsPerKm?.let { pace ->
                tiles += stringResource(R.string.best_pace) to stringResource(
                    R.string.pace_value,
                    Pace.format(Pace.perUnit(pace, state.unit)),
                    stringResource(state.unit.distanceLabelRes()),
                )
            }
            if (stats.mostCalories > 0) {
                tiles += stringResource(R.string.best_calories) to stringResource(withUnit, NumberFormat.getIntegerInstance().format(stats.mostCalories), stringResource(R.string.unit_kcal_short))
            }
        }
        TrackingType.TIME_SKIPS -> {
            if (stats.mostReps > 0) tiles += stringResource(R.string.best_skips) to NumberFormat.getIntegerInstance().format(stats.mostReps)
            if (stats.longestSeconds > 0) {
                tiles += stringResource(R.string.best_time) to stringResource(withUnit, NumberText.minutesFieldText(stats.longestSeconds), stringResource(R.string.unit_min_short))
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        tiles.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                pair.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrendCard(state: ExerciseDetailUiState.Content) {
    val name = stringResource(
        when (state.chartKind) {
            ExerciseChartKind.ONE_REP_MAX -> R.string.chart_one_rep_max
            ExerciseChartKind.DISTANCE -> R.string.chart_distance
            ExerciseChartKind.TIME -> R.string.chart_time
            ExerciseChartKind.SKIPS -> R.string.chart_skips
        },
    )
    val unit = when (state.chartKind) {
        ExerciseChartKind.ONE_REP_MAX -> stringResource(state.unit.shortLabelRes())
        ExerciseChartKind.DISTANCE -> stringResource(state.unit.distanceLabelRes())
        ExerciseChartKind.TIME -> stringResource(R.string.unit_min_short)
        ExerciseChartKind.SKIPS -> null
    }
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = if (unit != null) stringResource(R.string.chart_title_with_unit, name, unit) else name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (state.chartPoints.size < 2) {
                Text(
                    text = stringResource(R.string.chart_need_more),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val description = stringResource(R.string.progress_chart_cd, name, state.exercise.name, state.chartPoints.size)
                DateLineChart(
                    points = state.chartPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CHART_HEIGHT)
                        .semantics { contentDescription = description },
                )
            }
        }
    }
}

@Composable
private fun SessionCard(session: ExerciseSession, state: ExerciseDetailUiState.Content) {
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2),
        ) {
            Text(
                text = session.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            // Plain loop: composable calls are not allowed inside a non-inline lambda such as joinToString's.
            for ((index, set) in session.sets.withIndex()) {
                Text(
                    text = stringResource(R.string.exercise_detail_set_line, index + 1, setText(set, state.exercise.tracking, state.unit)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private val CHART_HEIGHT = 220.dp
