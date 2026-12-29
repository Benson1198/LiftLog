package com.liftlog.app.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.domain.model.BackupError
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device because it uses the platform's org.json. */
@RunWith(AndroidJUnit4::class)
class BackupJsonTest {

    private val sample = sampleBackupData()

    private fun encoded(): JSONObject = JSONObject(BackupJson.encode(sample, exportedAtMillis = 123L))

    private fun assertRejected(expected: BackupError, text: String) {
        try {
            BackupJson.decode(text)
            fail("Expected the file to be rejected as $expected")
        } catch (e: BackupFormatException) {
            assertEquals(e.message, expected, e.error)
        }
    }

    /** Changes the first row of [table] (or the root, for table == null) and returns the new file text. */
    private fun mutated(table: String? = null, change: (JSONObject) -> Unit): String {
        val root = encoded()
        change(if (table == null) root else root.getJSONArray(table).getJSONObject(0))
        return root.toString()
    }

    @Test
    fun everythingSurvivesEncodingAndDecoding() {
        assertEquals(sample, BackupJson.decode(BackupJson.encode(sample, 123L)))
    }

    @Test
    fun anEmptyDatabaseIsAValidBackup() {
        val empty = BackupData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(empty, BackupJson.decode(BackupJson.encode(empty, 1L)))
    }

    @Test
    fun theFileCarriesAFormatMarkerAndVersion() {
        val root = encoded()
        assertEquals("liftlog-backup", root.getString("format"))
        assertEquals(1, root.getInt("version"))
        assertEquals(123L, root.getLong("exportedAt"))
    }

    @Test
    fun nullsAreWrittenAsJsonNullNotLeftOut() {
        val workout = encoded().getJSONArray("workouts").getJSONObject(1)
        assertEquals(true, workout.has("endedAt") && workout.isNull("endedAt"))
        assertEquals(true, workout.has("routineId") && workout.isNull("routineId"))
    }

    @Test
    fun textThatIsNotJsonOrNotAnObjectIsNotABackup() {
        assertRejected(BackupError.NOT_A_BACKUP, "")
        assertRejected(BackupError.NOT_A_BACKUP, "hello")
        assertRejected(BackupError.NOT_A_BACKUP, "[]")
        assertRejected(BackupError.NOT_A_BACKUP, "{\"a\":1}")
        assertRejected(BackupError.NOT_A_BACKUP, "{\"format\":\"liftlog-backup\"")
    }

    @Test
    fun aWrongFormatMarkerOrMissingVersionIsNotABackup() {
        assertRejected(BackupError.NOT_A_BACKUP, mutated { it.put("format", "something-else") })
        assertRejected(BackupError.NOT_A_BACKUP, mutated { it.remove("version") })
        assertRejected(BackupError.NOT_A_BACKUP, mutated { it.put("version", "1") })
        assertRejected(BackupError.NOT_A_BACKUP, mutated { it.put("version", 0) })
    }

    @Test
    fun aNewerVersionIsReportedAsSuch() {
        assertRejected(BackupError.NEWER_VERSION, mutated { it.put("version", 2) })
    }

    @Test
    fun aMissingListOrBadRowIsDamaged() {
        assertRejected(BackupError.DAMAGED, mutated { it.remove("sets") })
        assertRejected(BackupError.DAMAGED, mutated { it.put("sets", "nope") })
        assertRejected(BackupError.DAMAGED, mutated { it.put("sets", JSONArray().put(5)) })
    }

    @Test
    fun wrongTypesAreDamaged() {
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("reps", "8") })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("reps", 8.5) })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("weightKg", "heavy") })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("isWarmup", "yes") })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.remove("id") })
        assertRejected(BackupError.DAMAGED, mutated("exercises") { it.put("name", 7) })
        assertRejected(BackupError.DAMAGED, mutated("workouts") { it.put("date", "28/12/2026") })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("reps", 5_000_000_000L) })
    }

    @Test
    fun unknownEnumNamesAreDamaged() {
        assertRejected(BackupError.DAMAGED, mutated("exercises") { it.put("muscleGroup", "WINGS") })
        assertRejected(BackupError.DAMAGED, mutated("exercises") { it.put("equipment", "chest") })
        assertRejected(BackupError.DAMAGED, mutated("personalRecords") { it.put("type", "FASTEST") })
    }

    @Test
    fun rowsPointingAtMissingRowsAreDamaged() {
        assertRejected(BackupError.DAMAGED, mutated("workoutExercises") { it.put("workoutId", 99) })
        assertRejected(BackupError.DAMAGED, mutated("workoutExercises") { it.put("exerciseId", 99) })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("workoutExerciseId", 99) })
        assertRejected(BackupError.DAMAGED, mutated("routineExercises") { it.put("routineId", 99) })
        assertRejected(BackupError.DAMAGED, mutated("workouts") { it.put("routineId", 99) })
        assertRejected(BackupError.DAMAGED, mutated("personalRecords") { it.put("setId", 99) })
    }

    @Test
    fun duplicateIdsAreDamaged() {
        val root = encoded()
        val exercises = root.getJSONArray("exercises")
        exercises.getJSONObject(1).put("id", exercises.getJSONObject(0).getLong("id"))
        assertRejected(BackupError.DAMAGED, root.toString())
    }

    @Test
    fun twoWorkoutsInProgressAreDamaged() {
        assertRejected(BackupError.DAMAGED, mutated("workouts") { it.put("endedAt", JSONObject.NULL) })
    }

    @Test
    fun twoBodyWeightsOnOneDateAreDamaged() {
        val root = encoded()
        val weights = root.getJSONArray("bodyWeights")
        weights.getJSONObject(1).put("date", weights.getJSONObject(0).getString("date"))
        assertRejected(BackupError.DAMAGED, root.toString())
    }

    @Test
    fun negativeNumbersAreDamaged() {
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("reps", -1) })
        assertRejected(BackupError.DAMAGED, mutated("sets") { it.put("weightKg", -5) })
        assertRejected(BackupError.DAMAGED, mutated("workoutExercises") { it.put("position", -1) })
        assertRejected(BackupError.DAMAGED, mutated("bodyWeights") { it.put("weightKg", 0) })
    }
}
