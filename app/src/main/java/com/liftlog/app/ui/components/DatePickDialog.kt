package com.liftlog.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.ui.theme.Spacing
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.filterNotNull

/**
 * A calendar pop-up where tapping a day is the whole interaction: [onPicked] is called as soon as
 * a date is chosen (nothing is pre-selected, so there is no OK button to hunt for). Cancel closes it.
 * [title] is shown above the calendar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(
    title: String,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    initialDisplayedMonth: LocalDate = LocalDate.now(),
) {
    val pickerState = rememberDatePickerState(
        initialDisplayedMonthMillis = initialDisplayedMonth.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        initialDisplayMode = DisplayMode.Picker,
    )
    LaunchedEffect(pickerState) {
        snapshotFlow { pickerState.selectedDateMillis }
            .filterNotNull()
            .collect { millis -> onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()) }
    }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        // No confirm button: choosing a day finishes the action.
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.action_cancel)) }
        },
    ) {
        DatePicker(
            state = pickerState,
            title = null,
            headline = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = Spacing.Large, end = Spacing.Large, top = Spacing.Small),
                )
            },
            showModeToggle = false,
        )
    }
}
