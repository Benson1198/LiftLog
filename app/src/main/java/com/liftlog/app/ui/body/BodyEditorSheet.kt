package com.liftlog.app.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AssistChip
import com.liftlog.app.ui.components.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.ui.components.ConfirmDialog
import com.liftlog.app.ui.theme.Spacing
import com.liftlog.app.ui.units.shortLabelRes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.drop
import kotlin.math.floor

/**
 * Sheet for logging a new body weight reading or editing / deleting an existing one.
 * The weight field keeps its own text; [onSave] receives it when the user taps Save.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyEditorSheet(
    state: BodyEditorState,
    onDateChange: (LocalDate) -> Unit,
    onWeightEdited: () -> Unit,
    onSave: (weightText: String) -> Unit,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onDeleteDismiss: () -> Unit,
) {
    val weightState = rememberTextFieldState(state.initialWeightText)
    val currentOnWeightEdited by rememberUpdatedState(onWeightEdited)
    LaunchedEffect(weightState) {
        snapshotFlow { weightState.text.toString() }
            .drop(1) // The first value is the seed text, not an edit.
            .collect { currentOnWeightEdited() }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val unitLabel = stringResource(state.unit.shortLabelRes())

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // The form is short but the keyboard needs room, so always open fully.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = stringResource(
                    if (state.isEditing) R.string.body_editor_title_edit else R.string.body_editor_title_new,
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            AssistChip(
                onClick = { showDatePicker = true },
                label = { Text(text = dateLabel(state.date, state.today)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(R.string.body_date_label),
                        modifier = Modifier.size(18.dp),
                    )
                },
            )

            OutlinedTextField(
                state = weightState,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.body_field_weight)) },
                suffix = { Text(text = unitLabel) },
                isError = state.showError,
                supportingText = if (state.showError) {
                    {
                        Text(
                            text = stringResource(
                                R.string.body_error_invalid_weight,
                                maxWeightLabel(state, unitLabel),
                            ),
                        )
                    }
                } else {
                    null
                },
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = MaterialTheme.shapes.small,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            )

            if (state.replacesExisting) {
                Text(
                    text = stringResource(R.string.body_replaces_existing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                if (state.isEditing) {
                    TextButton(onClick = onDelete) {
                        Text(text = stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.action_cancel)) }
                    Button(onClick = { onSave(weightState.text.toString()) }) {
                        Text(text = stringResource(R.string.action_save))
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        ReadingDatePickerDialog(
            date = state.date,
            today = state.today,
            onConfirm = { picked ->
                onDateChange(picked)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (state.confirmingDelete) {
        ConfirmDialog(
            title = stringResource(R.string.body_delete_title),
            message = stringResource(R.string.body_delete_message, dateLabel(state.date, state.today)),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = onDeleteConfirm,
            onDismiss = onDeleteDismiss,
        )
    }
}

/** A date picker that does not allow days after [today]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingDatePickerDialog(
    date: LocalDate,
    today: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val todayMillis = remember(today) { today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = remember(today, todayMillis) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    } ?: onDismiss()
                },
            ) { Text(text = stringResource(R.string.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.action_cancel)) }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

/** The largest accepted reading, written in the user's unit, for the error message. */
@Composable
private fun maxWeightLabel(state: BodyEditorState, unitLabel: String): String {
    val max = floor(UnitConverter.fromKg(BodyViewModel.MAX_WEIGHT_KG, state.unit))
    return stringResource(R.string.value_with_unit, NumberText.formatWeight(max), unitLabel)
}