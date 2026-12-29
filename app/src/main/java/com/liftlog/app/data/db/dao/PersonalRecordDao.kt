package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.domain.model.PersonalRecordType
import kotlinx.coroutines.flow.Flow

/**
 * Read access to personal records. They are written by [WorkoutDao], in the same transaction as
 * the set change that causes them.
 */
@Dao
interface PersonalRecordDao {

    @Query(
        """
        SELECT * FROM personal_record
        WHERE exerciseId = :exerciseId AND type = :type
        ORDER BY value DESC
        LIMIT 1
        """,
    )
    suspend fun getBest(exerciseId: Long, type: PersonalRecordType): PersonalRecordEntity?

    @Query("SELECT * FROM personal_record WHERE exerciseId = :exerciseId ORDER BY achievedAt DESC")
    fun observeForExercise(exerciseId: Long): Flow<List<PersonalRecordEntity>>

    /** Records set by the sets of one workout. */
    @Query(
        """
        SELECT pr.* FROM personal_record pr
        INNER JOIN workout_set s ON s.id = pr.setId
        INNER JOIN workout_exercise we ON we.id = s.workoutExerciseId
        WHERE we.workoutId = :workoutId
        """,
    )
    fun observeForWorkout(workoutId: Long): Flow<List<PersonalRecordEntity>>
}
