package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    /** Whether to use wallpaper-based colors on Android 12+. Off by default. */
    val dynamicColor: Flow<Boolean>

    /** Unit weights are shown and typed in. Kilograms by default. */
    val weightUnit: Flow<WeightUnit>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setWeightUnit(unit: WeightUnit)
}
