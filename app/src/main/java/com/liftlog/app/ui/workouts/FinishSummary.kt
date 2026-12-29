package com.liftlog.app.ui.workouts

import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.Workout

/** What the "Workout complete" screen shows. Only sets ticked as done count. */
data class FinishSummary(
    val name: String?,
    /** Time from start to finish, or null when the workout had no timed length to show. */
    val durationMillis: Long?,
    val exerciseCount: Int,
    val setCount: Int,
    /** Sum of weight x reps of ticked working sets, in kilograms. */
    val volumeKg: Double,
    /** Total ticked distance, in meters (0 when no cardio distance was logged). */
    val distanceMeters: Double,
    /** Total ticked time of cardio and skipping sets, in seconds. */
    val timedSeconds: Int,
    /** Number of personal records set by this workout. */
    val recordCount: Int,
    /** Names of the exercises that set records, in workout order. */
    val recordExercises: List<String>,
) {
    val isEmpty: Boolean get() = setCount == 0

    companion object {
        /**
         * Summarises [workout] as it is at [nowMillis] (the moment of finishing). [records] are the
         * personal records of the workout's sets, grouped by set id.
         */
        fun of(workout: Workout, records: Map<Long, List<PersonalRecord>>, nowMillis: Long): FinishSummary {
            var setCount = 0
            var volume = 0.0
            var distance = 0.0
            var seconds = 0
            var recordCount = 0
            val recordExercises = mutableListOf<String>()
            for (entry in workout.exercises) {
                var exerciseRecords = 0
                for (set in entry.sets) {
                    exerciseRecords += records[set.id].orEmpty().size
                    if (set.isWarmup || !set.isCompleted || !set.hasValues) continue
                    setCount++
                    volume += set.weightKg * set.reps
                    distance += set.distanceMeters
                    seconds += set.durationSeconds
                }
                recordCount += exerciseRecords
                if (exerciseRecords > 0) recordExercises += entry.exercise.name
            }
            return FinishSummary(
                name = workout.name,
                durationMillis = (workout.endedAt ?: nowMillis).minus(workout.startedAt).takeIf { it > 0 },
                exerciseCount = workout.exercises.count { entry ->
                    entry.sets.any { !it.isWarmup && it.isCompleted && it.hasValues }
                },
                setCount = setCount,
                volumeKg = volume,
                distanceMeters = distance,
                timedSeconds = seconds,
                recordCount = recordCount,
                recordExercises = recordExercises,
            )
        }
    }
}
