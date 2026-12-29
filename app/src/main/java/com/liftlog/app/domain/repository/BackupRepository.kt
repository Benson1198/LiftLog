package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.BackupResult

/**
 * Whole-database backup to a file the user picks with the system file picker.
 * Files are named by the document URI string the picker returned (no storage permission needed).
 */
interface BackupRepository {
    /** Writes every exercise, routine, workout, set, body weight and record to the file as JSON. */
    suspend fun export(uri: String): BackupResult

    /**
     * Replaces ALL data in the app with the contents of the backup file. The file is checked
     * completely first and the swap happens in one transaction, so a bad file changes nothing.
     */
    suspend fun restore(uri: String): BackupResult
}
