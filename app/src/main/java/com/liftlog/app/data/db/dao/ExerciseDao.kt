package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.relation.ExerciseNameRow
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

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
    fun observeFiltered(
        query: String,
        muscleGroup: MuscleGroup?,
        equipment: Equipment?,
    ): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercise")
    suspend fun count(): Int

    /** Ids and names of every exercise, for a duplicate-name check that handles all alphabets. */
    @Query("SELECT id, name FROM exercise")
    suspend fun getIdsAndNames(): List<ExerciseNameRow>

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Insert
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Update
    suspend fun update(exercise: ExerciseEntity)

    /** Deletes only user-created exercises. Returns the number of rows removed (0 or 1). */
    @Query("DELETE FROM exercise WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustom(id: Long): Int
}
