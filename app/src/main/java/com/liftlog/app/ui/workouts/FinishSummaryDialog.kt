package com.liftlog.app.ui.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.theme.extendedColors
import com.liftlog.app.ui.units.distanceLabelRes
import com.liftlog.app.ui.units.shortLabelRes
import java.text.NumberFormat

/** The "Workout complete" screen: what the session added up to, and any personal records. */
@Composable
fun FinishSummaryDialog(
    summary: FinishSummary,
    unit: WeightUnit,
    showDuration: Boolean,
    onDone: () -> Unit,
) {
    val stats = mutableListOf<Pair<String, String>>()
    val withUnit = R.string.value_with_unit
    if (showDuration) summary.durationMillis?.let { stats += stringResource(R.string.summary_duration) to formatElapsed(it) }
    stats += stringResource(R.string.summary_exercises) to summary.exerciseCount.toString()
    stats += stringResource(R.string.summary_sets) to summary.setCount.toString()
    if (summary.volumeKg > 0.0) {
        stats += stringResource(R.string.summary_volume) to stringResource(
            withUnit,
            NumberFormat.getIntegerInstance().format(Math.round(UnitConverter.fromKg(summary.volumeKg, unit))),
            stringResource(unit.shortLabelRes()),
        )
    }
    if (summary.distanceMeters > 0.0) {
        stats += stringResource(R.string.summary_distance) to stringResource(
            withUnit,
            NumberText.formatWeight(UnitConverter.metersToDistance(summary.distanceMeters, unit)),
            stringResource(unit.distanceLabelRes()),
        )
    }
    if (summary.timedSeconds > 0) {
        stats += stringResource(R.string.summary_timed) to stringResource(
            withUnit,
            NumberText.minutesFieldText(summary.timedSeconds),
            stringResource(R.string.unit_min_short),
        )
    }

    AlertDialog(
        onDismissRequest = onDone,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small / 2)) {
                Text(text = stringResource(R.string.summary_title))
                summary.name?.let { name ->
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                if (summary.isEmpty) {
                    Text(
                        text = stringResource(R.string.summary_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    stats.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                            pair.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    if (summary.recordCount > 0) RecordsBlock(summary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDone) { Text(text = stringResource(R.string.summary_done)) }
        },
    )
}

@Composable
internal fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
            .padding(Spacing.Medium - 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecordsBlock(summary: FinishSummary) {
    val extended = MaterialTheme.extendedColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(extended.personalRecordContainer, MaterialTheme.shapes.medium)
            .padding(Spacing.Medium - 4.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Decorative: the text next to it says what it means.
        Icon(imageVector = Icons.Filled.EmojiEvents, contentDescription = null, tint = extended.personalRecord)
        Column {
            Text(
                text = pluralStringResource(R.plurals.summary_records, summary.recordCount, summary.recordCount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = extended.personalRecord,
            )
            Text(
                text = summary.recordExercises.joinToString(stringResource(R.string.previous_sets_separator)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
