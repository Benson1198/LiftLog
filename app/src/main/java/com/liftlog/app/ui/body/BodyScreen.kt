package com.liftlog.app.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.MonitorWeight
import com.liftlog.app.ui.components.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.liftlog.app.domain.model.ProgressRange
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.components.DateLineChart
import com.liftlog.app.ui.components.EmptyState
import com.liftlog.app.ui.components.LiftLogTopBar
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.components.RangeSelector
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.units.shortLabelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs

@Composable
fun BodyScreen(viewModel: BodyViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { LiftLogTopBar(stringResource(R.string.nav_body)) },
        floatingActionButton = {
            if (uiState !is BodyUiState.Loading) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::onAddClick,
                    icon = {
                        // Decorative: the button text names the action.
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    },
                    text = { Text(text = stringResource(R.string.body_log_weight)) },
                )
            }
        },
    ) { padding ->
        when (val state = uiState) {
            BodyUiState.Loading -> Unit
            BodyUiState.Empty -> EmptyState(
                icon = Icons.Outlined.MonitorWeight,
                title = stringResource(R.string.body_empty_title),
                body = stringResource(R.string.body_empty_body),
                modifier = Modifier.padding(padding),
            )
            is BodyUiState.Content -> BodyContent(
                state = state,
                onRangeSelected = viewModel::onRangeSelected,
                onEntryClick = viewModel::onEntryClick,
                modifier = Modifier.padding(padding),
            )
        }
    }

    editor?.let { editorState ->
        BodyEditorSheet(
            state = editorState,
            onDateChange = viewModel::onDateChange,
            onWeightEdited = viewModel::onWeightEdited,
            onSave = viewModel::onSave,
            onDismiss = viewModel::onDismiss,
            onDelete = viewModel::onDeleteClick,
            onDeleteConfirm = viewModel::onDeleteConfirm,
            onDeleteDismiss = viewModel::onDeleteDismiss,
        )
    }
}

@Composable
private fun BodyContent(
    state: BodyUiState.Content,
    onRangeSelected: (ProgressRange) -> Unit,
    onEntryClick: (BodyEntryRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        // Leaves room so the last reading is not hidden behind the floating button.
        contentPadding = PaddingValues(start = Spacing.Medium, end = Spacing.Medium, top = Spacing.Medium, bottom = FAB_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        item(key = "chart") {
            ChartCard(state = state, onRangeSelected = onRangeSelected)
        }
        item(key = "readings-title") {
            Text(
                text = stringResource(R.string.body_readings_title).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.Small),
            )
        }
        items(items = state.entries, key = { it.id }) { entry ->
            ReadingRow(entry = entry, unit = state.unit, onClick = { onEntryClick(entry) })
        }
    }
}

@Composable
private fun ChartCard(
    state: BodyUiState.Content,
    onRangeSelected: (ProgressRange) -> Unit,
) {
    val unitLabel = stringResource(state.unit.shortLabelRes())
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = stringResource(R.string.body_chart_title, unitLabel),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            RangeSelector(selected = state.range, onSelected = onRangeSelected)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Stat(label = R.string.body_stat_latest, value = weightWithUnit(state.latest, unitLabel))
                state.change?.let { change ->
                    Stat(label = R.string.body_stat_change, value = changeWithUnit(change, unitLabel))
                }
            }
            if (state.points.isEmpty()) {
                Text(
                    text = stringResource(R.string.body_no_data_in_range),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Spacing.Large),
                )
            } else {
                val description = stringResource(R.string.body_chart_cd, state.points.size)
                DateLineChart(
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
private fun Stat(
    label: Int,
    value: String,
) {
    Column {
        Text(
            text = stringResource(label).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ReadingRow(
    entry: BodyEntryRow,
    unit: WeightUnit,
    onClick: () -> Unit,
) {
    val dateText = entry.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    val weightText = weightWithUnit(entry.weight, stringResource(unit.shortLabelRes()))
    val description = stringResource(R.string.body_reading_cd, dateText, weightText)
    OutlinedSurfaceCard(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = weightText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun weightWithUnit(value: Double, unitLabel: String): String =
    stringResource(R.string.value_with_unit, NumberText.formatWeight(value), unitLabel)

/** "+1.5 kg", "−0.8 kg" (with a real minus sign) or "0 kg" when nothing changed. */
@Composable
private fun changeWithUnit(change: Double, unitLabel: String): String {
    val rounded = NumberText.formatWeight(abs(change))
    val sign = when {
        rounded == "0" -> ""
        change > 0 -> "+"
        else -> MINUS_SIGN
    }
    return stringResource(R.string.value_change_with_unit, sign, rounded, unitLabel)
}

/** Shown for a reading's date in the editor: "Today" for today, otherwise a medium date. */
@Composable
internal fun dateLabel(date: LocalDate, today: LocalDate): String =
    if (date == today) {
        stringResource(R.string.workout_date_today)
    } else {
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }

private const val MINUS_SIGN = "\u2212"
private val CHART_HEIGHT = 220.dp
private val FAB_CLEARANCE = Spacing.ExtraLarge * 3
