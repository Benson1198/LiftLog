package com.liftlog.app.ui.exercises

import androidx.lifecycle.SavedStateHandle
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.MuscleGroupSummary
import com.liftlog.app.domain.model.TrackingType
import com.liftlog.app.domain.repository.ExerciseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** In-memory stand-in for the real repository. */
internal class FakeLibraryRepository(initial: List<Exercise>) : ExerciseRepository {
    val exercises = MutableStateFlow(initial)
    val customGroups = MutableStateFlow<List<String>>(emptyList())
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeExercises(filter: ExerciseFilter): Flow<List<Exercise>> = exercises.map { all ->
        all.filter { exercise ->
            (filter.query.isBlank() || exercise.name.contains(filter.query.trim(), ignoreCase = true)) &&
                (filter.muscleGroup == null || exercise.muscleGroup == filter.muscleGroup) &&
                (filter.equipment == null || exercise.equipment == filter.equipment)
        }.sortedBy { it.name.lowercase() }
    }

    /** Test control: the ids "recently used", newest first. */
    val recentIds = MutableStateFlow<List<Long>>(emptyList())

    override fun observeRecentExercises(limit: Int): Flow<List<Exercise>> =
        combine(exercises, recentIds) { all, ids -> ids.mapNotNull { id -> all.firstOrNull { it.id == id } }.take(limit) }

    override fun observeMuscleGroups(): Flow<List<MuscleGroupSummary>> =
        combine(exercises, customGroups) { all, customNames ->
            val custom = (customNames.map { MuscleGroup.custom(it) } + all.map { it.muscleGroup }.filterNot { it.isBuiltIn })
                .distinct()
            (MuscleGroup.entries + custom).map { group -> MuscleGroupSummary(group, all.count { it.muscleGroup == group }) }
        }

    override suspend fun addMuscleGroup(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || customGroups.value.any { it.equals(trimmed, ignoreCase = true) }) return false
        customGroups.value += trimmed
        return true
    }

    override suspend fun renameMuscleGroup(group: MuscleGroup, newName: String): Boolean {
        val oldName = group.customName ?: return false
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        val others = (customGroups.value + exercises.value.mapNotNull { it.muscleGroup.customName }).filter { it != oldName }
        if (others.any { it.equals(trimmed, ignoreCase = true) }) return false
        val target = MuscleGroup.custom(trimmed)
        exercises.value = exercises.value.map { if (it.muscleGroup == group) it.copy(muscleGroup = target) else it }
        customGroups.value = customGroups.value.filter { it != oldName } + trimmed
        return true
    }

    override suspend fun deleteMuscleGroup(group: MuscleGroup): Boolean {
        val name = group.customName ?: return false
        if (exercises.value.any { it.muscleGroup == group }) return false
        customGroups.value = customGroups.value.filter { it != name }
        return true
    }

    override suspend fun getExercise(id: Long): Exercise? = exercises.value.firstOrNull { it.id == id }

    override suspend fun nameExists(name: String, excludeId: Long?): Boolean =
        exercises.value.any { it.id != excludeId && it.name.equals(name.trim(), ignoreCase = true) }

    override suspend fun createCustomExercise(
        name: String,
        muscleGroup: MuscleGroup,
        equipment: Equipment,
        tracking: TrackingType,
    ): Long {
        val id = nextId++
        exercises.value += Exercise(id, name.trim(), muscleGroup, equipment, isCustom = true, tracking = tracking)
        return id
    }

    override suspend fun updateCustomExercise(exercise: Exercise) {
        exercises.value = exercises.value.map { if (it.id == exercise.id && it.isCustom) exercise else it }
    }

    override suspend fun deleteCustomExercise(id: Long): Boolean {
        val target = exercises.value.firstOrNull { it.id == id && it.isCustom } ?: return false
        exercises.value -= target
        return true
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseLibraryViewModelTest {

    private val bench = Exercise(1, "Bench Press", MuscleGroup.CHEST, Equipment.BARBELL)
    private val fly = Exercise(2, "Dumbbell Fly", MuscleGroup.CHEST, Equipment.DUMBBELL)
    private val row = Exercise(3, "Barbell Row", MuscleGroup.BACK, Equipment.BARBELL)
    private val mine = Exercise(4, "My Lift", MuscleGroup.BACK, Equipment.OTHER, isCustom = true)

    private lateinit var repository: FakeLibraryRepository
    private lateinit var viewModel: ExerciseLibraryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeLibraryRepository(listOf(row, fly, bench, mine))
        viewModel = viewModelFor(MuscleGroup.BACK)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModelFor(group: MuscleGroup) = ExerciseLibraryViewModel(
        SavedStateHandle(mapOf(ExerciseLibraryViewModel.ARG_GROUP_KEY to group.key)),
        repository,
    )

    /** Keeps the WhileSubscribed state flow active for the duration of a test. */
    private fun TestScope.collectUiState() {
        // Unconfined so the collector starts immediately instead of waiting for the test to yield.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    private fun content() = viewModel.uiState.value as ExerciseLibraryUiState.Content

    @Test
    fun `shows only the exercises of the screen's muscle group, sorted by name`() = runTest {
        collectUiState()

        assertEquals(MuscleGroup.BACK, content().group)
        assertEquals(listOf("Barbell Row", "My Lift"), content().exercises.map { it.name })
    }

    @Test
    fun `a custom muscle group lists the exercises filed under it`() = runTest {
        val neck = MuscleGroup.custom("Neck")
        repository.exercises.value += Exercise(9, "Neck Curl", neck, Equipment.OTHER, isCustom = true)
        viewModel = viewModelFor(neck)
        collectUiState()

        assertEquals(neck, content().group)
        assertEquals(listOf("Neck Curl"), content().exercises.map { it.name })
    }

    @Test
    fun `an empty group is an empty list without an active filter`() = runTest {
        viewModel = viewModelFor(MuscleGroup.custom("Neck"))
        collectUiState()

        assertTrue(content().exercises.isEmpty())
        assertFalse(content().hasActiveFilter)
    }

    @Test
    fun `search narrows the list within the group`() = runTest {
        viewModel = viewModelFor(MuscleGroup.CHEST)
        collectUiState()

        viewModel.onQueryChange("fly")
        assertEquals(listOf("Dumbbell Fly"), content().exercises.map { it.name })
        assertTrue(content().hasActiveFilter)

        viewModel.onQueryChange("zzz")
        assertTrue(content().exercises.isEmpty())
    }

    @Test
    fun `tapping an equipment chip selects it and tapping again clears it`() = runTest {
        collectUiState()

        viewModel.onEquipmentClick(Equipment.OTHER)
        assertEquals(Equipment.OTHER, content().equipment)
        assertEquals(listOf("My Lift"), content().exercises.map { it.name })

        viewModel.onEquipmentClick(Equipment.OTHER)
        assertNull(content().equipment)
        assertFalse(content().hasActiveFilter)
        assertEquals(2, content().exercises.size)
    }

    @Test
    fun `clear filters resets the query and the equipment but not the group`() = runTest {
        collectUiState()
        viewModel.onQueryChange("bar")
        viewModel.onEquipmentClick(Equipment.BARBELL)

        viewModel.onClearFilters()

        assertEquals("", content().query)
        assertNull(content().equipment)
        assertEquals(MuscleGroup.BACK, content().group)
    }

    @Test
    fun `every muscle group is offered for the editor, including added ones`() = runTest {
        repository.addMuscleGroup("Neck")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.groups.collect() }

        assertEquals(MuscleGroup.entries + MuscleGroup.custom("Neck"), viewModel.groups.value)
    }

    @Test
    fun `add sheet starts from this screen's group and the equipment filter`() = runTest {
        collectUiState()
        viewModel.onEquipmentClick(Equipment.CABLE)

        viewModel.onAddClick()

        val editor = viewModel.editor.value!!
        assertFalse(editor.isEditing)
        assertEquals(MuscleGroup.BACK, editor.muscleGroup)
        assertEquals(Equipment.CABLE, editor.equipment)
    }

    @Test
    fun `add sheet without an equipment filter defaults to barbell`() = runTest {
        collectUiState()

        viewModel.onAddClick()

        assertEquals(Equipment.BARBELL, viewModel.editor.value!!.equipment)
    }

    @Test
    fun `a new exercise logs weight and reps, but in the cardio group it starts with time, distance and calories`() = runTest {
        viewModel.onAddClick()
        assertEquals(TrackingType.WEIGHT_REPS, viewModel.editor.value!!.tracking)

        val cardioViewModel = viewModelFor(MuscleGroup.CARDIO)
        cardioViewModel.onAddClick()
        assertEquals(TrackingType.CARDIO, cardioViewModel.editor.value!!.tracking)
    }

    @Test
    fun `the chosen tracking type is saved with a new exercise and kept when editing`() = runTest {
        viewModel.onAddClick()
        viewModel.onEditorTrackingSelected(TrackingType.TIME_SKIPS)
        viewModel.onSaveClick("Double Unders")
        val created = repository.exercises.value.single { it.name == "Double Unders" }
        assertEquals(TrackingType.TIME_SKIPS, created.tracking)

        viewModel.onExerciseClick(created)
        assertEquals(TrackingType.TIME_SKIPS, viewModel.editor.value!!.tracking)
    }

    @Test
    fun `saving a new exercise trims the name, creates it and closes the sheet`() = runTest {
        viewModel.onAddClick()
        viewModel.onEditorMuscleGroupSelected(MuscleGroup.QUADS)
        viewModel.onEditorEquipmentSelected(Equipment.BARBELL)

        viewModel.onSaveClick("  Zercher Squat ")

        val created = repository.exercises.value.single { it.name == "Zercher Squat" }
        assertTrue(created.isCustom)
        assertEquals(MuscleGroup.QUADS, created.muscleGroup)
        assertNull(viewModel.editor.value)
    }

    @Test
    fun `an exercise can be saved under a custom muscle group`() = runTest {
        val neck = MuscleGroup.custom("Neck")
        viewModel.onAddClick()
        viewModel.onEditorMuscleGroupSelected(neck)

        viewModel.onSaveClick("Neck Curl")

        assertEquals(neck, repository.exercises.value.single { it.name == "Neck Curl" }.muscleGroup)
    }

    @Test
    fun `a blank name is rejected and the sheet stays open`() = runTest {
        viewModel.onAddClick()

        viewModel.onSaveClick("   ")

        assertEquals(ExerciseNameError.REQUIRED, viewModel.editor.value!!.nameError)
        assertEquals(4, repository.exercises.value.size)
    }

    @Test
    fun `a duplicate name is rejected ignoring case, and typing clears the error`() = runTest {
        viewModel.onAddClick()

        viewModel.onSaveClick("bench press")
        assertEquals(ExerciseNameError.TAKEN, viewModel.editor.value!!.nameError)
        assertEquals(4, repository.exercises.value.size)

        viewModel.onEditorNameEdited()
        assertNull(viewModel.editor.value!!.nameError)
    }

    @Test
    fun `only custom exercises open for editing`() = runTest {
        viewModel.onExerciseClick(bench)
        assertNull(viewModel.editor.value)

        viewModel.onExerciseClick(mine)
        val editor = viewModel.editor.value!!
        assertEquals(mine.id, editor.exerciseId)
        assertEquals("My Lift", editor.name)
        assertTrue(editor.isEditing)
    }

    @Test
    fun `editing a custom exercise can keep its own name and saves changes`() = runTest {
        viewModel.onExerciseClick(mine)
        viewModel.onEditorEquipmentSelected(Equipment.CABLE)

        viewModel.onSaveClick("My Lift")

        assertNull(viewModel.editor.value)
        assertEquals(Equipment.CABLE, repository.exercises.value.single { it.id == mine.id }.equipment)
    }

    @Test
    fun `delete asks for confirmation first, then removes the exercise`() = runTest {
        viewModel.onExerciseClick(mine)

        viewModel.onDeleteClick()
        assertTrue(viewModel.editor.value!!.confirmingDelete)
        assertNotNull(repository.getExercise(mine.id))

        viewModel.onDeleteDismiss()
        assertFalse(viewModel.editor.value!!.confirmingDelete)
        assertNotNull(repository.getExercise(mine.id))

        viewModel.onDeleteClick()
        viewModel.onDeleteConfirm()
        assertNull(repository.getExercise(mine.id))
        assertNull(viewModel.editor.value)
    }

    @Test
    fun `dismissing the sheet discards unsaved edits`() = runTest {
        viewModel.onAddClick()

        viewModel.onEditorDismiss()

        assertNull(viewModel.editor.value)
        assertEquals(4, repository.exercises.value.size)
    }
}
