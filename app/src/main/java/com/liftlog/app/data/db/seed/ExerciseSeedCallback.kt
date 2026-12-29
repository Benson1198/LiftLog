package com.liftlog.app.data.db.seed

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Inserts the preloaded exercises when the database file is first created.
 *
 * Runs synchronously inside the creation transaction, so the database is never
 * visible without its seed data, even if the app is killed mid-start.
 * Column names must match [com.liftlog.app.data.db.entity.ExerciseEntity];
 * a test checks that the seeded rows can be read back through the DAO.
 */
object ExerciseSeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        ExerciseSeed.all.forEach { seed ->
            db.execSQL(
                "INSERT INTO exercise (name, muscleGroup, equipment, isCustom, tracking) VALUES (?, ?, ?, 0, ?)",
                arrayOf<Any>(seed.name, seed.muscleGroup.key, seed.equipment.name, seed.tracking.name),
            )
        }
    }
}
