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

/**
 * Version 2 to 3: cardio tracking. Exercises get a `tracking` type (weight and reps unless set
 * otherwise) and sets get time, distance and calories (all 0 for existing sets). The preloaded
 * cardio machines switch to time, distance and calories and Jump Rope to time and skips; user-created
 * exercises and all logged sets keep their values.
 */
val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercise` ADD COLUMN `tracking` TEXT NOT NULL DEFAULT 'WEIGHT_REPS'")
        db.execSQL("ALTER TABLE `workout_set` ADD COLUMN `durationSec` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workout_set` ADD COLUMN `distanceM` REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `workout_set` ADD COLUMN `calories` INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            "UPDATE `exercise` SET `tracking` = 'CARDIO' WHERE `isCustom` = 0 AND `name` IN " +
                "('Treadmill Run', 'Stationary Bike', 'Rowing Machine', 'Elliptical')",
        )
        db.execSQL("UPDATE `exercise` SET `tracking` = 'TIME_SKIPS' WHERE `isCustom` = 0 AND `name` = 'Jump Rope'")
    }
}
