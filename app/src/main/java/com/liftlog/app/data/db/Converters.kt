package com.liftlog.app.data.db

import androidx.room.TypeConverter
import com.liftlog.app.domain.model.MuscleGroup
import java.time.LocalDate

/** Dates are stored as epoch days so they sort and range-query as plain integers. */
class Converters {
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    /** Muscle groups are stored as their key text ("CHEST", "custom:Neck"), as the old enum was stored by name. */
    @TypeConverter
    fun muscleGroupToKey(group: MuscleGroup?): String? = group?.key

    @TypeConverter
    fun keyToMuscleGroup(key: String?): MuscleGroup? = key?.let(::MuscleGroup)
}
