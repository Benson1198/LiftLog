package com.liftlog.app.ui.workouts

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.liftlog.app.R
import com.liftlog.app.domain.calc.NumberText
import com.liftlog.app.domain.calc.UnitConverter
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.ui.units.distanceLabelRes
import com.liftlog.app.ui.units.shortLabelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

/** Most sets listed in the hint; a longer list ends with "…". */
private const val MAX_SETS_SHOWN = 4

/** Days up to which the hint says "3 days ago" instead of giving the date. */
private const val RELATIVE_DAYS = 6

/** "Last time · yesterday: 80 kg × 8, 80 kg × 8, 82.5 kg × 6". */
@Composable
fun previousHintText(
    previous: PreviousPerformance,
    tracking: TrackingType,
    unit: WeightUnit,
    today: LocalDate,
): String {
    val whenText = relativeDateText(previous.date, today)
    // Plain loops: composable calls are not allowed inside a non-inline lambda such as joinToString's.
    val parts = mutableListOf<String>()
    for (set in previous.sets.take(MAX_SETS_SHOWN)) parts += setText(set, tracking, unit)
    var sets = parts.joinToString(stringResource(R.string.previous_sets_separator))
    if (previous.sets.size > MAX_SETS_SHOWN) sets += stringResource(R.string.previous_more)
    return stringResource(R.string.previous_hint, whenText, sets)
}

@Composable
internal fun relativeDateText(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(date, today).toInt()
    return when {
        days <= 0 -> stringResource(R.string.previous_when_today)
        days == 1 -> stringResource(R.string.previous_when_yesterday)
        days <= RELATIVE_DAYS -> pluralStringResource(R.plurals.previous_when_days_ago, days, days)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

@Composable
internal fun setText(set: WorkoutSet, tracking: TrackingType, unit: WeightUnit): String {
    val withUnit = R.string.value_with_unit
    return when (tracking) {
        TrackingType.WEIGHT_REPS -> stringResource(
            R.string.previous_set_weight_reps,
            stringResource(withUnit, NumberText.formatWeight(UnitConverter.fromKg(set.weightKg, unit)), stringResource(unit.shortLabelRes())),
            set.reps.toString(),
        )
        TrackingType.CARDIO -> {
            val pieces = mutableListOf<String>()
            if (set.durationSeconds > 0) {
                pieces += stringResource(withUnit, NumberText.minutesFieldText(set.durationSeconds), stringResource(R.string.unit_min_short))
            }
            if (set.distanceMeters > 0.0) {
                pieces += stringResource(withUnit, NumberText.distanceFieldText(set.distanceMeters, unit), stringResource(unit.distanceLabelRes()))
            }
            if (set.calories > 0) pieces += stringResource(withUnit, set.calories.toString(), stringResource(R.string.unit_kcal_short))
            pieces.joinToString(stringResource(R.string.previous_cardio_separator))
        }
        TrackingType.TIME_SKIPS -> {
            val pieces = mutableListOf<String>()
            if (set.durationSeconds > 0) {
                pieces += stringResource(withUnit, NumberText.minutesFieldText(set.durationSeconds), stringResource(R.string.unit_min_short))
            }
            if (set.reps > 0) pieces += stringResource(R.string.previous_skips, set.reps.toString())
            pieces.joinToString(stringResource(R.string.previous_cardio_separator))
        }
    }
}
