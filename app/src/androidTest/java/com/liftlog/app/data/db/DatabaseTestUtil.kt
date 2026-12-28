package com.liftlog.app.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.liftlog.app.data.db.entity.ExerciseEntity
import com.liftlog.app.data.db.seed.ExerciseSeedCallback
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.MuscleGroup

/** In-memory database without seed data, so each test starts from an empty, known state. */
fun createEmptyInMemoryDatabase(): LiftLogDatabase {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return Room.inMemoryDatabaseBuilder(context, LiftLogDatabase::class.java)
        .allowMainThreadQueries()
        .build()
}

/** In-memory database created with the production seed callback. */
fun createSeededInMemoryDatabase(): LiftLogDatabase {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return Room.inMemoryDatabaseBuilder(context, LiftLogDatabase::class.java)
        .addCallback(ExerciseSeedCallback)
        .allowMainThreadQueries()
        .build()
}

fun exerciseEntity(
    name: String = "Test Exercise",
    muscleGroup: MuscleGroup = MuscleGroup.CHEST,
    equipment: Equipment = Equipment.BARBELL,
    isCustom: Boolean = true,
) = ExerciseEntity(name = name, muscleGroup = muscleGroup, equipment = equipment, isCustom = isCustom)
