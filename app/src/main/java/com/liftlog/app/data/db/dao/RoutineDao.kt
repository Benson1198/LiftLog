package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.liftlog.app.data.db.entity.RoutineEntity
import com.liftlog.app.data.db.entity.RoutineExerciseEntity
import com.liftlog.app.data.db.relation.RoutineWithExercises
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RoutineDao {

    @Insert
    abstract suspend fun insertRoutine(routine: RoutineEntity): Long

    @Insert
    abstract suspend fun insertRoutineExercise(routineExercise: RoutineExerciseEntity): Long

    @Query("UPDATE routine SET name = :name WHERE id = :id")
    abstract suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM routine WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("SELECT * FROM routine_exercise WHERE routineId = :routineId ORDER BY position")
    abstract suspend fun getRoutineExercises(routineId: Long): List<RoutineExerciseEntity>

    @Transaction
    @Query("SELECT * FROM routine ORDER BY name COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<RoutineWithExercises>>

    @Transaction
    @Query("SELECT * FROM routine WHERE id = :id")
    abstract fun observe(id: Long): Flow<RoutineWithExercises?>

    @Query("SELECT * FROM routine WHERE id = :id")
    abstract suspend fun getRoutine(id: Long): RoutineEntity?

    @Query("DELETE FROM routine_exercise WHERE routineId = :routineId")
    abstract suspend fun deleteExercisesOf(routineId: Long)

    /** Creates a routine with its exercises in the given order. Each pair is (exerciseId, targetSets). */
    @Transaction
    open suspend fun createRoutine(name: String, exercises: List<Pair<Long, Int?>>): Long {
        val routineId = insertRoutine(RoutineEntity(name = name))
        insertExercises(routineId, exercises)
        return routineId
    }

    /**
     * Gives routine [id] a new [name] and replaces its exercises with [exercises] (exerciseId,
     * targetSets pairs, in order). All or nothing. Returns false, changing nothing, if the routine is gone.
     */
    @Transaction
    open suspend fun updateRoutine(id: Long, name: String, exercises: List<Pair<Long, Int?>>): Boolean {
        if (getRoutine(id) == null) return false
        rename(id, name)
        deleteExercisesOf(id)
        insertExercises(id, exercises)
        return true
    }

    private suspend fun insertExercises(routineId: Long, exercises: List<Pair<Long, Int?>>) {
        exercises.forEachIndexed { index, (exerciseId, targetSets) ->
            insertRoutineExercise(
                RoutineExerciseEntity(
                    routineId = routineId,
                    exerciseId = exerciseId,
                    position = index,
                    targetSets = targetSets,
                ),
            )
        }
    }
}
