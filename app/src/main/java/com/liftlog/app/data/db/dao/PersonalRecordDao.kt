package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.liftlog.app.data.db.entity.PersonalRecordEntity
import com.liftlog.app.domain.model.PersonalRecordType
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalRecordDao {

    @Insert
    suspend fun insert(record: PersonalRecordEntity): Long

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

    @Query("DELETE FROM personal_record WHERE setId = :setId")
    suspend fun deleteForSet(setId: Long)
}
