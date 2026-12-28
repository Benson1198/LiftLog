package com.liftlog.app.ui.exercises

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.ExerciseFilter
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.repository.ExerciseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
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
private class FakeExerciseRepository(initial: List<Exercise>) : ExerciseRepository {
    val exercises = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeExercises(filter: ExerciseFilter): Flow<List<Exercise>> = exercises.map { all ->
        all.filter { exercise ->
            (filter.query.isBlank() || exercise.name.contains(filter.query.trim(), ignoreCase = true)) &&
                (filter.muscleGroup == null || exercise.muscleGroup == filter.muscleGroup) &&
                (filter.equipment == null || exercise.equipment == filter.equipment)
        }.sortedBy { it.name.lowercase() }
    }

    override suspend fun getExercise(id: Long): Exercise? = exercises.value.firstOrNull { it.id == id }

    override suspend fun nameExists(name: String, excludeId: Long?): Boolean =
        exercises.value.any { it.id != excludeId && it.name.equals(name.trim(), ignoreCase = true) }

    override suspend fun createCustomExercise(name: String, muscleGroup: MuscleGroup, equipment: Equipment): Long {
        val id = nextId++
        exercises.value += Exercise(id, name.trim(), muscleGroup, equipment, isCustom = true)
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

    private lateinit var repository: FakeExerciseRepository
    private lateinit var viewModel: ExerciseLibraryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeExerciseRepository(listOf(row, fly, bench, mine))
        viewModel = ExerciseLibraryViewModel(repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Keeps the WhileSubscribed state flow active for the duration of a test. */
    private fun TestScope.collectUiState() {
        // Unconfined so the collector starts immediately instead of waiting for the test to yield.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    private fun content() = viewModel.uiState.value as ExerciseLibraryUiState.Content

    @Test
    fun `groups exercises by muscle group in enum order, sorted by name`() = runTest {
        collectUiState()

        val sections = content().sections
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BACK), sections.map { it.muscleGroup })
        assertEquals(listOf("Bench Press", "Dumbbell Fly"), sections[0].exercises.map { it.name })
        assertEquals(listOf("Barbell Row", "My Lift"), sections[1].exercises.map { it.name })
    }

    @Test
    fun `search narrows the list and an empty result has no sections`() = runTest {
        collectUiState()

        viewModel.onQueryChange("fly")
        assertEquals(listOf("Dumbbell Fly"), content().sections.flatMap { it.exercises }.map { it.name })
        assertTrue(content().hasActiveFilter)

        viewModel.onQueryChange("zzz")
        assertTrue(content().sections.isEmpty())
    }

    @Test
    fun `tapping a filter chip selects it and tapping again clears it`() = runTest {
        collectUiState()

        viewModel.onMuscleGroupClick(MuscleGroup.BACK)
        assertEquals(listOf(MuscleGroup.BACK), content().sections.map { it.muscleGroup })

        viewModel.onEquipmentClick(Equipment.OTHER)
        assertEquals(listOf("My Lift"), content().sections.flatMap { it.exercises }.map { it.name })

        viewModel.onEquipmentClick(Equipment.OTHER)
        viewModel.onMuscleGroupClick(MuscleGroup.BACK)
        assertFalse(content().hasActiveFilter)
        assertEquals(4, content().sections.sumOf { it.exercises.size })
    }

    @Test
    fun `clear filters resets query and chips`() = runTest {
        collectUiState()
        viewModel.onQueryChange("bench")
        viewModel.onMuscleGroupClick(MuscleGroup.CHEST)
        viewModel.onEquipmentClick(Equipment.BARBELL)

        viewModel.onClearFilters()

        assertEquals(ExerciseFilter(), content().filter)
    }

    @Test
    fun `add sheet starts from the active filters`() = runTest {
        collectUiState()
        viewModel.onMuscleGroupClick(MuscleGroup.BACK)
        viewModel.onEquipmentClick(Equipment.CABLE)

        viewModel.onAddClick()

        val editor = viewModel.editor.value!!
        assertFalse(editor.isEditing)
        assertEquals(MuscleGroup.BACK, editor.muscleGroup)
        assertEquals(Equipment.CABLE, editor.equipment)
    }

    @Test
    fun `saving a new exercise trims the name, creates it and closes the sheet`() = runTest {
        viewModel.onAddClick()
        viewModel.onEditorNameChange("  Zercher Squat ")
        viewModel.onEditorMuscleGroupSelected(MuscleGroup.QUADS)
        viewModel.onEditorEquipmentSelected(Equipment.BARBELL)

        viewModel.onSaveClick()

        val created = repository.exercises.value.single { it.name == "Zercher Squat" }
        assertTrue(created.isCustom)
        assertEquals(MuscleGroup.QUADS, created.muscleGroup)
        assertNull(viewModel.editor.value)
    }

    @Test
    fun `a blank name is rejected and the sheet stays open`() = runTest {
        viewModel.onAddClick()
        viewModel.onEditorNameChange("   ")

        viewModel.onSaveClick()

        assertEquals(ExerciseNameError.REQUIRED, viewModel.editor.value!!.nameError)
        assertEquals(4, repository.exercises.value.size)
    }

    @Test
    fun `a duplicate name is rejected ignoring case, and typing clears the error`() = runTest {
        viewModel.onAddClick()
        viewModel.onEditorNameChange("bench press")

        viewModel.onSaveClick()
        assertEquals(ExerciseNameError.TAKEN, viewModel.editor.value!!.nameError)
        assertEquals(4, repository.exercises.value.size)

        viewModel.onEditorNameChange("bench press 2")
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

        viewModel.onSaveClick()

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
        viewModel.onEditorNameChange("Draft")

        viewModel.onEditorDismiss()

        assertNull(viewModel.editor.value)
        assertEquals(4, repository.exercises.value.size)
    }
}
