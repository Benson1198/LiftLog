package com.liftlog.app.data.backup

import com.liftlog.app.data.db.entity.BodyWeightEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.RoutineEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity
import com.liftlog.app.domain.model.BackupError
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.PersonalRecordType
import com.liftlog.app.domain.model.TrackingType
import java.time.LocalDate
import java.time.format.DateTimeParseException
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** A backup file that cannot be restored; [error] says why in terms the UI can explain. */
class BackupFormatException(val error: BackupError, message: String) : Exception(message)

/**
 * The backup file format: one JSON object holding every table, ids included.
 *
 * Reading is strict. Anything unexpected (a wrong type, a missing list, a row that points at a row
 * that is not in the file, an unknown enum name) rejects the whole file, because a restore replaces
 * everything and must not start from a half-understood file.
 *
 * Dates are ISO strings ("2026-12-28"), enums are written by name, weights are kilograms.
 */
object BackupJson {
    const val FORMAT = "liftlog-backup"
    const val VERSION = 1

    fun encode(data: BackupData, exportedAtMillis: Long): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", exportedAtMillis)
        root.put("exercises", data.exercises.toJson { e ->
            JSONObject().put("id", e.id).put("name", e.name).put("muscleGroup", e.muscleGroup.key)
                .put("equipment", e.equipment.name).put("isCustom", e.isCustom).put("tracking", e.tracking.name)
        })
        root.put("routines", data.routines.toJson { r -> JSONObject().put("id", r.id).put("name", r.name) })
        root.put("routineExercises", data.routineExercises.toJson { r ->
            JSONObject().put("id", r.id).put("routineId", r.routineId).put("exerciseId", r.exerciseId)
                .put("position", r.position).putNullable("targetSets", r.targetSets)
        })
        root.put("workouts", data.workouts.toJson { w ->
            JSONObject().put("id", w.id).put("date", w.date.toString()).putNullable("name", w.name)
                .put("startedAt", w.startedAt).putNullable("endedAt", w.endedAt).putNullable("note", w.note)
                .putNullable("routineId", w.routineId)
        })
        root.put("workoutExercises", data.workoutExercises.toJson { w ->
            JSONObject().put("id", w.id).put("workoutId", w.workoutId).put("exerciseId", w.exerciseId)
                .put("position", w.position)
        })
        root.put("sets", data.sets.toJson { s ->
            JSONObject().put("id", s.id).put("workoutExerciseId", s.workoutExerciseId).put("position", s.position)
                .put("weightKg", s.weightKg).put("reps", s.reps).put("isWarmup", s.isWarmup)
                .putNullable("note", s.note).putNullable("completedAt", s.completedAt)
                .put("durationSec", s.durationSec).put("distanceM", s.distanceM).put("calories", s.calories)
        })
        root.put("bodyWeights", data.bodyWeights.toJson { b ->
            JSONObject().put("id", b.id).put("date", b.date.toString()).put("weightKg", b.weightKg)
        })
        root.put("personalRecords", data.personalRecords.toJson { p ->
            JSONObject().put("id", p.id).put("exerciseId", p.exerciseId).put("type", p.type.name)
                .put("value", p.value).putNullable("weightKg", p.weightKg).put("setId", p.setId)
                .put("achievedAt", p.achievedAt)
        })
        return root.toString()
    }

    /** Parses and fully checks [text]. Throws [BackupFormatException] if it cannot be restored. */
    fun decode(text: String): BackupData {
        val root = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw BackupFormatException(BackupError.NOT_A_BACKUP, "Not a JSON object: ${e.message}")
        }
        if (root.opt("format") != FORMAT) {
            throw BackupFormatException(BackupError.NOT_A_BACKUP, "Missing or wrong format marker")
        }
        val version = root.opt("version") as? Int
            ?: throw BackupFormatException(BackupError.NOT_A_BACKUP, "Missing version")
        if (version > VERSION) {
            throw BackupFormatException(BackupError.NEWER_VERSION, "Backup version $version is newer than $VERSION")
        }
        if (version < 1) throw BackupFormatException(BackupError.NOT_A_BACKUP, "Bad version $version")

        val data = try {
            BackupData(
                exercises = root.rows("exercises") { o ->
                    ExerciseEntity(
                        id = o.long("id"),
                        name = o.string("name"),
                        muscleGroup = o.muscleGroup("muscleGroup"),
                        equipment = o.enum("equipment", Equipment.entries),
                        isCustom = o.boolean("isCustom"),
                        // Backups made before cardio tracking have no "tracking": those exercises log weight and reps.
                        tracking = if (o.has("tracking")) o.enum("tracking", TrackingType.entries) else TrackingType.WEIGHT_REPS,
                    )
                },
                routines = root.rows("routines") { o -> RoutineEntity(id = o.long("id"), name = o.string("name")) },
                routineExercises = root.rows("routineExercises") { o ->
                    RoutineExerciseEntity(
                        id = o.long("id"),
                        routineId = o.long("routineId"),
                        exerciseId = o.long("exerciseId"),
                        position = o.int("position"),
                        targetSets = o.intOrNull("targetSets"),
                    )
                },
                workouts = root.rows("workouts") { o ->
                    WorkoutEntity(
                        id = o.long("id"),
                        date = o.date("date"),
                        name = o.stringOrNull("name"),
                        startedAt = o.long("startedAt"),
                        endedAt = o.longOrNull("endedAt"),
                        note = o.stringOrNull("note"),
                        routineId = o.longOrNull("routineId"),
                    )
                },
                workoutExercises = root.rows("workoutExercises") { o ->
                    WorkoutExerciseEntity(
                        id = o.long("id"),
                        workoutId = o.long("workoutId"),
                        exerciseId = o.long("exerciseId"),
                        position = o.int("position"),
                    )
                },
                sets = root.rows("sets") { o ->
                    WorkoutSetEntity(
                        id = o.long("id"),
                        workoutExerciseId = o.long("workoutExerciseId"),
                        position = o.int("position"),
                        weightKg = o.double("weightKg"),
                        reps = o.int("reps"),
                        isWarmup = o.boolean("isWarmup"),
                        note = o.stringOrNull("note"),
                        completedAt = o.longOrNull("completedAt"),
                        // Absent in backups made before cardio tracking.
                        durationSec = if (o.has("durationSec")) o.int("durationSec") else 0,
                        distanceM = if (o.has("distanceM")) o.double("distanceM") else 0.0,
                        calories = if (o.has("calories")) o.int("calories") else 0,
                    )
                },
                bodyWeights = root.rows("bodyWeights") { o ->
                    BodyWeightEntity(id = o.long("id"), date = o.date("date"), weightKg = o.double("weightKg"))
                },
                personalRecords = root.rows("personalRecords") { o ->
                    PersonalRecordEntity(
                        id = o.long("id"),
                        exerciseId = o.long("exerciseId"),
                        type = o.enum("type", PersonalRecordType.entries),
                        value = o.double("value"),
                        weightKg = o.doubleOrNull("weightKg"),
                        setId = o.long("setId"),
                        achievedAt = o.long("achievedAt"),
                    )
                },
            )
        } catch (e: JSONException) {
            throw BackupFormatException(BackupError.DAMAGED, "Unreadable data: ${e.message}")
        }
        validate(data)
        return data
    }

    // --- Consistency checks ---------------------------------------------------------------------

    private fun validate(data: BackupData) {
        val exerciseIds = data.exercises.uniqueIds("exercise") { it.id }
        val routineIds = data.routines.uniqueIds("routine") { it.id }
        data.routineExercises.uniqueIds("routine_exercise") { it.id }
        val workoutIds = data.workouts.uniqueIds("workout") { it.id }
        val workoutExerciseIds = data.workoutExercises.uniqueIds("workout_exercise") { it.id }
        val setIds = data.sets.uniqueIds("workout_set") { it.id }
        data.bodyWeights.uniqueIds("body_weight") { it.id }
        data.personalRecords.uniqueIds("personal_record") { it.id }

        data.routineExercises.forEach { r ->
            ensure(r.routineId in routineIds && r.exerciseId in exerciseIds) { "routine_exercise ${r.id} points at a missing row" }
            ensure(r.position >= 0 && (r.targetSets ?: 1) >= 0) { "routine_exercise ${r.id} has a negative number" }
        }
        data.workouts.forEach { w ->
            ensure(w.routineId == null || w.routineId in routineIds) { "workout ${w.id} points at a missing routine" }
        }
        // The app only ever has one workout in progress; two would break "resume" and "start".
        ensure(data.workouts.count { it.endedAt == null } <= 1) { "more than one workout in progress" }
        data.workoutExercises.forEach { e ->
            ensure(e.workoutId in workoutIds && e.exerciseId in exerciseIds) { "workout_exercise ${e.id} points at a missing row" }
            ensure(e.position >= 0) { "workout_exercise ${e.id} has a negative position" }
        }
        data.sets.forEach { s ->
            ensure(s.workoutExerciseId in workoutExerciseIds) { "set ${s.id} points at a missing exercise entry" }
            ensure(s.position >= 0 && s.reps >= 0 && s.weightKg >= 0.0) { "set ${s.id} has a negative number" }
            ensure(s.durationSec >= 0 && s.distanceM >= 0.0 && s.calories >= 0) { "set ${s.id} has a negative cardio value" }
        }
        ensure(data.bodyWeights.map { it.date }.toSet().size == data.bodyWeights.size) { "two body weights on one date" }
        ensure(data.bodyWeights.all { it.weightKg > 0.0 }) { "body weight is not positive" }
        data.personalRecords.forEach { p ->
            ensure(p.exerciseId in exerciseIds && p.setId in setIds) { "personal_record ${p.id} points at a missing row" }
        }
    }

    private inline fun ensure(condition: Boolean, message: () -> String) {
        if (!condition) throw BackupFormatException(BackupError.DAMAGED, message())
    }

    private fun <T> List<T>.uniqueIds(table: String, id: (T) -> Long): Set<Long> {
        val ids = map(id).toSet()
        ensure(ids.size == size) { "duplicate ids in $table" }
        return ids
    }

    // --- JSON helpers ---------------------------------------------------------------------------

    private fun <T> List<T>.toJson(row: (T) -> JSONObject): JSONArray = JSONArray().also { array -> forEach { array.put(row(it)) } }

    /** org.json drops a key when asked to put null, so a real JSON null has to be written explicitly. */
    private fun JSONObject.putNullable(key: String, value: Any?): JSONObject = put(key, value ?: JSONObject.NULL)

    private fun <T> JSONObject.rows(key: String, parse: (JSONObject) -> T): List<T> {
        val array = opt(key) as? JSONArray ?: throw BackupFormatException(BackupError.DAMAGED, "Missing list \"$key\"")
        return List(array.length()) { index ->
            val row = array.opt(index) as? JSONObject
                ?: throw BackupFormatException(BackupError.DAMAGED, "\"$key\" row $index is not an object")
            parse(row)
        }
    }

    private fun wrong(key: String, expected: String): Nothing =
        throw BackupFormatException(BackupError.DAMAGED, "\"$key\" should be $expected")

    private fun JSONObject.long(key: String): Long = when (val v = opt(key)) {
        is Int -> v.toLong()
        is Long -> v
        else -> wrong(key, "a whole number")
    }

    private fun JSONObject.longOrNull(key: String): Long? = if (isNull(key)) null else long(key)

    private fun JSONObject.int(key: String): Int {
        val v = long(key)
        if (v !in Int.MIN_VALUE..Int.MAX_VALUE) wrong(key, "a smaller whole number")
        return v.toInt()
    }

    private fun JSONObject.intOrNull(key: String): Int? = if (isNull(key)) null else int(key)

    private fun JSONObject.double(key: String): Double = when (val v = opt(key)) {
        is Number -> v.toDouble().also { if (it.isNaN() || it.isInfinite()) wrong(key, "a number") }
        else -> wrong(key, "a number")
    }

    private fun JSONObject.doubleOrNull(key: String): Double? = if (isNull(key)) null else double(key)

    private fun JSONObject.string(key: String): String = opt(key) as? String ?: wrong(key, "text")

    private fun JSONObject.stringOrNull(key: String): String? = if (isNull(key)) null else string(key)

    private fun JSONObject.boolean(key: String): Boolean = opt(key) as? Boolean ?: wrong(key, "true or false")

    private fun JSONObject.date(key: String): LocalDate = try {
        LocalDate.parse(string(key))
    } catch (e: DateTimeParseException) {
        wrong(key, "a date like 2026-12-28")
    }

    /** A built-in group key ("CHEST") or a user group (`custom:<name>`); anything else rejects the file. */
    private fun JSONObject.muscleGroup(key: String): MuscleGroup =
        MuscleGroup.fromKeyOrNull(string(key)) ?: wrong(key, "a muscle group")

    private fun <E : Enum<E>> JSONObject.enum(key: String, values: List<E>): E {
        val name = string(key)
        return values.firstOrNull { it.name == name } ?: wrong(key, "one of ${values.joinToString { it.name }}")
    }
}
