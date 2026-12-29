package com.liftlog.app.ui.settings

import com.liftlog.app.domain.model.BackupError
import com.liftlog.app.domain.model.BackupSummary

/** State of the backup section: whether a file operation is running, and the result to tell the user about. */
data class BackupUiState(
    val isBusy: Boolean = false,
    val message: BackupMessage? = null,
)

sealed interface BackupMessage {
    data class Exported(val summary: BackupSummary) : BackupMessage

    data class Restored(val summary: BackupSummary) : BackupMessage

    data class ExportFailed(val error: BackupError) : BackupMessage

    data class RestoreFailed(val error: BackupError) : BackupMessage
}
