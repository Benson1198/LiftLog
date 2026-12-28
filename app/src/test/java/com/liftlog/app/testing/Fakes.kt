package com.liftlog.app.testing

import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** A clock the test controls: [now] for timestamps and [todayDate] for "today". */
class FakeClock(
    var now: Long = 10_000L,
    var todayDate: LocalDate = LocalDate.of(2026, 12, 28),
) : Clock {
    override fun nowMillis(): Long = now

    override fun today(): LocalDate = todayDate
}

class FakeSettingsRepository(initialUnit: WeightUnit = WeightUnit.KG) : SettingsRepository {
    val unit = MutableStateFlow(initialUnit)
    override val themeMode: Flow<ThemeMode> = MutableStateFlow(ThemeMode.SYSTEM)
    override val dynamicColor: Flow<Boolean> = MutableStateFlow(false)
    override val weightUnit: Flow<WeightUnit> = unit

    override suspend fun setThemeMode(mode: ThemeMode) = Unit

    override suspend fun setDynamicColor(enabled: Boolean) = Unit

    override suspend fun setWeightUnit(unit: WeightUnit) {
        this.unit.value = unit
    }
}

/** Base for fakes that only need a few workout methods; everything else fails loudly if called. */
abstract class UnsupportedWorkoutRepository : WorkoutRepository {
    override fun observeWorkout(id: Long): Flow<Workout?> = unsupported()
    override fun observeActiveWorkout(): Flow<Workout?> = unsupported()
    override fun observeWorkoutsBetween(start: LocalDate, end: LocalDate): Flow<List<Workout>> = unsupported()
    override fun observeWorkoutSummaries(): Flow<List<WorkoutSummary>> = unsupported()
    override fun observeWorkoutDates(): Flow<List<LocalDate>> = unsupported()
    override suspend fun startWorkout(date: LocalDate, name: String?): Long = unsupported()
    override suspend fun startWorkoutFromRoutine(routineId: Long, date: LocalDate): Long = unsupported()
    override suspend fun finishWorkout(id: Long): Unit = unsupported()
    override suspend fun reopenWorkout(id: Long): Unit = unsupported()
    override suspend fun updateWorkoutDetails(id: Long, name: String?, note: String?, date: LocalDate): Unit = unsupported()
    override suspend fun deleteWorkout(id: Long): Unit = unsupported()
    override suspend fun addExercise(workoutId: Long, exerciseId: Long): Long = unsupported()
    override suspend fun removeExercise(workoutExerciseId: Long): Unit = unsupported()
    override suspend fun addSet(workoutExerciseId: Long, weightKg: Double, reps: Int, isWarmup: Boolean, note: String?): Long =
        unsupported()
    override suspend fun updateSet(setId: Long, weightKg: Double, reps: Int, isWarmup: Boolean, note: String?): Unit = unsupported()
    override suspend fun updateSetWeightAndReps(setId: Long, weightKg: Double, reps: Int): Unit = unsupported()
    override suspend fun setSetWarmup(setId: Long, isWarmup: Boolean): Unit = unsupported()
    override suspend fun setSetNote(setId: Long, note: String?): Unit = unsupported()
    override suspend fun setSetCompleted(setId: Long, completed: Boolean): Unit = unsupported()
    override suspend fun duplicateSet(setId: Long): Long? = unsupported()
    override suspend fun deleteSet(setId: Long): Unit = unsupported()

    private fun unsupported(): Nothing = error("Not used by this test")
}

