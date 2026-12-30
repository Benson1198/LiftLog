package com.liftlog.app.ui.workouts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import com.liftlog.app.ui.components.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.model.RestTimerRules
import com.liftlog.app.ui.components.OutlinedSurfaceCard
import com.liftlog.app.ui.theme.Spacing

private val RingSize: Dp = 64.dp
private val RingStroke: Dp = 6.dp

/**
 * The rest countdown shown at the bottom of the workout screen: a blue ring with the time left,
 * -15 / +15 buttons and Skip. When the time is up it says so until dismissed.
 */
@Composable
fun RestTimerBar(
    state: RestTimerUiState,
    onAdjust: (deltaSeconds: Int) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state is RestTimerUiState.Hidden) return
    OutlinedSurfaceCard(modifier = modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.Small)) {
        Row(
            modifier = Modifier.padding(Spacing.Medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state) {
                is RestTimerUiState.Running -> {
                    Ring(fractionLeft = state.fractionLeft, text = formatElapsed(roundUpToSecond(state.remainingMillis)))
                    Column(modifier = Modifier.weight(1f)) {
                        RestLabel()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val step = RestTimerRules.STEP_SECONDS
                            val lessCd = stringResource(R.string.rest_less_cd, step)
                            val moreCd = stringResource(R.string.rest_more_cd, step)
                            TextButton(
                                onClick = { onAdjust(-step) },
                                modifier = Modifier.semantics { contentDescription = lessCd },
                            ) {
                                Text(text = stringResource(R.string.rest_less, step))
                            }
                            TextButton(
                                onClick = { onAdjust(step) },
                                modifier = Modifier.semantics { contentDescription = moreCd },
                            ) {
                                Text(text = stringResource(R.string.rest_more, step))
                            }
                        }
                    }
                    OutlinedButton(onClick = onSkip, shape = MaterialTheme.shapes.small) {
                        Text(text = stringResource(R.string.rest_skip))
                    }
                }
                RestTimerUiState.Finished -> {
                    Ring(fractionLeft = 0f, text = formatElapsed(0L))
                    Column(modifier = Modifier.weight(1f)) {
                        RestLabel()
                        Text(
                            text = stringResource(R.string.rest_over),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(onClick = onSkip, shape = MaterialTheme.shapes.small) {
                        Text(text = stringResource(R.string.rest_dismiss))
                    }
                }
                RestTimerUiState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun RestLabel() {
    Text(
        text = stringResource(R.string.rest_label).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Time left rounded up, so the display reads 00:01 until the very end rather than 00:00 a second early. */
private fun roundUpToSecond(millis: Long): Long = ((millis.coerceAtLeast(0L) + 999L) / 1_000L) * 1_000L

@Composable
private fun Ring(fractionLeft: Float, text: String) {
    val track = MaterialTheme.colorScheme.outlineVariant
    val progress = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.rest_ring_cd, text)
    Box(
        modifier = Modifier
            .size(RingSize)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(RingSize)) {
            val stroke = RingStroke.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = progress,
                startAngle = -90f,
                sweepAngle = 360f * fractionLeft,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(RingSize - RingStroke * 2),
            maxLines = 1,
            softWrap = false,
        )
    }
}
