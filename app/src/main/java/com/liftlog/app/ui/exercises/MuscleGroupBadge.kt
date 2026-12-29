package com.liftlog.app.ui.exercises

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.liftlog.app.R
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.ui.theme.extendedColors

/** Number of accent colors in the theme's palette. */
private const val PALETTE_SIZE = 10

/** Which palette slot a group uses: built-in groups by their position, user groups by a hash of their name. */
internal fun MuscleGroup.accentIndex(): Int {
    val builtIn = MuscleGroup.entries.indexOf(this)
    val raw = if (builtIn >= 0) builtIn else key.hashCode()
    return Math.floorMod(raw, PALETTE_SIZE)
}

/** The group's accent color from the current theme, so it follows light and dark mode. */
@Composable
fun MuscleGroup.accentColor(): Color = MaterialTheme.extendedColors.groupAccents[accentIndex()]

/** Drawable of the body figure with this built-in group highlighted; null for groups drawn with a stock icon. */
@DrawableRes
private fun MuscleGroup.figureRes(): Int? = when (this) {
    MuscleGroup.CHEST -> R.drawable.ic_muscle_chest
    MuscleGroup.BACK -> R.drawable.ic_muscle_back
    MuscleGroup.SHOULDERS -> R.drawable.ic_muscle_shoulders
    MuscleGroup.BICEPS -> R.drawable.ic_muscle_biceps
    MuscleGroup.TRICEPS -> R.drawable.ic_muscle_triceps
    MuscleGroup.FOREARMS -> R.drawable.ic_muscle_forearms
    MuscleGroup.QUADS -> R.drawable.ic_muscle_quads
    MuscleGroup.HAMSTRINGS -> R.drawable.ic_muscle_hamstrings
    MuscleGroup.GLUTES -> R.drawable.ic_muscle_glutes
    MuscleGroup.CALVES -> R.drawable.ic_muscle_calves
    MuscleGroup.ABS -> R.drawable.ic_muscle_abs
    MuscleGroup.FULL_BODY -> R.drawable.ic_muscle_full_body
    else -> null
}

/** Cardio gets a heart monitor, a group the user added gets a dumbbell. */
private fun MuscleGroup.fallbackIcon(): ImageVector =
    if (this == MuscleGroup.CARDIO) Icons.Filled.MonitorHeart else Icons.Filled.FitnessCenter

private val BADGE_SIZE = 48.dp
private val ICON_SIZE = 38.dp
private const val TINT_ALPHA = 0.16f

/** A round badge with the group's icon in its accent color. Decorative: the group's name sits next to it. */
@Composable
fun MuscleGroupBadge(group: MuscleGroup, modifier: Modifier = Modifier) {
    val accent = group.accentColor()
    Box(
        modifier = modifier
            .size(BADGE_SIZE)
            .background(accent.copy(alpha = TINT_ALPHA), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val figure = group.figureRes()
        if (figure != null) {
            Icon(painter = painterResource(figure), contentDescription = null, tint = accent, modifier = Modifier.size(ICON_SIZE))
        } else {
            Icon(imageVector = group.fallbackIcon(), contentDescription = null, tint = accent, modifier = Modifier.size(ICON_SIZE))
        }
    }
}
