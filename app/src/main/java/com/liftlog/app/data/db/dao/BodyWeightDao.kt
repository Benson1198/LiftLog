package com.liftlog.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.liftlog.app.data.db.entity.BodyWeightEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Abstract class (not interface) so [save] can be a [Transaction] with a body. */
@Dao
abstract class BodyWeightDao {

    /** One reading per date: inserting again for the same date replaces the earlier reading. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(entry: BodyWeightEntity): Long

    @Query("SELECT * FROM body_weight ORDER BY date")
    abstract fun observeAll(): Flow<List<BodyWeightEntity>>

    @Query("SELECT * FROM body_weight WHERE id = :id")
    abstract suspend fun getById(id: Long): BodyWeightEntity?

    @Query("UPDATE body_weight SET weightKg = :weightKg WHERE id = :id")
    abstract suspend fun updateWeight(id: Long, weightKg: Double)

    @Query("DELETE FROM body_weight WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /**
     * Saves [weightKg] for [date].
     *
     * With no [replacingId] this adds a reading, or replaces the one already on [date].
     * With a [replacingId] (editing a reading) the old reading is changed or moved: if the
     * date is unchanged only the weight is updated; if the date changed the old reading is
     * removed and the new date's reading (if any) is replaced. Either way exactly one reading
     * is left for the date, and no reading is left behind on the old date.
     */
    @Transaction
    open suspend fun save(date: LocalDate, weightKg: Double, replacingId: Long?) {
        if (replacingId != null) {
            val old = getById(replacingId)
            if (old != null && old.date == date) {
                updateWeight(replacingId, weightKg)
                return
            }
            if (old != null) delete(replacingId)
        }
        upsert(BodyWeightEntity(date = date, weightKg = weightKg))
    }
}
