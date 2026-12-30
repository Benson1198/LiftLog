package com.liftlog.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Fallback palettes (used when dynamic color is unavailable, i.e. Android 11 and below).
 *
 * Look: playful and bold. A bright green primary, a blue secondary and an orange accent on
 * clean surfaces with thick outlines. Dark mode uses a deep blue-teal. Success, warm-up and
 * personal-record colors live in [LiftLogExtendedColors] because Material 3 has no slots for them.
 */
internal val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF58CC02),
    onPrimary = Color(0xFF0E2A00),
    primaryContainer = Color(0xFF244A0B),
    onPrimaryContainer = Color(0xFFBDF47F),
    secondary = Color(0xFF49C0F8),
    onSecondary = Color(0xFF00314A),
    secondaryContainer = Color(0xFF1D5A7E),
    onSecondaryContainer = Color(0xFFD9F1FF),
    tertiary = Color(0xFFFF9600),
    onTertiary = Color(0xFF3A1F00),
    tertiaryContainer = Color(0xFF3B2C12),
    onTertiaryContainer = Color(0xFFFFB84D),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF560000),
    errorContainer = Color(0xFF5C1D1D),
    onErrorContainer = Color(0xFFFFD9D9),
    background = Color(0xFF131F24),
    onBackground = Color(0xFFF1F7FB),
    surface = Color(0xFF131F24),
    onSurface = Color(0xFFF1F7FB),
    surfaceVariant = Color(0xFF26353D),
    onSurfaceVariant = Color(0xFFA9BAC3),
    outline = Color(0xFF63777F),
    outlineVariant = Color(0xFF37464F),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE8F0F4),
    inverseOnSurface = Color(0xFF1F2C34),
    inversePrimary = Color(0xFF3F9A00),
    surfaceTint = Color(0xFF58CC02),
    surfaceDim = Color(0xFF0F181C),
    surfaceBright = Color(0xFF2E3F49),
    surfaceContainerLowest = Color(0xFF0F181C),
    surfaceContainerLow = Color(0xFF18262D),
    surfaceContainer = Color(0xFF1F2C34),
    surfaceContainerHigh = Color(0xFF26353E),
    surfaceContainerHighest = Color(0xFF2E3F49),
)

internal val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF3F9A00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7F8B8),
    onPrimaryContainer = Color(0xFF1F4D00),
    secondary = Color(0xFF1A7FC4),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDF4FF),
    onSecondaryContainer = Color(0xFF0B5586),
    tertiary = Color(0xFFD26A00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFEBCC),
    onTertiaryContainer = Color(0xFF8A4600),
    error = Color(0xFFD92B2B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDFE0),
    onErrorContainer = Color(0xFF7A0000),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF3C3C3C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF3C3C3C),
    surfaceVariant = Color(0xFFF1F5F2),
    onSurfaceVariant = Color(0xFF666666),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0xFFE5E5E5),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF2B3A41),
    inverseOnSurface = Color(0xFFF1F7FB),
    inversePrimary = Color(0xFF58CC02),
    surfaceTint = Color(0xFF3F9A00),
    surfaceDim = Color(0xFFE9EEEA),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFBFA),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF4F6F4),
    surfaceContainerHighest = Color(0xFFEBEFEC),
)

internal val DarkExtendedColors = LiftLogExtendedColors(
    success = Color(0xFF58CC02),
    onSuccess = Color(0xFF0E2A00),
    warmup = Color(0xFFFF9600),
    warmupContainer = Color(0xFF3B2C12),
    personalRecord = Color(0xFFFFC800),
    personalRecordContainer = Color(0xFF3A3210),
    groupAccents = listOf(
        Color(0xFFFF4B4B), Color(0xFF1CB0F6), Color(0xFFFF9600), Color(0xFF58CC02), Color(0xFFCE82FF),
        Color(0xFF00CD9C), Color(0xFFFF86D0), Color(0xFFFFC800), Color(0xFF6F8CFF), Color(0xFFC49A6C),
    ),
)

internal val LightExtendedColors = LiftLogExtendedColors(
    success = Color(0xFF3F9A00),
    onSuccess = Color(0xFFFFFFFF),
    warmup = Color(0xFF9A5000),
    warmupContainer = Color(0xFFFFEBCC),
    personalRecord = Color(0xFF8A6A00),
    personalRecordContainer = Color(0xFFFFF3C2),
    groupAccents = listOf(
        Color(0xFFD92B2B), Color(0xFF1A7FC4), Color(0xFFD26A00), Color(0xFF3F9A00), Color(0xFF9B4FD0),
        Color(0xFF0A8F73), Color(0xFFC93A92), Color(0xFF8A6A00), Color(0xFF4A5FCC), Color(0xFF86603A),
    ),
)
