package com.liftlog.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Fallback palettes (used when dynamic color is unavailable, i.e. Android 11 and below).
 *
 * Look: neutral charcoal surfaces with outlined cards and rounded fields, a blue primary
 * (timers, selection), an amber accent (warm-ups, personal records) and a green "done"
 * color. Green and amber are exposed through [LiftLogExtendedColors] because Material 3
 * has no semantic slots for them.
 */
internal val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF4C9AF0),
    onPrimary = Color(0xFF00203F),
    primaryContainer = Color(0xFF1F3F66),
    onPrimaryContainer = Color(0xFFD3E4FF),
    secondary = Color(0xFFB4BCC8),
    onSecondary = Color(0xFF1E252E),
    secondaryContainer = Color(0xFF353B45),
    onSecondaryContainer = Color(0xFFDDE3EC),
    tertiary = Color(0xFFF0A81C),
    onTertiary = Color(0xFF3A2600),
    tertiaryContainer = Color(0xFF2E2415),
    onTertiaryContainer = Color(0xFFF0A81C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF181818),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF181818),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFA0A0A0),
    outline = Color(0xFF6A6A6A),
    outlineVariant = Color(0xFF3A3A3A),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF262626),
    inversePrimary = Color(0xFF1F5FB0),
    surfaceTint = Color(0xFF4C9AF0),
    surfaceDim = Color(0xFF131313),
    surfaceBright = Color(0xFF383838),
    surfaceContainerLowest = Color(0xFF111111),
    surfaceContainerLow = Color(0xFF1E1E1E),
    surfaceContainer = Color(0xFF242424),
    surfaceContainerHigh = Color(0xFF2B2B2B),
    surfaceContainerHighest = Color(0xFF333333),
)

internal val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF1B63BF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001C3B),
    secondary = Color(0xFF545F70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E3F8),
    onSecondaryContainer = Color(0xFF111C2B),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFEBCC),
    onTertiaryContainer = Color(0xFF6B4500),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF5F5F5),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFF5F5F5),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF5A5A5A),
    outline = Color(0xFF7A7A7A),
    outlineVariant = Color(0xFFD0D0D0),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2B2B2B),
    inverseOnSurface = Color(0xFFF0F0F0),
    inversePrimary = Color(0xFF9FC8FF),
    surfaceTint = Color(0xFF1B63BF),
    surfaceDim = Color(0xFFDADADA),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEFEFEF),
    surfaceContainerHighest = Color(0xFFE6E6E6),
)

internal val DarkExtendedColors = LiftLogExtendedColors(
    success = Color(0xFF16A34A),
    onSuccess = Color(0xFFFFFFFF),
    warmup = Color(0xFFF0A81C),
    warmupContainer = Color(0xFF2E2415),
    personalRecord = Color(0xFFF0A81C),
    personalRecordContainer = Color(0xFF2E2415),
    groupAccents = listOf(
        Color(0xFFE57373), Color(0xFF64B5F6), Color(0xFFFFB74D), Color(0xFF81C784), Color(0xFFBA68C8),
        Color(0xFF4DB6AC), Color(0xFFF06292), Color(0xFFDCE775), Color(0xFF4DD0E1), Color(0xFFA1887F),
    ),
)

internal val LightExtendedColors = LiftLogExtendedColors(
    success = Color(0xFF15803D),
    onSuccess = Color(0xFFFFFFFF),
    warmup = Color(0xFF8A5A00),
    warmupContainer = Color(0xFFFFEBCC),
    personalRecord = Color(0xFF8A5A00),
    personalRecordContainer = Color(0xFFFFEBCC),
    groupAccents = listOf(
        Color(0xFFC62828), Color(0xFF1565C0), Color(0xFFE65100), Color(0xFF2E7D32), Color(0xFF6A1B9A),
        Color(0xFF00796B), Color(0xFFAD1457), Color(0xFF827717), Color(0xFF00838F), Color(0xFF6D4C41),
    ),
)
