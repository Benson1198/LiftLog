package com.liftlog.app.ui.progress

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftlog.app.R
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ProgressMetric
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.units.shortLabelRes

@Composable
fun ProgressScreen(viewModel: ProgressViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(topBar = { LiftLogTopBar(stringResource(R.string.nav_progress)) }) { padding ->
        when (val state = uiState) {
            ProgressUiState.Loading -> Unit
            ProgressUiState.Empty -> EmptyState(
                icon = Icons.AutoMirrored.Outlined.ShowChart,
                title = stringResource(R.string.progress_empty_title),
                body = stringResource(R.string.progress_empty_body),
                modifier = Modifier.padding(padding),
            )
            is ProgressUiState.Content -> ProgressContent(
                state = state,
                onExerciseSelected = viewModel::onExerciseSelected,
                onMetricSelected = viewModel::onMetricSelected,
                onRangeSelected = viewModel::onRangeSelected,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun ProgressContent(
    state: ProgressUiState.Content,
    onExerciseSelected: (Exercise) -> Unit,
    onMetricSelected: (ProgressMetric) -> Unit,
    onRangeSelected: (ProgressRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(Spacing.Medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        ExerciseSelector(
            exercises = state.exercises,
            selected = state.selected,
            onSelected = onExerciseSelected,
        )
        MetricChips(selected = state.metric, onSelected = onMetricSelected)
        RangeSelector(selected = state.range, onSelected = onRangeSelected)
        ChartCard(state = state)
    }
}

@Composable
private fun ExerciseSelector(
    exercises: List<Exercise>,
    selected: Exercise,
    onSelected: (Exercise) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedSurfaceCard(onClick = { expanded = true }) {
            Row(
                modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.progress_exercise_label).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = selected.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.progress_choose_exercise),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            exercises.forEach { exercise ->
                DropdownMenuItem(
                    text = { Text(text = exercise.name) },
                    onClick = {
                        expanded = false
                        onSelected(exercise)
                    },
                )
            }
        }
    }
}

@Composable
private fun MetricChips(
    selected: ProgressMetric,
    onSelected: (ProgressMetric) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        items(ProgressMetric.entries) { metric ->
            FilterChip(
                selected = metric == selected,
                onClick = { onSelected(metric) },
                label = { Text(text = stringResource(metric.labelRes())) },
            )
        }
    }
}

@Composable
private fun RangeSelector(
    selected: ProgressRange,
    onSelected: (ProgressRange) -> Unit,
) {
    val ranges = ProgressRange.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ranges.forEachIndexed { index, range ->
            SegmentedButton(
                selected = range == selected,
                onClick = { onSelected(range) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ranges.size),
                label = { Text(text = stringResource(range.labelRes())) },
            )
        }
    }
}

@Composable
private fun ChartCard(state: ProgressUiState.Content) {
    val unitLabel = stringResource(state.unit.shortLabelRes())
    val metricLabel = stringResource(state.metric.labelRes())
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = stringResource(R.string.progress_chart_title, metricLabel, unitLabel),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (state.points.isEmpty()) {
                Text(
                    text = stringResource(R.string.progress_no_data_in_range),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Spacing.Large),
                )
            } else {
                StatsRow(best = state.best, latest = state.latest, unit = state.unit)
                val description = stringResource(
                    R.string.progress_chart_cd,
                    metricLabel,
                    state.selected.name,
                    state.points.size,
                )
                ProgressChart(
                    points = state.points,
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
private fun StatsRow(
    best: Double?,
    latest: Double?,
    unit: WeightUnit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        Stat(label = R.string.progress_stat_best, value = best, unit = unit)
        Stat(label = R.string.progress_stat_latest, value = latest, unit = unit)
    }
}

@Composable
private fun Stat(
    @StringRes label: Int,
    value: Double?,
    unit: WeightUnit,
) {
    Column {
        Text(
            text = stringResource(label).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = if (value == null) {
                ""
            } else {
                stringResource(R.string.value_with_unit, NumberText.formatWeight(value), stringResource(unit.shortLabelRes()))
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@StringRes
private fun ProgressMetric.labelRes(): Int = when (this) {
    ProgressMetric.MAX_WEIGHT -> R.string.progress_metric_max_weight
    ProgressMetric.ESTIMATED_ONE_REP_MAX -> R.string.progress_metric_one_rep_max
    ProgressMetric.VOLUME -> R.string.progress_metric_volume
}

@StringRes
private fun ProgressRange.labelRes(): Int = when (this) {
    ProgressRange.ONE_MONTH -> R.string.progress_range_1m
    ProgressRange.THREE_MONTHS -> R.string.progress_range_3m
    ProgressRange.SIX_MONTHS -> R.string.progress_range_6m
    ProgressRange.ALL -> R.string.progress_range_all
}

private val CHART_HEIGHT = 260.dp
