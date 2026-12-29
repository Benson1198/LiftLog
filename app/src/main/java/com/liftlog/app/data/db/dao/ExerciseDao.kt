package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.liftlog.app.data.db.entity.CustomMuscleGroupEntity
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.relation.ExerciseNameRow
import com.liftlog.app.data.db.relation.MuscleGroupCountRow
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ExerciseDao {

    /**
     * [query] is matched as plain text anywhere in the name: the caller must escape `%`, `_` and `\`
     * with a backslash (see `escapeLike`). Case is ignored for ASCII letters only (SQLite `LIKE`).
     */
    @Query(
        """
        SELECT * FROM exercise
        WHERE (:query = '' OR name LIKE '%' || :query || '%' ESCAPE '\')
          AND (:muscleGroup IS NULL OR muscleGroup = :muscleGroup)
          AND (:equipment IS NULL OR equipment = :equipment)
        ORDER BY name COLLATE NOCASE
        """,
    )
    abstract fun observeFiltered(
        query: String,
        muscleGroup: MuscleGroup?,
        equipment: Equipment?,
    ): Flow<List<ExerciseEntity>>

    /** The exercises used in a workout most recently (by workout date, then start time), newest first (at most [limit]). */
    @Query(
        """
        SELECT e.* FROM exercise e
        INNER JOIN (
            SELECT we.exerciseId AS exerciseId, MAX(w.date) AS lastDate, MAX(w.startedAt) AS lastUsed
            FROM workout_exercise we
            INNER JOIN workout w ON w.id = we.workoutId
            GROUP BY we.exerciseId
        ) used ON used.exerciseId = e.id
        ORDER BY used.lastDate DESC, used.lastUsed DESC, e.name COLLATE NOCASE
        LIMIT :limit
        """,
    )
    abstract fun observeRecent(limit: Int): Flow<List<ExerciseEntity>>

    /** Exercise count per stored muscle group text. */
    @Query("SELECT muscleGroup AS groupKey, COUNT(*) AS exerciseCount FROM exercise GROUP BY muscleGroup")
    abstract fun observeGroupCounts(): Flow<List<MuscleGroupCountRow>>

    @Query("SELECT name FROM custom_muscle_group")
    abstract fun observeCustomGroupNames(): Flow<List<String>>

    @Query("SELECT name FROM custom_muscle_group")
    abstract suspend fun getCustomGroupNames(): List<String>

    /** Every distinct muscle group text in use by an exercise. */
    @Query("SELECT DISTINCT muscleGroup FROM exercise")
    abstract suspend fun getGroupKeysInUse(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCustomGroup(group: CustomMuscleGroupEntity): Long

    @Query("SELECT COUNT(*) FROM exercise WHERE muscleGroup = :groupKey")
    abstract suspend fun countInGroup(groupKey: String): Int

    @Query("UPDATE exercise SET muscleGroup = :newKey WHERE muscleGroup = :oldKey")
    abstract suspend fun moveExercises(oldKey: String, newKey: String): Int

    @Query("DELETE FROM custom_muscle_group WHERE name = :name")
    abstract suspend fun deleteCustomGroupRow(name: String): Int

    /** Renames a user group: its exercises and its list entry change together, or not at all. */
    @Transaction
    open suspend fun renameCustomGroup(oldName: String, newName: String) {
        moveExercises(MuscleGroup.custom(oldName).key, MuscleGroup.custom(newName).key)
        deleteCustomGroupRow(oldName)
        insertCustomGroup(CustomMuscleGroupEntity(newName))
    }

    /** Removes a user group that has no exercises. Returns false (changing nothing) if it still has some. */
    @Transaction
    open suspend fun deleteEmptyCustomGroup(name: String): Boolean {
        if (countInGroup(MuscleGroup.custom(name).key) > 0) return false
        deleteCustomGroupRow(name)
        return true
    }

    @Query("SELECT * FROM exercise WHERE id = :id")
    abstract suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercise")
    abstract suspend fun count(): Int

    /** Ids and names of every exercise, for a duplicate-name check that handles all alphabets. */
    @Query("SELECT id, name FROM exercise")
    abstract suspend fun getIdsAndNames(): List<ExerciseNameRow>

    @Insert
    abstract suspend fun insert(exercise: ExerciseEntity): Long

    @Insert
    abstract suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    abstract suspend fun update(exercise: ExerciseEntity)

    /** Deletes only user-created exercises. Returns the number of rows removed (0 or 1). */
    @Query("DELETE FROM exercise WHERE id = :id AND isCustom = 1")
    abstract suspend fun deleteCustom(id: Long): Int
}
