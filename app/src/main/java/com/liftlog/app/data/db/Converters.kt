package com.liftlog.app.data.db

import androidx.room.TypeConverter
import java.time.LocalDate

/** Dates are stored as epoch days so they sort and range-query as plain integers. */
class Converters {
    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)
}
