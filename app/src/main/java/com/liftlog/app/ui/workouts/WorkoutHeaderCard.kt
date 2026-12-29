package com.liftlog.app.ui.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Top card of the workout screen: state label, name, elapsed time (only when [showTime]) and date.
 * [elapsedMillis] is a [State] so only this card redraws each second.
 */
@Composable
fun WorkoutHeaderCard(
    workout: Workout,
    today: LocalDate,
    showTime: Boolean,
    elapsedMillis: State<Long>,
    onRenameClick: () -> Unit,
    onDateClick: () -> Unit,
) {
    OutlinedSurfaceCard {
        Column(
            modifier = Modifier.padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (workout.isFinished) R.string.workout_label_finished else R.string.workout_label_active,
                        ).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // The tap target for renaming is at least 48dp tall; the text sits centered in it.
                    Box(
                        modifier = Modifier
                            .heightIn(min = Spacing.MinTouchTarget)
                            .clickable(
                                onClickLabel = stringResource(R.string.workout_rename),
                                onClick = onRenameClick,
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = workout.name ?: stringResource(R.string.workout_default_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (showTime) {
                    val elapsedText = formatElapsed(elapsedMillis.value)
                    val elapsedDescription = stringResource(R.string.workout_elapsed_cd, elapsedText)
                    Text(
                        text = elapsedText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { contentDescription = elapsedDescription },
                    )
                }
            }
            AssistChip(
                onClick = onDateClick,
                label = { Text(text = dateLabel(workout.date, today)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(R.string.workout_change_date),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}

/** "Today" for today's date, otherwise a localized medium date such as "Dec 28, 2026". */
@Composable
private fun dateLabel(date: LocalDate, today: LocalDate): String =
    if (date == today) {
        stringResource(R.string.workout_date_today)
    } else {
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
