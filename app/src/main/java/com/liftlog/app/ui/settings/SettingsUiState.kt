package com.liftlog.app.ui.settings

import com.liftlog.app.domain.model.AppearanceSettings
import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.WeightUnit

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Content(
        val appearance: AppearanceSettings,
        val weightUnit: WeightUnit,
        val restTimer: RestTimerSettings = RestTimerSettings(),
        val showWorkoutTime: Boolean = false,
    ) : SettingsUiState
}
