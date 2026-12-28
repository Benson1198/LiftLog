package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liftlog.app.data.db.entity.BodyWeightEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyWeightDao {

    /** One reading per date: saving again for the same date replaces the earlier value. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BodyWeightEntity): Long

    @Query("SELECT * FROM body_weight ORDER BY date")
    fun observeAll(): Flow<List<BodyWeightEntity>>

    @Query("DELETE FROM body_weight WHERE id = :id")
    suspend fun delete(id: Long)
}
