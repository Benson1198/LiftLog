package com.liftlog.app.domain.repository

import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.model.WorkoutSummary
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun observeWorkout(id: Long): Flow<Workout?>

    /** The in-progress (not finished) workout, if there is one. */
    fun observeActiveWorkout(): Flow<Workout?>

    /** Workouts on dates from [start] to [end], both inclusive, newest first. */
    fun observeWorkoutsBetween(start: LocalDate, end: LocalDate): Flow<List<Workout>>

    /** Finished workouts, newest first, reduced to what the history shows. */
    fun observeWorkoutSummaries(): Flow<List<WorkoutSummary>>

    /** Every date that has at least one workout, ascending. Used to mark the calendar. */
    fun observeWorkoutDates(): Flow<List<LocalDate>>

    /** Starts a workout and returns its id. If one is already in progress, returns that one instead. */
    suspend fun startWorkout(date: LocalDate, name: String? = null): Long

    /** Starts a workout containing the routine's exercises (without sets), unless one is already in progress. */
    suspend fun startWorkoutFromRoutine(routineId: Long, date: LocalDate): Long

    /**
     * Starts a workout in progress that repeats workout [sourceId]: its name, exercises and sets, with
     * nothing ticked. If one is already in progress, that one's id is returned instead; null if the source is gone.
     */
    suspend fun startWorkoutFromPrevious(sourceId: Long, date: LocalDate): Long?

    suspend fun finishWorkout(id: Long)

    /** Reopens a finished workout so it can be edited as in-progress. */
    suspend fun reopenWorkout(id: Long)

    suspend fun updateWorkoutDetails(id: Long, name: String?, note: String?, date: LocalDate)

    suspend fun deleteWorkout(id: Long)

    /**
     * Copies a workout to [date] as a finished workout (so it shows in History and the calendar):
     * same name, note, exercises and sets (weight, reps, warm-up flag, note). The copied sets are
     * NOT ticked as done, so the copy adds no volume and no personal records until they are ticked.
     * Returns the new workout's id, or null if [sourceId] no longer exists.
     */
    suspend fun copyWorkout(sourceId: Long, date: LocalDate): Long?

    /**
     * How [exerciseId] went the last time it was done before or on [onOrBefore], ignoring workout
     * [excludeWorkoutId] (the one being edited): its ticked working sets. Null if it never was.
     */
    suspend fun previousPerformance(exerciseId: Long, excludeWorkoutId: Long, onOrBefore: LocalDate): PreviousPerformance?

    suspend fun addExercise(workoutId: Long, exerciseId: Long): Long

    suspend fun removeExercise(workoutExerciseId: Long)

    suspend fun addSet(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean = false,
        note: String? = null,
        durationSeconds: Int = 0,
        distanceMeters: Double = 0.0,
        calories: Int = 0,
    ): Long

    suspend fun updateSet(setId: Long, weightKg: Double, reps: Int, isWarmup: Boolean, note: String?)

    /** Changes only weight (kg) and reps of a set. */
    suspend fun updateSetWeightAndReps(setId: Long, weightKg: Double, reps: Int)

    /** Changes only the cardio values of a set: time (seconds), distance (meters) and calories. */
    suspend fun updateSetCardioValues(setId: Long, durationSeconds: Int, distanceMeters: Double, calories: Int)

    suspend fun setSetWarmup(setId: Long, isWarmup: Boolean)

    /** Saves a set note; a blank [note] clears it. */
    suspend fun setSetNote(setId: Long, note: String?)

    suspend fun setSetCompleted(setId: Long, completed: Boolean)

    /** Copies a set to the end of its exercise. Returns the new set id, or null if [setId] no longer exists. */
    suspend fun duplicateSet(setId: Long): Long?

    suspend fun deleteSet(setId: Long)

    /**
     * Puts a deleted [set] back into exercise entry [workoutExerciseId] (undo): same position, values,
     * warm-up flag, note and tick. Returns the new set id, or null if the exercise entry no longer exists.
     */
    suspend fun restoreSet(workoutExerciseId: Long, set: WorkoutSet): Long?
}
