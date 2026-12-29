package com.liftlog.app.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

/** The choices offered on the first-run welcome screen. */
data class WelcomeUiState(
    val unit: WeightUnit = WeightUnit.KG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<WelcomeUiState> = combine(settings.weightUnit, settings.themeMode, ::WelcomeUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = WelcomeUiState(),
        )

    fun onUnitSelected(unit: WeightUnit) {
        viewModelScope.launch { settings.setWeightUnit(unit) }
    }

    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    /** Remembers that the welcome screen was seen, which takes the user into the app. */
    fun onGetStarted() {
        viewModelScope.launch { settings.setOnboardingDone() }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
