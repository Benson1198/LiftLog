package com.liftlog.app.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.liftlog.app.domain.calc.NumberText
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** One chart point: a day and its value, already in the unit shown to the user. */
data class DatedValue(
    val date: LocalDate,
    val value: Double,
)

/**
 * A line chart of one value per day. X is the date (as an epoch day), Y is [DatedValue.value].
 * Colors come from the Material theme so the chart follows light, dark and dynamic color.
 */
@Composable
fun DateLineChart(
    points: List<DatedValue>,
    modifier: Modifier = Modifier,
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(points) {
        if (points.isNotEmpty()) {
            modelProducer.runTransaction {
                lineModel {
                    series(
                        x = points.map { it.date.toEpochDay() },
                        y = points.map { it.value },
                    )
                }
            }
        }
    }

    val dateFormat = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }
    val xFormatter = remember(dateFormat) {
        CartesianValueFormatter { _, value, _ -> LocalDate.ofEpochDay(value.toLong()).format(dateFormat) }
    }
    val yFormatter = remember { CartesianValueFormatter { _, value, _ -> NumberText.formatWeight(value) } }

    val yRange = remember(points) { chartYRange(points.map { it.value }) }

    ProvideVicoTheme(rememberM3VicoTheme()) {
        val lineColor = MaterialTheme.colorScheme.primary
        val line = LineCartesianLayer.rememberLine(
            fill = LineCartesianLayer.LineFill.single(Fill(lineColor)),
            pointProvider = LineCartesianLayer.PointProvider.single(
                LineCartesianLayer.Point(rememberShapeComponent(fill = Fill(lineColor), shape = CircleShape)),
            ),
        )
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = LineCartesianLayer.LineProvider.series(line),
                    rangeProvider = CartesianLayerRangeProvider.fixed(minY = yRange.start, maxY = yRange.endInclusive),
                ),
                startAxis = VerticalAxis.rememberStart(valueFormatter = yFormatter),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter),
            ),
            modelProducer = modelProducer,
            modifier = modifier,
            // Show the whole range at once. Vico's default keeps a fixed spacing between points
            // and starts scrolled to the oldest one, which hides the latest readings.
            scrollState = rememberVicoScrollState(scrollEnabled = false),
            zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        )
    }
}

/**
 * The Y range to draw for [values]: the data with some breathing room, never below zero,
 * snapped outwards to round numbers so the axis labels land on 5s, 10s, 50s and so on.
 *
 * Strength charts read better zoomed to the data than anchored at zero. A single value (or
 * all-equal values) still gets a visible band around it.
 */
internal fun chartYRange(values: List<Double>): ClosedFloatingPointRange<Double> {
    if (values.isEmpty()) return 0.0..1.0
    val min = values.min()
    val max = values.max()
    val padding = maxOf((max - min) * RANGE_PADDING_FRACTION, max * MIN_PADDING_FRACTION, MIN_PADDING_ABSOLUTE)
    val low = maxOf(0.0, min - padding)
    val high = max + padding
    val step = niceStep((high - low) / TARGET_LABEL_INTERVALS)
    return (floor(low / step) * step)..(ceil(high / step) * step)
}

/** The smallest of 1, 2, 5 or 10 times a power of ten that is at least [rawStep]. */
private fun niceStep(rawStep: Double): Double {
    val magnitude = 10.0.pow(floor(log10(rawStep)))
    val normalized = rawStep / magnitude
    val nice = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * magnitude
}

private const val RANGE_PADDING_FRACTION = 0.2
private const val MIN_PADDING_FRACTION = 0.05
private const val MIN_PADDING_ABSOLUTE = 1.0
private const val TARGET_LABEL_INTERVALS = 4.0