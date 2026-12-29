package com.liftlog.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.domain.model.AppearanceSettings
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        settings.themeMode,
        settings.dynamicColor,
        settings.weightUnit,
        settings.restTimer,
    ) { themeMode, dynamicColor, weightUnit, restTimer ->
        SettingsUiState.Content(
            appearance = AppearanceSettings(themeMode, dynamicColor),
            weightUnit = weightUnit,
            restTimer = restTimer,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SettingsUiState.Loading,
    )

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun onDynamicColorChanged(enabled: Boolean) {
        viewModelScope.launch { settings.setDynamicColor(enabled) }
    }

    fun onWeightUnitSelected(unit: WeightUnit) {
        viewModelScope.launch { settings.setWeightUnit(unit) }
    }

    fun onRestTimerEnabledChanged(enabled: Boolean) {
        viewModelScope.launch { settings.setRestTimerEnabled(enabled) }
    }

    /** Moves the default rest time by [deltaSeconds] (one step per tap), within the allowed range. */
    fun onRestSecondsStep(deltaSeconds: Int) {
        val current = (uiState.value as? SettingsUiState.Content)?.restTimer?.seconds ?: return
        viewModelScope.launch { settings.setRestSeconds(current + deltaSeconds) }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
