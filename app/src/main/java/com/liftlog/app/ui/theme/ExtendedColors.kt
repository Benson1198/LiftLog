package com.liftlog.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic colors that Material 3 has no slot for. Read them with
 * `MaterialTheme.extendedColors`, never hardcode colors in Composables.
 *
 * They are fixed per light/dark mode (not derived from dynamic color) so that
 * "done" is always green and warm-ups/PRs are always amber.
 */
@Immutable
data class LiftLogExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val warmup: Color,
    val warmupContainer: Color,
    val personalRecord: Color,
    val personalRecordContainer: Color,
    /** Accent colors that tell muscle groups apart; see `MuscleGroup.accentColor`. */
    val groupAccents: List<Color>,
)

internal val LocalExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

val MaterialTheme.extendedColors: LiftLogExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
