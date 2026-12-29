package com.liftlog.app.testing

import com.liftlog.app.data.repository.Clock
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroupSummary
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.model.PersonalRecord
import com.liftlog.app.domain.model.PreviousPerformance
import com.liftlog.app.domain.model.RestTimerRules
import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.Routine
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.Workout
import com.liftlog.app.domain.model.WorkoutSet
import com.liftlog.app.domain.model.WorkoutSummary
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.ExerciseRepository
import com.liftlog.app.domain.repository.PersonalRecordRepository
import com.liftlog.app.domain.repository.RoutineRepository
import com.liftlog.app.domain.repository.SettingsRepository
import com.liftlog.app.domain.repository.WorkoutRepository
import com.liftlog.app.domain.timer.RestTimer
import com.liftlog.app.domain.timer.RestTimerState
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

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
    val theme = MutableStateFlow(ThemeMode.SYSTEM)
    val dynamic = MutableStateFlow(false)
    override val themeMode: Flow<ThemeMode> = theme
    override val dynamicColor: Flow<Boolean> = dynamic
    override val weightUnit: Flow<WeightUnit> = unit

    val black = MutableStateFlow(false)
    override val trueBlack: Flow<Boolean> = black

    val onboarded = MutableStateFlow(true)
    override val onboardingDone: Flow<Boolean> = onboarded

    override suspend fun setTrueBlack(enabled: Boolean) {
        black.value = enabled
    }

    override suspend fun setOnboardingDone() {
        onboarded.value = true
    }

    val rest = MutableStateFlow(RestTimerSettings())
    override val restTimer: Flow<RestTimerSettings> = rest

    val showTime = MutableStateFlow(false)
    override val showWorkoutTime: Flow<Boolean> = showTime

    override suspend fun setShowWorkoutTime(show: Boolean) {
        showTime.value = show
    }

    override suspend fun setRestTimerEnabled(enabled: Boolean) {
        rest.value = rest.value.copy(enabled = enabled)
    }

    override suspend fun setRestSeconds(seconds: Int) {
        rest.value = rest.value.copy(seconds = RestTimerRules.clampSeconds(seconds))
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        theme.value = mode
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dynamic.value = enabled
    }

    override suspend fun setWeightUnit(unit: WeightUnit) {
        this.unit.value = unit
    }
}

/** A rest timer that only records what it was asked to do; tests set [state] to simulate time passing. */
class FakeRestTimer : RestTimer {
    override val state = MutableStateFlow<RestTimerState>(RestTimerState.Idle)
    val started = mutableListOf<Int>()
    val adjustments = mutableListOf<Int>()
    var stopCount = 0

    override fun start(seconds: Int) {
        started += seconds
    }

    override fun adjust(deltaSeconds: Int) {
        adjustments += deltaSeconds
    }

    override fun stop() {
        stopCount++
    }
}

/** In-memory routines that record what the ViewModel under test asked for. */
class FakeRoutineRepository(initial: List<Routine> = emptyList()) : RoutineRepository {
    val routines = MutableStateFlow(initial)

    data class Saved(val id: Long?, val name: String, val exercises: List<Pair<Long, Int?>>)

    /** Every createRoutine (id null) and updateRoutine call, in order. */
    val saves = mutableListOf<Saved>()
    val deleted = mutableListOf<Long>()
    val savedFromWorkout = mutableListOf<Pair<Long, String>>()
    var createFromWorkoutResult: Long? = 99L
    var updateResult = true

    override fun observeRoutines(): Flow<List<Routine>> = routines

    override fun observeRoutine(id: Long): Flow<Routine?> = routines.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun createRoutine(name: String, exercises: List<Pair<Long, Int?>>): Long {
        saves += Saved(id = null, name = name, exercises = exercises)
        return 100L + saves.size
    }

    override suspend fun createRoutineFromWorkout(workoutId: Long, name: String): Long? {
        savedFromWorkout += workoutId to name
        return createFromWorkoutResult
    }

    override suspend fun updateRoutine(id: Long, name: String, exercises: List<Pair<Long, Int?>>): Boolean {
        saves += Saved(id = id, name = name, exercises = exercises)
        return updateResult
    }

    override suspend fun renameRoutine(id: Long, name: String) = Unit

    override suspend fun deleteRoutine(id: Long) {
        deleted += id
    }
}

/** Serves a fixed set of exercises; creating, editing or deleting them is not needed by the tests using it. */
/** Records are set directly by tests through [records]; the same list is returned for every workout/exercise. */
class FakePersonalRecordRepository(initial: List<PersonalRecord> = emptyList()) : PersonalRecordRepository {
    val records = MutableStateFlow(initial)

    override fun observeForWorkout(workoutId: Long): Flow<List<PersonalRecord>> = records

    override fun observeForExercise(exerciseId: Long): Flow<List<PersonalRecord>> =
        records.map { list -> list.filter { it.exerciseId == exerciseId } }
}

class FakeExerciseRepository(private val all: List<Exercise>) : ExerciseRepository {
    override fun observeExercises(filter: ExerciseFilter): Flow<List<Exercise>> = MutableStateFlow(all)

    override fun observeRecentExercises(limit: Int): Flow<List<Exercise>> = error("Not used by this test")
    override fun observeMuscleGroups(): Flow<List<MuscleGroupSummary>> = error("Not used by this test")

    override suspend fun addMuscleGroup(name: String): Boolean = error("Not used by this test")

    override suspend fun renameMuscleGroup(group: MuscleGroup, newName: String): Boolean = error("Not used by this test")

    override suspend fun deleteMuscleGroup(group: MuscleGroup): Boolean = error("Not used by this test")

    override suspend fun getExercise(id: Long): Exercise? = all.firstOrNull { it.id == id }

    override suspend fun nameExists(name: String, excludeId: Long?): Boolean = error("Not used by this test")

    override suspend fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
        tracking: TrackingType,
    ): Long =
        error("Not used by this test")

    override suspend fun updateCustomExercise(exercise: Exercise): Unit = error("Not used by this test")

    override suspend fun deleteCustomExercise(id: Long): Boolean = error("Not used by this test")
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
    override suspend fun startWorkoutFromPrevious(sourceId: Long, date: LocalDate): Long? = unsupported()
    override suspend fun previousPerformance(exerciseId: Long, excludeWorkoutId: Long, onOrBefore: LocalDate): PreviousPerformance? =
        unsupported()
    override suspend fun addExercise(workoutId: Long, exerciseId: Long): Long = unsupported()
    override suspend fun removeExercise(workoutExerciseId: Long): Unit = unsupported()
    override suspend fun addSet(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        isWarmup: Boolean,
        note: String?,
        durationSeconds: Int,
        distanceMeters: Double,
        calories: Int,
    ): Long = unsupported()
    override suspend fun updateSetCardioValues(setId: Long, durationSeconds: Int, distanceMeters: Double, calories: Int): Unit =
        unsupported()
    override suspend fun updateSet(setId: Long, weightKg: Double, reps: Int, isWarmup: Boolean, note: String?): Unit = unsupported()
    override suspend fun updateSetWeightAndReps(setId: Long, weightKg: Double, reps: Int): Unit = unsupported()
    override suspend fun setSetWarmup(setId: Long, isWarmup: Boolean): Unit = unsupported()
    override suspend fun setSetNote(setId: Long, note: String?): Unit = unsupported()
    override suspend fun setSetCompleted(setId: Long, completed: Boolean): Unit = unsupported()
    override suspend fun duplicateSet(setId: Long): Long? = unsupported()
    override suspend fun deleteSet(setId: Long): Unit = unsupported()
    override suspend fun restoreSet(workoutExerciseId: Long, set: WorkoutSet): Long? = unsupported()
    override suspend fun copyWorkout(sourceId: Long, date: LocalDate): Long? = unsupported()

    private fun unsupported(): Nothing = error("Not used by this test")
}

