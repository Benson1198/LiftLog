package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutEntity
import com.liftlog.app.data.db.entity.WorkoutExerciseEntity
import com.liftlog.app.data.db.entity.WorkoutSetEntity
import com.liftlog.app.data.db.relation.RecordCandidateRow
import com.liftlog.app.data.db.relation.PreviousSetRow
import com.liftlog.app.data.db.relation.RecordSetRow
import com.liftlog.app.data.db.relation.WorkoutSummaryRow
import com.liftlog.app.data.db.relation.WorkoutWithDetails
import com.liftlog.app.domain.calc.PersonalRecordDetector
import com.liftlog.app.domain.calc.RecordSet
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Abstract class (not interface) so multi-step operations can be [Transaction] methods with bodies. */
@Dao
abstract class WorkoutDao {

    // --- Workouts ---------------------------------------------------------------------------

    @Insert
    abstract suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Update
    abstract suspend fun updateWorkout(workout: WorkoutEntity)

    @Query("DELETE FROM workout WHERE id = :id")
    abstract suspend fun deleteWorkout(id: Long)

    @Query("UPDATE workout SET endedAt = :endedAt WHERE id = :id")
    abstract suspend fun setEndedAt(id: Long, endedAt: Long?)

    @Query("SELECT * FROM workout WHERE id = :id")
    abstract suspend fun getWorkoutEntity(id: Long): WorkoutEntity?

    /** Id of the newest workout that has not been finished, or null. */
    @Query("SELECT id FROM workout WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    abstract suspend fun getActiveWorkoutId(): Long?

    /**
     * Inserts [workout] unless one is already in progress, in which case that workout's id is
     * returned. Only one workout is in progress at a time, and this stops a double tap on
     * "Start workout" from creating two.
     */
    @Transaction
    open suspend fun insertUnlessActive(workout: WorkoutEntity): Long =
        getActiveWorkoutId() ?: insertWorkout(workout)

    @Transaction
    @Query("SELECT * FROM workout WHERE id = :id")
    abstract suspend fun getWorkout(id: Long): WorkoutWithDetails?

    @Transaction
    @Query("SELECT * FROM workout WHERE id = :id")
    abstract fun observeWorkout(id: Long): Flow<WorkoutWithDetails?>

    /** The most recently started workout that has not been finished, if any. */
    @Transaction
    @Query("SELECT * FROM workout WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    abstract fun observeActiveWorkout(): Flow<WorkoutWithDetails?>

    @Transaction
    @Query(
        """
        SELECT * FROM workout
        WHERE date BETWEEN :start AND :end
        ORDER BY date DESC, startedAt DESC
        """,
    )
    abstract fun observeWorkoutsBetween(start: LocalDate, end: LocalDate): Flow<List<WorkoutWithDetails>>

    @Query("SELECT DISTINCT date FROM workout ORDER BY date")
    abstract fun observeWorkoutDates(): Flow<List<LocalDate>>

    /**
     * Finished workouts, newest first, with counts and volume worked out in SQL so the history
     * does not have to load every set. Only sets ticked as done count; warm-ups and empty sets (no reps,
     * time, distance or calories) are ignored.
     */
    @Query(
        """
        SELECT w.id AS id, w.date AS date, w.name AS name, w.startedAt AS startedAt, w.endedAt AS endedAt,
            (SELECT COUNT(*) FROM workout_exercise we WHERE we.workoutId = w.id) AS exerciseCount,
            (SELECT COUNT(*) FROM workout_set s
                INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
                WHERE we.workoutId = w.id AND s.isWarmup = 0
                    AND (s.reps > 0 OR s.durationSec > 0 OR s.distanceM > 0 OR s.calories > 0)
                    AND s.completedAt IS NOT NULL) AS setCount,
            (SELECT COALESCE(SUM(s.weightKg * s.reps), 0.0) FROM workout_set s
                INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
                WHERE we.workoutId = w.id AND s.isWarmup = 0
                    AND (s.reps > 0 OR s.durationSec > 0 OR s.distanceM > 0 OR s.calories > 0)
                    AND s.completedAt IS NOT NULL) AS volumeKg
        FROM workout w
        WHERE w.endedAt IS NOT NULL
        ORDER BY w.date DESC, w.startedAt DESC
        """,
    )
    abstract fun observeFinishedSummaries(): Flow<List<WorkoutSummaryRow>>

    // --- Exercises within a workout ---------------------------------------------------------

    @Insert
    abstract suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    @Query("DELETE FROM workout_exercise WHERE id = :id")
    abstract suspend fun deleteWorkoutExercise(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM workout_exercise WHERE workoutId = :workoutId")
    abstract suspend fun maxExercisePosition(workoutId: Long): Int

    @Transaction
    open suspend fun addExerciseAtEnd(workoutId: Long, exerciseId: Long): Long {
        val position = maxExercisePosition(workoutId) + 1
        return insertWorkoutExercise(
            WorkoutExerciseEntity(workoutId = workoutId, exerciseId = exerciseId, position = position),
        )
    }

    /**
     * Creates a workout with one exercise entry per routine exercise, in routine order, each
     * holding its target number of empty working sets (0 kg, 0 reps, not done) for the user to fill in.
     * If a workout is already in progress, nothing is created and its id is returned.
     */
    @Transaction
    open suspend fun createFromRoutine(
        workout: WorkoutEntity,
        routineExercises: List<RoutineExerciseEntity>,
    ): Long {
        getActiveWorkoutId()?.let { return it }
        val workoutId = insertWorkout(workout)
        routineExercises.sortedBy { it.position }.forEachIndexed { index, routineExercise ->
            val entryId = insertWorkoutExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = routineExercise.exerciseId,
                    position = index,
                ),
            )
            // Each target set starts from the matching set of the last time, so only changes need typing.
            val previous = getPreviousSets(routineExercise.exerciseId, workoutId, workout.date)
            repeat(routineExercise.targetSets ?: 0) { index ->
                val seed = previous.getOrNull(index) ?: previous.lastOrNull()
                addSetAtEnd(
                    entryId,
                    weightKg = seed?.weightKg ?: 0.0,
                    reps = seed?.reps ?: 0,
                    isWarmup = false,
                    note = null,
                    durationSec = seed?.durationSec ?: 0,
                    distanceM = seed?.distanceM ?: 0.0,
                    calories = seed?.calories ?: 0,
                )
            }
        }
        return workoutId
    }

    /**
     * Copies workout [sourceId] to [date] as a finished workout with the same exercises and sets.
     * Copied sets are not ticked as done (no completedAt), so no records or volume are created.
     * Returns the new workout's id, or null if the source is gone.
     */
    @Transaction
    open suspend fun copyWorkout(sourceId: Long, date: LocalDate, startedAt: Long, endedAt: Long): Long? {
        val source = getWorkout(sourceId) ?: return null
        val newId = insertWorkout(
            source.workout.copy(id = 0, date = date, startedAt = startedAt, endedAt = endedAt),
        )
        source.exercises.sortedBy { it.workoutExercise.position }.forEachIndexed { index, entry ->
            val entryId = insertWorkoutExercise(
                WorkoutExerciseEntity(workoutId = newId, exerciseId = entry.workoutExercise.exerciseId, position = index),
            )
            entry.sets.sortedBy { it.position }.forEachIndexed { setIndex, set ->
                insertSet(set.copy(id = 0, workoutExerciseId = entryId, position = setIndex, completedAt = null))
            }
        }
        return newId
    }

    /**
     * Starts a new workout in progress from workout [sourceId]: same name, exercises and sets (weights,
     * reps, cardio values, warm-up flags) but nothing ticked and no note, ready to repeat. If a workout
     * is already in progress its id is returned instead. Null if the source is gone.
     */
    @Transaction
    open suspend fun startFromWorkout(sourceId: Long, date: LocalDate, startedAt: Long): Long? {
        getActiveWorkoutId()?.let { return it }
        val source = getWorkout(sourceId) ?: return null
        val newId = insertWorkout(
            source.workout.copy(id = 0, date = date, startedAt = startedAt, endedAt = null, note = null),
        )
        source.exercises.sortedBy { it.workoutExercise.position }.forEachIndexed { index, entry ->
            val entryId = insertWorkoutExercise(
                WorkoutExerciseEntity(workoutId = newId, exerciseId = entry.workoutExercise.exerciseId, position = index),
            )
            entry.sets.sortedBy { it.position }.forEachIndexed { setIndex, set ->
                insertSet(set.copy(id = 0, workoutExerciseId = entryId, position = setIndex, note = null, completedAt = null))
            }
        }
        return newId
    }

    // --- Sets -------------------------------------------------------------------------------

    /**
     * The ticked working sets of the most recent workout (other than [excludeWorkoutId], dated on or
     * before [onOrBefore]) in which [exerciseId] has any, in order. Empty if it was never done.
     */
    @Query(
        """
        SELECT w.date AS date, s.weightKg AS weightKg, s.reps AS reps, s.durationSec AS durationSec,
            s.distanceM AS distanceM, s.calories AS calories
        FROM workout_set s
        INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
        INNER JOIN workout w ON w.id = we.workoutId
        WHERE we.exerciseId = :exerciseId AND s.isWarmup = 0 AND s.completedAt IS NOT NULL
            AND w.id = (
                SELECT w2.id FROM workout w2
                INNER JOIN workout_exercise we2 ON we2.workoutId = w2.id
                INNER JOIN workout_set s2 ON s2.workoutExerciseId = we2.id
                WHERE we2.exerciseId = :exerciseId AND s2.isWarmup = 0 AND s2.completedAt IS NOT NULL
                    AND w2.id != :excludeWorkoutId AND w2.date <= :onOrBefore
                ORDER BY w2.date DESC, w2.startedAt DESC LIMIT 1
            )
        ORDER BY we.position, s.position
        """,
    )
    abstract suspend fun getPreviousSets(
        exerciseId: Long,
        excludeWorkoutId: Long,
        onOrBefore: LocalDate,
    ): List<PreviousSetRow>

    @Insert
    abstract suspend fun insertSet(set: WorkoutSetEntity): Long

    @Query("SELECT * FROM workout_set WHERE id = :id")
    abstract suspend fun getSet(id: Long): WorkoutSetEntity?

    @Query(
        """
        UPDATE workout_set
        SET weightKg = :weightKg, reps = :reps, isWarmup = :isWarmup, note = :note
        WHERE id = :id
        """,
    )
    abstract suspend fun updateSetValues(
        id: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
    )

    /** Updates only weight and reps, so typing never overwrites a concurrent warm-up or note change. */
    @Query("UPDATE workout_set SET weightKg = :weightKg, reps = :reps WHERE id = :id")
    abstract suspend fun updateWeightAndReps(id: Long, weightKg: Double, reps: Int)

    /** Updates only the cardio values (time, distance, calories); weight and reps are left alone. */
    @Query("UPDATE workout_set SET durationSec = :durationSec, distanceM = :distanceM, calories = :calories WHERE id = :id")
    abstract suspend fun updateCardioValues(id: Long, durationSec: Int, distanceM: Double, calories: Int)

    @Query("UPDATE workout_set SET isWarmup = :isWarmup WHERE id = :id")
    abstract suspend fun updateWarmup(id: Long, isWarmup: Boolean)

    @Query("UPDATE workout_set SET note = :note WHERE id = :id")
    abstract suspend fun updateNote(id: Long, note: String?)

    @Query("UPDATE workout_set SET completedAt = :completedAt WHERE id = :id")
    abstract suspend fun setCompletedAt(id: Long, completedAt: Long?)

    @Query("DELETE FROM workout_set WHERE id = :id")
    abstract suspend fun deleteSet(id: Long)

    @Query("SELECT COUNT(*) FROM workout_exercise WHERE id = :id")
    abstract suspend fun countWorkoutExercise(id: Long): Int

    /**
     * Puts back a set that was deleted (undo), at its old position and with its values and tick, and
     * works its records out again. Returns the new id, or null if its exercise entry is gone too.
     */
    @Transaction
    open suspend fun restoreSet(workoutExerciseId: Long, set: WorkoutSetEntity): Long? {
        if (countWorkoutExercise(workoutExerciseId) == 0) return null
        val id = insertSet(set.copy(id = 0, workoutExerciseId = workoutExerciseId))
        refreshRecords(id)
        return id
    }

    // --- Sets that can set personal records -------------------------------------------------
    //
    // A set's personal records are worked out when it is ticked as done and re-worked whenever
    // something that affects them changes (weight, reps, warm-up flag, un-ticking). The "...AndRefreshRecords"
    // methods do the change and the re-check in one transaction; the repository uses these.
    // Deleting a set, workout or exercise removes its records through the foreign keys.

    @Insert
    abstract suspend fun insertRecord(record: PersonalRecordEntity): Long

    @Query("DELETE FROM personal_record WHERE setId = :setId")
    abstract suspend fun deleteRecordsForSet(setId: Long)

    @Query(
        """
        SELECT we.exerciseId AS exerciseId, s.weightKg AS weightKg, s.reps AS reps,
            s.isWarmup AS isWarmup, s.completedAt AS completedAt
        FROM workout_set s
        INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
        WHERE s.id = :setId
        """,
    )
    abstract suspend fun getRecordCandidate(setId: Long): RecordCandidateRow?

    /** Every other set of [exerciseId] that can count towards records: ticked, not a warm-up, with weight and reps. */
    @Query(
        """
        SELECT s.weightKg AS weightKg, s.reps AS reps
        FROM workout_set s
        INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
        WHERE we.exerciseId = :exerciseId AND s.id != :excludeSetId
            AND s.isWarmup = 0 AND s.reps > 0 AND s.weightKg > 0 AND s.completedAt IS NOT NULL
        """,
    )
    abstract suspend fun getRecordHistory(exerciseId: Long, excludeSetId: Long): List<RecordSetRow>

    /** Throws away the set's records and works them out again from its current state. */
    @Transaction
    open suspend fun refreshRecords(setId: Long) {
        deleteRecordsForSet(setId)
        val set = getRecordCandidate(setId) ?: return
        val completedAt = set.completedAt ?: return
        if (set.isWarmup) return
        val history = getRecordHistory(set.exerciseId, setId).map { RecordSet(it.weightKg, it.reps) }
        PersonalRecordDetector.detect(RecordSet(set.weightKg, set.reps), history).forEach { record ->
            insertRecord(
                PersonalRecordEntity(
                    exerciseId = set.exerciseId,
                    type = record.type,
                    value = record.value,
                    weightKg = record.weightKg,
                    setId = setId,
                    achievedAt = completedAt,
                ),
            )
        }
    }

    @Transaction
    open suspend fun setCompletedAtAndRefreshRecords(id: Long, completedAt: Long?) {
        setCompletedAt(id, completedAt)
        refreshRecords(id)
    }

    @Transaction
    open suspend fun updateWeightAndRepsAndRefreshRecords(id: Long, weightKg: Double, reps: Int) {
        updateWeightAndReps(id, weightKg, reps)
        refreshRecords(id)
    }

    @Transaction
    open suspend fun updateSetValuesAndRefreshRecords(
        id: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
    ) {
        updateSetValues(id, weightKg, reps, isWarmup, note)
        refreshRecords(id)
    }

    @Transaction
    open suspend fun updateWarmupAndRefreshRecords(id: Long, isWarmup: Boolean) {
        updateWarmup(id, isWarmup)
        refreshRecords(id)
    }

    @Query("SELECT COALESCE(MAX(position), -1) FROM workout_set WHERE workoutExerciseId = :workoutExerciseId")
    abstract suspend fun maxSetPosition(workoutExerciseId: Long): Int

    @Transaction
    open suspend fun addSetAtEnd(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
        durationSec: Int = 0,
        distanceM: Double = 0.0,
        calories: Int = 0,
    ): Long {
        val position = maxSetPosition(workoutExerciseId) + 1
        return insertSet(
            WorkoutSetEntity(
                workoutExerciseId = workoutExerciseId,
                position = position,
                weightKg = weightKg,
                reps = reps,
                isWarmup = isWarmup,
                note = note,
                completedAt = null,
                durationSec = durationSec,
                distanceM = distanceM,
                calories = calories,
            ),
        )
    }

    /** Copies the values (weight, reps, cardio values) and warm-up flag to a new, not-yet-completed set at the end. Null if [setId] is gone. */
    @Transaction
    open suspend fun duplicateSetAtEnd(setId: Long): Long? {
        val source = getSet(setId) ?: return null
        return addSetAtEnd(
            workoutExerciseId = source.workoutExerciseId,
            weightKg = source.weightKg,
            reps = source.reps,
            isWarmup = source.isWarmup,
            note = null,
            durationSec = source.durationSec,
            distanceM = source.distanceM,
            calories = source.calories,
        )
    }
}
