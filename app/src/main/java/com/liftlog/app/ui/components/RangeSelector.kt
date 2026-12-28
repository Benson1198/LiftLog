package com.liftlog.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.domain.model.ProgressRange

/** The 1M / 3M / 6M / All selector shared by the charts. */
@Composable
fun RangeSelector(
    selected: ProgressRange,
    onSelected: (ProgressRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ranges = ProgressRange.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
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

@StringRes
private fun ProgressRange.labelRes(): Int = when (this) {
    ProgressRange.ONE_MONTH -> R.string.progress_range_1m
    ProgressRange.THREE_MONTHS -> R.string.progress_range_3m
    ProgressRange.SIX_MONTHS -> R.string.progress_range_6m
    ProgressRange.ALL -> R.string.progress_range_all
}