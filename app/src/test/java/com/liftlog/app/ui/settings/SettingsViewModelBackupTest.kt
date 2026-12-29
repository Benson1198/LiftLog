package com.liftlog.app.ui.settings

import com.liftlog.app.domain.model.BackupError
import com.liftlog.app.domain.model.BackupResult
import com.liftlog.app.domain.model.BackupSummary
import com.liftlog.app.domain.repository.BackupRepository
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakeSettingsRepository
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeBackupRepository : BackupRepository {
    val exported = mutableListOf<String>()
    val restored = mutableListOf<String>()
    var exportResult: BackupResult = BackupResult.Success(BackupSummary(1, 1, 3, 10, 2))
    var restoreResult: BackupResult = BackupResult.Success(BackupSummary(1, 1, 3, 10, 2))

    /** When set, the next operation waits for this before returning, so a test can look at the busy state. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun export(uri: String): BackupResult {
        exported += uri
        gate?.await()
        return exportResult
    }

    override suspend fun restore(uri: String): BackupResult {
        restored += uri
        gate?.await()
        return restoreResult
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelBackupTest {

    private lateinit var backups: FakeBackupRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        backups = FakeBackupRepository()
        viewModel = SettingsViewModel(
            settings = FakeSettingsRepository(),
            backups = backups,
            clock = FakeClock(todayDate = LocalDate.of(2026, 12, 29)),
        )
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the suggested file name carries today's date`() {
        assertEquals("liftlog-backup-2026-12-29.json", viewModel.suggestedBackupFileName())
    }

    @Test
    fun `exporting reports what was saved`() = runTest {
        viewModel.onExportTo("content://picked/1")

        assertEquals(listOf("content://picked/1"), backups.exported)
        val state = viewModel.backup.value
        assertFalse(state.isBusy)
        assertEquals(BackupMessage.Exported(BackupSummary(1, 1, 3, 10, 2)), state.message)
    }

    @Test
    fun `restoring reports what came back`() = runTest {
        viewModel.onRestoreFrom("content://picked/2")

        assertEquals(listOf("content://picked/2"), backups.restored)
        assertEquals(BackupMessage.Restored(BackupSummary(1, 1, 3, 10, 2)), viewModel.backup.value.message)
    }

    @Test
    fun `failures are reported with their reason`() = runTest {
        backups.restoreResult = BackupResult.Failure(BackupError.NEWER_VERSION)
        backups.exportResult = BackupResult.Failure(BackupError.FILE_ACCESS)

        viewModel.onRestoreFrom("content://x")
        assertEquals(BackupMessage.RestoreFailed(BackupError.NEWER_VERSION), viewModel.backup.value.message)

        viewModel.onExportTo("content://x")
        assertEquals(BackupMessage.ExportFailed(BackupError.FILE_ACCESS), viewModel.backup.value.message)
    }

    @Test
    fun `while one operation runs another is ignored and the screen is busy`() = runTest {
        val gate = CompletableDeferred<Unit>()
        backups.gate = gate

        viewModel.onExportTo("content://first")
        assertTrue(viewModel.backup.value.isBusy)

        viewModel.onRestoreFrom("content://second")
        viewModel.onExportTo("content://third")
        assertTrue("restore must not start during an export", backups.restored.isEmpty())
        assertEquals(listOf("content://first"), backups.exported)

        gate.complete(Unit)
        assertFalse(viewModel.backup.value.isBusy)
        assertTrue(viewModel.backup.value.message is BackupMessage.Exported)
    }

    @Test
    fun `a shown message is cleared`() = runTest {
        viewModel.onExportTo("content://x")

        viewModel.onBackupMessageShown()

        assertNull(viewModel.backup.value.message)
    }
}
