package com.liftlog.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * A month grid. Days with workouts get a dot, today gets a ring and the selected day a filled circle.
 * Weeks start on the first day of the week for the device locale.
 */
@Composable
fun CalendarMonthView(
    month: YearMonth,
    selectedDate: LocalDate?,
    today: LocalDate,
    datesWithWorkouts: Set<LocalDate>,
    onDateSelected: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek) }

    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeader(month = month, onPrevious = onPreviousMonth, onNext = onNextMonth)
        WeekdayLabels(firstDayOfWeek = firstDayOfWeek, locale = locale)
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                isSelected = date == selectedDate,
                                isToday = date == today,
                                workoutCount = if (date in datesWithWorkouts) 1 else 0,
                                onClick = { onDateSelected(date) },
                            )
                        } else {
                            Box(modifier = Modifier.height(DAY_CELL_HEIGHT))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val title = remember(month) { month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.history_previous_month),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.history_next_month),
            )
        }
    }
}

@Composable
private fun WeekdayLabels(
    firstDayOfWeek: DayOfWeek,
    locale: Locale,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (offset in 0 until DAYS_PER_WEEK) {
            val day = firstDayOfWeek.plus(offset.toLong())
            Text(
                text = day.getDisplayName(TextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = Spacing.Small / 2),
            )
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    workoutCount: Int,
    onClick: () -> Unit,
) {
    val dateText = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
    val description = if (workoutCount > 0) {
        pluralStringResource(R.plurals.history_day_with_workouts_cd, workoutCount, dateText, workoutCount)
    } else {
        dateText
    }
    val colors = MaterialTheme.colorScheme

    // The whole cell is the touch target (at least 48dp wide and 52dp tall) and carries the
    // accessibility description; the circle inside is only the visual marker.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(DAY_CELL_HEIGHT)
            .clip(RoundedCornerShape(DAY_CELL_CORNER))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(DAY_CIRCLE)
                .then(
                    when {
                        isSelected -> Modifier.background(colors.primary, CircleShape)
                        isToday -> Modifier.border(1.dp, colors.primary, CircleShape)
                        else -> Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) colors.onPrimary else colors.onSurface,
            )
        }
        // Reserve the dot's space on every day so rows keep an even height.
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(DOT_SIZE)
                .background(if (workoutCount > 0) colors.primary else Color.Transparent, CircleShape),
        )
    }
}

/** The weeks of [month] as rows of seven; days outside the month are null. */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_PER_WEEK) % DAYS_PER_WEEK
    val cells = List(leadingBlanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val padded = cells + List((DAYS_PER_WEEK - cells.size % DAYS_PER_WEEK) % DAYS_PER_WEEK) { null }
    return padded.chunked(DAYS_PER_WEEK)
}

private const val DAYS_PER_WEEK = 7
private val DAY_CELL_HEIGHT = 52.dp
private val DAY_CIRCLE = 40.dp
private val DAY_CELL_CORNER = 12.dp
private val DOT_SIZE = 6.dp
