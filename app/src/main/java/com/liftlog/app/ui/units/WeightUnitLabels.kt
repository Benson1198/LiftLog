package com.liftlog.app.ui.units

import androidx.annotation.StringRes
import com.liftlog.app.R
import com.liftlog.app.domain.model.WeightUnit

/** "kg" or "lb". */
@StringRes
fun WeightUnit.shortLabelRes(): Int = when (this) {
    WeightUnit.KG -> R.string.unit_kg_short
    WeightUnit.LB -> R.string.unit_lb_short
}

/** "km" or "mi": the distance unit that goes with this weight unit. */
@StringRes
fun WeightUnit.distanceLabelRes(): Int = when (this) {
    WeightUnit.KG -> R.string.unit_km_short
    WeightUnit.LB -> R.string.unit_mi_short
}

/** "Kilograms (kg)" or "Pounds (lb)". */
@StringRes
fun WeightUnit.longLabelRes(): Int = when (this) {
    WeightUnit.KG -> R.string.settings_unit_kg
    WeightUnit.LB -> R.string.settings_unit_lb
}
