package com.liftlog.app.domain.model

/** How much a backup holds (what was exported, or what a restore brought back). */
data class BackupSummary(
    val exercises: Int,
    val routines: Int,
    val workouts: Int,
    val sets: Int,
    val bodyWeights: Int,
)

enum class BackupError {
    /** The file is not JSON, or is not a LiftLog backup. */
    NOT_A_BACKUP,

    /** The backup was made by a newer version of the app than this one. */
    NEWER_VERSION,

    /** It is a LiftLog backup but incomplete or inconsistent (missing data, broken references). */
    DAMAGED,

    /** The file could not be opened, read or written. */
    FILE_ACCESS,
}

sealed interface BackupResult {
    data class Success(val summary: BackupSummary) : BackupResult

    data class Failure(val error: BackupError) : BackupResult
}
