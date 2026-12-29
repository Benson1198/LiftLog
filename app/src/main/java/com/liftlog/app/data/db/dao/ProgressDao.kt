package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.relation.ExerciseSetRow
import com.liftlog.app.data.db.relation.SetPointRow
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    /**
     * Working sets (no warm-ups, at least one rep and some weight) ticked as done for
     * [exerciseId], oldest first. Sets from a workout still in progress are included once ticked.
     */
    @Query(
        """
        SELECT w.date AS date, s.weightKg AS weightKg, s.reps AS reps
        FROM workout_set s
        INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
        INNER JOIN workout w ON w.id = we.workoutId
        WHERE we.exerciseId = :exerciseId AND s.isWarmup = 0 AND s.reps > 0 AND s.weightKg > 0
            AND s.completedAt IS NOT NULL
        ORDER BY w.date, s.id
        """,
    )
    fun observeSetPoints(exerciseId: Long): Flow<List<SetPointRow>>

    /**
     * Every ticked working set of [exerciseId] (weights, reps and cardio values), newest workout first,
     * in the order they were done within a workout.
     */
    @Query(
        """
        SELECT w.id AS workoutId, w.date AS date, s.weightKg AS weightKg, s.reps AS reps,
            s.durationSec AS durationSec, s.distanceM AS distanceM, s.calories AS calories
        FROM workout_set s
        INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
        INNER JOIN workout w ON w.id = we.workoutId
        WHERE we.exerciseId = :exerciseId AND s.isWarmup = 0 AND s.completedAt IS NOT NULL
            AND (s.reps > 0 OR s.durationSec > 0 OR s.distanceM > 0 OR s.calories > 0)
        ORDER BY w.date DESC, w.startedAt DESC, w.id DESC, we.position, s.position
        """,
    )
    fun observeExerciseSets(exerciseId: Long): Flow<List<ExerciseSetRow>>

    /** Exercises that have at least one chartable set, the most recently trained first. */
    @Query(
        """
        SELECT e.* FROM exercise e
        INNER JOIN (
            SELECT we.exerciseId AS exerciseId, MAX(w.date) AS lastDate
            FROM workout_set s
            INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
            INNER JOIN workout w ON w.id = we.workoutId
            WHERE s.isWarmup = 0 AND s.reps > 0 AND s.weightKg > 0 AND s.completedAt IS NOT NULL
            GROUP BY we.exerciseId
        ) recent ON recent.exerciseId = e.id
        ORDER BY recent.lastDate DESC, e.name COLLATE NOCASE
        """,
    )
    fun observeExercisesWithHistory(): Flow<List<ExerciseEntity>>
}
