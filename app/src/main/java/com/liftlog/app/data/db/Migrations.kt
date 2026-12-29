package com.liftlog.app.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 to 2: adds the table of user-added muscle groups. Nothing existing is touched: the
 * exercise table keeps its `muscleGroup` text column, which now also accepts `custom:<name>`.
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `custom_muscle_group` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))")
    }
}
