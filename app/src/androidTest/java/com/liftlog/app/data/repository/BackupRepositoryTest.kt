package com.liftlog.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.data.backup.sampleBackupData
import com.liftlog.app.data.db.LiftLogDatabase
import com.liftlog.app.data.db.createEmptyInMemoryDatabase
import com.liftlog.app.domain.model.BackupError
import com.liftlog.app.domain.model.BackupResult
import com.liftlog.app.domain.model.BackupSummary
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Backup and restore against real in-memory databases (the file-picker part is the content resolver's job). */
@RunWith(AndroidJUnit4::class)
class BackupRepositoryTest {

    private class FakeClock(var now: Long = 123_456L) : Clock {
        override fun nowMillis(): Long = now
    }

    private lateinit var source: LiftLogDatabase
    private lateinit var target: LiftLogDatabase
    private lateinit var sourceBackups: BackupRepositoryImpl
    private lateinit var targetBackups: BackupRepositoryImpl

    private val sample = sampleBackupData()

    @Before
    fun setUp() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        source = createEmptyInMemoryDatabase()
        target = createEmptyInMemoryDatabase()
        sourceBackups = BackupRepositoryImpl(context, source.backupDao(), FakeClock())
        targetBackups = BackupRepositoryImpl(context, target.backupDao(), FakeClock())
    }

    @After
    fun tearDown() {
        source.close()
        target.close()
    }

    private suspend fun export(repository: BackupRepositoryImpl): ByteArray {
        val out = ByteArrayOutputStream()
        val result = repository.exportTo(out)
        assertTrue("export should succeed", result is BackupResult.Success)
        return out.toByteArray()
    }

    private suspend fun restore(repository: BackupRepositoryImpl, bytes: ByteArray): BackupResult =
        repository.restoreFrom(ByteArrayInputStream(bytes))

    @Test
    fun exportThenRestoreIntoAnEmptyDatabaseReproducesEverything() = runTest {
        source.backupDao().replaceAll(sample)

        val result = restore(targetBackups, export(sourceBackups))

        assertEquals(
            BackupResult.Success(BackupSummary(exercises = 4, routines = 1, workouts = 2, sets = 4, bodyWeights = 2)),
            result,
        )
        assertEquals(sample, target.backupDao().snapshot())
    }

    @Test
    fun exportReportsWhatItWrote() = runTest {
        source.backupDao().replaceAll(sample)

        val result = sourceBackups.exportTo(ByteArrayOutputStream())

        assertEquals(sample.summary(), (result as BackupResult.Success).summary)
    }

    @Test
    fun restoreReplacesWhatWasThereBefore() = runTest {
        // The target already holds different data, including rows with ids the backup does not have.
        val other = sample.copy(
            exercises = sample.exercises.map { it.copy(id = it.id + 10) },
            routines = emptyList(),
            routineExercises = emptyList(),
            workouts = emptyList(),
            workoutExercises = emptyList(),
            sets = emptyList(),
            bodyWeights = sample.bodyWeights.take(1),
            personalRecords = emptyList(),
        )
        target.backupDao().replaceAll(other)
        source.backupDao().replaceAll(sample)

        restore(targetBackups, export(sourceBackups))

        assertEquals("nothing of the old data is left over", sample, target.backupDao().snapshot())
    }

    @Test
    fun restoringAnEmptyBackupEmptiesTheDatabase() = runTest {
        target.backupDao().replaceAll(sample)

        restore(targetBackups, export(sourceBackups))

        assertEquals(0, target.backupDao().snapshot().summary().let { it.exercises + it.workouts + it.sets + it.bodyWeights })
    }

    @Test
    fun theAppCanKeepWorkingAfterARestore() = runTest {
        source.backupDao().replaceAll(sample)
        restore(targetBackups, export(sourceBackups))

        // New rows get ids after the restored ones, not on top of them.
        val newExercise = target.exerciseDao().insert(
            com.liftlog.app.data.db.exerciseEntity("Added after restore"),
        )

        assertTrue(newExercise > sample.exercises.maxOf { it.id })
        assertEquals(sample.exercises.size + 1, target.backupDao().snapshot().exercises.size)
    }

    @Test
    fun aFileThatCannotBeRestoredChangesNothing() = runTest {
        target.backupDao().replaceAll(sample)
        val good = String(export(targetBackups), Charsets.UTF_8)

        val broken = mapOf(
            BackupError.NOT_A_BACKUP to "this is not json".toByteArray(),
            BackupError.NEWER_VERSION to JSONObject(good).put("version", 9).toString().toByteArray(),
            BackupError.DAMAGED to JSONObject(good).also { it.getJSONArray("sets").getJSONObject(0).put("workoutExerciseId", 77) }
                .toString().toByteArray(),
        )
        broken.forEach { (expected, bytes) ->
            assertEquals(BackupResult.Failure(expected), restore(targetBackups, bytes))
            assertEquals("data is untouched after $expected", sample, target.backupDao().snapshot())
        }
    }

    @Test
    fun theExportIsReadableJsonWithTheFormatMarker() = runTest {
        source.backupDao().replaceAll(sample)

        val root = JSONObject(String(export(sourceBackups), Charsets.UTF_8))

        assertEquals("liftlog-backup", root.getString("format"))
        assertEquals(123_456L, root.getLong("exportedAt"))
        assertEquals(4, root.getJSONArray("sets").length())
    }
}
