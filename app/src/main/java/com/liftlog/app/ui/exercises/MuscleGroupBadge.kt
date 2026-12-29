package com.liftlog.app.ui.exercises

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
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

private fun MuscleGroup.icon(): ImageVector = when (this) {
    MuscleGroup.CARDIO -> Icons.AutoMirrored.Filled.DirectionsRun
    MuscleGroup.FULL_BODY -> Icons.Filled.AccessibilityNew
    else -> Icons.Filled.FitnessCenter
}

private val BADGE_SIZE = 40.dp
private val ICON_SIZE = 22.dp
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
        Icon(imageVector = group.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(ICON_SIZE))
    }
}
