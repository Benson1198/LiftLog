package com.liftlog.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.model.AppearanceSettings
import com.liftlog.app.domain.model.BackupError
import com.liftlog.app.domain.model.BackupResult
import com.liftlog.app.domain.model.BackupSummary
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.BackupRepository
import com.liftlog.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val backups: BackupRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _backup = MutableStateFlow(BackupUiState())
    val backup: StateFlow<BackupUiState> = _backup.asStateFlow()

    private val appearance = combine(settings.themeMode, settings.dynamicColor, settings.trueBlack, ::AppearanceSettings)

    val uiState: StateFlow<SettingsUiState> = combine(
        appearance,
        settings.weightUnit,
        settings.restTimer,
        settings.showWorkoutTime,
    ) { appearance, weightUnit, restTimer, showWorkoutTime ->
        SettingsUiState.Content(
            appearance = appearance,
            weightUnit = weightUnit,
            restTimer = restTimer,
            showWorkoutTime = showWorkoutTime,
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

    fun onTrueBlackChanged(enabled: Boolean) {
        viewModelScope.launch { settings.setTrueBlack(enabled) }
    }

    fun onWeightUnitSelected(unit: WeightUnit) {
        viewModelScope.launch { settings.setWeightUnit(unit) }
    }

    fun onShowWorkoutTimeChanged(show: Boolean) {
        viewModelScope.launch { settings.setShowWorkoutTime(show) }
    }

    fun onRestTimerEnabledChanged(enabled: Boolean) {
        viewModelScope.launch { settings.setRestTimerEnabled(enabled) }
    }

    /** Moves the default rest time by [deltaSeconds] (one step per tap), within the allowed range. */
    fun onRestSecondsStep(deltaSeconds: Int) {
        val current = (uiState.value as? SettingsUiState.Content)?.restTimer?.seconds ?: return
        viewModelScope.launch { settings.setRestSeconds(current + deltaSeconds) }
    }

    // --- Backup -------------------------------------------------------------------------------

    /** File name offered by the "save as" picker, such as `liftlog-backup-2026-12-29.json`. */
    fun suggestedBackupFileName(): String = "liftlog-backup-${clock.today()}.json"

    /** Writes a backup to the file the user picked. Ignored while another backup operation runs. */
    fun onExportTo(uri: String) = runBackupOperation(
        operation = { backups.export(uri) },
        success = BackupMessage::Exported,
        failure = BackupMessage::ExportFailed,
    )

    /** Replaces all data with the backup in the file the user picked (the screen asked them to confirm first). */
    fun onRestoreFrom(uri: String) = runBackupOperation(
        operation = { backups.restore(uri) },
        success = BackupMessage::Restored,
        failure = BackupMessage::RestoreFailed,
    )

    fun onBackupMessageShown() {
        _backup.update { it.copy(message = null) }
    }

    private fun runBackupOperation(
        operation: suspend () -> BackupResult,
        success: (BackupSummary) -> BackupMessage,
        failure: (BackupError) -> BackupMessage,
    ) {
        // Claim the busy flag atomically so a double tap cannot start two operations.
        var claimed = false
        _backup.update { state ->
            claimed = !state.isBusy
            if (claimed) state.copy(isBusy = true, message = null) else state
        }
        if (!claimed) return
        viewModelScope.launch {
            val message = when (val result = operation()) {
                is BackupResult.Success -> success(result.summary)
                is BackupResult.Failure -> failure(result.error)
            }
            _backup.value = BackupUiState(isBusy = false, message = message)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
