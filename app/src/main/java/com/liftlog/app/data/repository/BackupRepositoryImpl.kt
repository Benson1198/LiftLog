package com.liftlog.app.data.repository

import android.content.Context
import android.net.Uri
import com.liftlog.app.data.backup.BackupFormatException
import com.liftlog.app.data.backup.BackupJson
import com.liftlog.app.data.db.dao.BackupDao
import com.liftlog.app.domain.model.BackupError
import com.liftlog.app.domain.model.BackupResult
import com.liftlog.app.domain.repository.BackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Backup and restore through the Storage Access Framework: the system file picker hands over a
 * document URI and the app reads or writes it through the content resolver, so no storage
 * permission is needed.
 */
@Singleton
class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: BackupDao,
    private val clock: Clock,
) : BackupRepository {

    override suspend fun export(uri: String): BackupResult = withContext(Dispatchers.IO) {
        try {
            // "wt" truncates: exporting over an existing file must not leave old bytes at the end.
            val output = context.contentResolver.openOutputStream(Uri.parse(uri), "wt")
                ?: return@withContext BackupResult.Failure(BackupError.FILE_ACCESS)
            output.use { exportTo(it) }
        } catch (e: IOException) {
            BackupResult.Failure(BackupError.FILE_ACCESS)
        } catch (e: SecurityException) {
            BackupResult.Failure(BackupError.FILE_ACCESS)
        }
    }

    override suspend fun restore(uri: String): BackupResult = withContext(Dispatchers.IO) {
        try {
            val input = context.contentResolver.openInputStream(Uri.parse(uri))
                ?: return@withContext BackupResult.Failure(BackupError.FILE_ACCESS)
            input.use { restoreFrom(it) }
        } catch (e: IOException) {
            BackupResult.Failure(BackupError.FILE_ACCESS)
        } catch (e: SecurityException) {
            BackupResult.Failure(BackupError.FILE_ACCESS)
        }
    }

    /** Writes a backup to [output] (the caller closes it). Public for tests; the app goes through [export]. */
    suspend fun exportTo(output: OutputStream): BackupResult {
        val data = dao.snapshot()
        val text = BackupJson.encode(data, exportedAtMillis = clock.nowMillis())
        output.write(text.toByteArray(Charsets.UTF_8))
        output.flush()
        return BackupResult.Success(data.summary())
    }

    /** Replaces all data with the backup read from [input]. Nothing changes unless the whole file is valid. */
    suspend fun restoreFrom(input: InputStream): BackupResult {
        val data = try {
            BackupJson.decode(input.readBytes().toString(Charsets.UTF_8))
        } catch (e: BackupFormatException) {
            return BackupResult.Failure(e.error)
        }
        dao.replaceAll(data)
        return BackupResult.Success(data.summary())
    }
}
