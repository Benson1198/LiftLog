package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    /** Whether to use wallpaper-based colors on Android 12+. Off by default. */
    val dynamicColor: Flow<Boolean>

    /** Unit weights are shown and typed in. Kilograms by default. */
    val weightUnit: Flow<WeightUnit>

    /** Rest timer on/off (on by default) and its default length (90 seconds by default). */
    val restTimer: Flow<RestTimerSettings>

    /**
     * Whether the workout time is shown: the running clock on the workout screen and the
     * duration on History cards. Off by default.
     */
    val showWorkoutTime: Flow<Boolean>

    suspend fun setShowWorkoutTime(show: Boolean)

    suspend fun setRestTimerEnabled(enabled: Boolean)

    /** Saves the default rest time, limited to the allowed range. */
    suspend fun setRestSeconds(seconds: Int)

    suspend fun setThemeMode(mode: ThemeMode)

    /** Pure black dark theme for OLED screens. Off by default; only matters in dark mode. */
    val trueBlack: Flow<Boolean>

    /** False until the user has finished the first-run welcome screen. */
    val onboardingDone: Flow<Boolean>

    suspend fun setTrueBlack(enabled: Boolean)

    suspend fun setOnboardingDone()

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setWeightUnit(unit: WeightUnit)
}
