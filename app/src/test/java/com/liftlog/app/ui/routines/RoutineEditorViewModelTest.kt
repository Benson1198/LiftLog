package com.liftlog.app.ui.routines

import androidx.lifecycle.SavedStateHandle
import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.MuscleGroup
import com.liftlog.app.domain.model.Routine
import com.liftlog.app.domain.model.RoutineExercise
import com.liftlog.app.domain.model.RoutineRules
import com.liftlog.app.testing.FakeExerciseRepository
import com.liftlog.app.testing.FakeRoutineRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineEditorViewModelTest {

    private val bench = Exercise(1, "Bench", MuscleGroup.CHEST, Equipment.BARBELL)
    private val squat = Exercise(2, "Squat", MuscleGroup.QUADS, Equipment.BARBELL)
    private val curl = Exercise(3, "Curl", MuscleGroup.BICEPS, Equipment.DUMBBELL)
    private val library = FakeExerciseRepository(listOf(bench, squat, curl))

    private val pushDay = Routine(
        id = 7,
        name = "Push day",
        exercises = listOf(
            RoutineExercise(id = 1, exercise = bench, position = 0, targetSets = 4),
            RoutineExercise(id = 2, exercise = curl, position = 1, targetSets = null),
        ),
    )

    private lateinit var routines: FakeRoutineRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        routines = FakeRoutineRepository(listOf(pushDay))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun editor(routineId: Long): RoutineEditorViewModel = RoutineEditorViewModel(
        savedStateHandle = SavedStateHandle(mapOf(RoutineEditorViewModel.ARG_ROUTINE_ID to routineId)),
        routines = routines,
        exercises = library,
    )

    private fun newEditor() = editor(RoutineEditorViewModel.NEW_ROUTINE_ID)

    private fun existingEditor() = editor(pushDay.id)

    private val RoutineEditorViewModel.content: RoutineEditorUiState.Content
        get() = uiState.value as RoutineEditorUiState.Content

    private val RoutineEditorViewModel.exerciseNames: List<String>
        get() = content.exercises.map { it.exercise.name }

    // --- Loading --------------------------------------------------------------------------------

    @Test
    fun `a new routine starts empty`() {
        val content = newEditor().content

        assertTrue(content.isNew)
        assertEquals("", content.initialName)
        assertTrue(content.exercises.isEmpty())
    }

    @Test
    fun `an existing routine loads with its name, order and target sets`() {
        val viewModel = existingEditor()

        assertFalse(viewModel.content.isNew)
        assertEquals("Push day", viewModel.content.initialName)
        assertEquals(listOf("Bench", "Curl"), viewModel.exerciseNames)
        // A missing target shows the default so the stepper always has a number.
        assertEquals(listOf(4, RoutineRules.DEFAULT_TARGET_SETS), viewModel.content.exercises.map { it.targetSets })
    }

    @Test
    fun `an unknown routine is reported as not found`() {
        val viewModel = editor(routineId = 404)

        assertEquals(RoutineEditorUiState.NotFound, viewModel.uiState.value)
    }

    // --- Editing --------------------------------------------------------------------------------

    @Test
    fun `picking an exercise appends it with the default target sets`() = runTest {
        val viewModel = newEditor()

        viewModel.onExercisePicked(squat.id)

        assertEquals(listOf("Squat"), viewModel.exerciseNames)
        assertEquals(RoutineRules.DEFAULT_TARGET_SETS, viewModel.content.exercises.single().targetSets)
    }

    @Test
    fun `the same exercise can be added twice and each copy is edited on its own`() = runTest {
        val viewModel = newEditor()
        viewModel.onExercisePicked(bench.id)
        viewModel.onExercisePicked(bench.id)
        val (first, second) = viewModel.content.exercises

        viewModel.onTargetSetsChange(second.key, +2)

        assertTrue(first.key != second.key)
        assertEquals(listOf(3, 5), viewModel.content.exercises.map { it.targetSets })
    }

    @Test
    fun `picking an exercise that no longer exists changes nothing`() = runTest {
        val viewModel = newEditor()

        viewModel.onExercisePicked(exerciseId = 999)

        assertTrue(viewModel.content.exercises.isEmpty())
    }

    @Test
    fun `an exercise can be removed`() {
        val viewModel = existingEditor()

        viewModel.onRemoveExercise(viewModel.content.exercises.first().key)

        assertEquals(listOf("Curl"), viewModel.exerciseNames)
    }

    @Test
    fun `exercises move up and down and stop at the ends`() {
        val viewModel = existingEditor()
        val (benchKey, curlKey) = viewModel.content.exercises.map { it.key }

        viewModel.onMoveExercise(benchKey, -1) // already first
        assertEquals(listOf("Bench", "Curl"), viewModel.exerciseNames)

        viewModel.onMoveExercise(benchKey, +1)
        assertEquals(listOf("Curl", "Bench"), viewModel.exerciseNames)

        viewModel.onMoveExercise(benchKey, +1) // already last
        assertEquals(listOf("Curl", "Bench"), viewModel.exerciseNames)

        viewModel.onMoveExercise(curlKey, +1)
        assertEquals(listOf("Bench", "Curl"), viewModel.exerciseNames)
    }

    @Test
    fun `target sets stay between the minimum and maximum`() {
        val viewModel = existingEditor()
        val key = viewModel.content.exercises.first().key

        repeat(RoutineRules.MAX_TARGET_SETS + 5) { viewModel.onTargetSetsChange(key, +1) }
        assertEquals(RoutineRules.MAX_TARGET_SETS, viewModel.content.exercises.first().targetSets)

        repeat(RoutineRules.MAX_TARGET_SETS + 5) { viewModel.onTargetSetsChange(key, -1) }
        assertEquals(RoutineRules.MIN_TARGET_SETS, viewModel.content.exercises.first().targetSets)
    }

    // --- Saving ---------------------------------------------------------------------------------

    @Test
    fun `saving a new routine creates it with trimmed name and ordered exercises`() = runTest {
        val viewModel = newEditor()
        viewModel.onExercisePicked(squat.id)
        viewModel.onExercisePicked(bench.id)
        viewModel.onTargetSetsChange(viewModel.content.exercises.last().key, +2)
        var done = 0

        viewModel.onSave("  Leg day  ") { done++ }

        val saved = routines.saves.single()
        assertEquals(null, saved.id)
        assertEquals("Leg day", saved.name)
        assertEquals(listOf<Pair<Long, Int?>>(2L to 3, 1L to 5), saved.exercises)
        assertEquals(1, done)
    }

    @Test
    fun `saving an existing routine updates it by id`() = runTest {
        val viewModel = existingEditor()
        viewModel.onRemoveExercise(viewModel.content.exercises.last().key)

        viewModel.onSave("Push day v2") {}

        val saved = routines.saves.single()
        assertEquals(7L, saved.id)
        assertEquals("Push day v2", saved.name)
        assertEquals(listOf<Pair<Long, Int?>>(1L to 4), saved.exercises)
    }

    @Test
    fun `saving without a name shows the name error and saves nothing`() = runTest {
        val viewModel = newEditor()
        viewModel.onExercisePicked(bench.id)
        var done = false

        viewModel.onSave("   ") { done = true }

        assertTrue(viewModel.content.showNameError)
        assertFalse(viewModel.content.showExercisesError)
        assertTrue(routines.saves.isEmpty())
        assertFalse(done)
    }

    @Test
    fun `saving without exercises shows the exercises error and saves nothing`() = runTest {
        val viewModel = newEditor()

        viewModel.onSave("Leg day") {}

        assertFalse(viewModel.content.showNameError)
        assertTrue(viewModel.content.showExercisesError)
        assertTrue(routines.saves.isEmpty())
    }

    @Test
    fun `saving with both missing shows both errors`() = runTest {
        val viewModel = newEditor()

        viewModel.onSave("") {}

        assertTrue(viewModel.content.showNameError)
        assertTrue(viewModel.content.showExercisesError)
    }

    @Test
    fun `typing a name or adding an exercise clears the matching error`() = runTest {
        val viewModel = newEditor()
        viewModel.onSave("") {}

        viewModel.onNameEdited()
        assertFalse(viewModel.content.showNameError)
        assertTrue(viewModel.content.showExercisesError)

        viewModel.onExercisePicked(bench.id)
        assertFalse(viewModel.content.showExercisesError)
    }

    @Test
    fun `a name longer than the limit is cut when saving`() = runTest {
        val viewModel = newEditor()
        viewModel.onExercisePicked(bench.id)

        viewModel.onSave("x".repeat(RoutineRules.MAX_NAME_LENGTH + 10)) {}

        assertEquals(RoutineRules.MAX_NAME_LENGTH, routines.saves.single().name.length)
    }

    @Test
    fun `a second save tap while saving is ignored`() = runTest {
        val viewModel = newEditor()
        viewModel.onExercisePicked(bench.id)
        var done = 0

        viewModel.onSave("Leg day") { done++ }
        viewModel.onSave("Leg day") { done++ }

        assertEquals(1, routines.saves.size)
        assertEquals(1, done)
    }

    // --- Leaving --------------------------------------------------------------------------------

    @Test
    fun `back with no changes leaves at once`() {
        val viewModel = existingEditor()
        var done = 0

        viewModel.onBackClick(typedName = "Push day") { done++ }

        assertEquals(1, done)
        assertFalse(viewModel.content.confirmingDiscard)
    }

    @Test
    fun `whitespace around the name is not a change`() {
        val viewModel = existingEditor()
        var done = 0

        viewModel.onBackClick(typedName = "  Push day ") { done++ }

        assertEquals(1, done)
    }

    @Test
    fun `back after renaming asks before discarding`() {
        val viewModel = existingEditor()
        var done = 0

        viewModel.onBackClick(typedName = "Pull day") { done++ }

        assertEquals(0, done)
        assertTrue(viewModel.content.confirmingDiscard)
    }

    @Test
    fun `back after changing exercises asks before discarding`() {
        val viewModel = existingEditor()
        viewModel.onTargetSetsChange(viewModel.content.exercises.first().key, +1)

        viewModel.onBackClick(typedName = "Push day") {}

        assertTrue(viewModel.content.confirmingDiscard)
    }

    @Test
    fun `changing something and changing it back is not a change`() {
        val viewModel = existingEditor()
        val key = viewModel.content.exercises.first().key
        viewModel.onTargetSetsChange(key, +1)
        viewModel.onTargetSetsChange(key, -1)
        var done = 0

        viewModel.onBackClick(typedName = "Push day") { done++ }

        assertEquals(1, done)
    }

    @Test
    fun `a new routine with a typed name asks before discarding but an untouched one does not`() = runTest {
        val untouched = newEditor()
        var done = 0
        untouched.onBackClick(typedName = "") { done++ }
        assertEquals(1, done)

        val started = newEditor()
        started.onBackClick(typedName = "Leg day") { done++ }
        assertEquals(1, done)
        assertTrue(started.content.confirmingDiscard)
    }

    @Test
    fun `confirming the discard leaves and dismissing it keeps editing`() {
        val viewModel = existingEditor()
        var done = 0
        viewModel.onBackClick(typedName = "Pull day") { done++ }

        viewModel.onDiscardDismissed()
        assertFalse(viewModel.content.confirmingDiscard)
        assertEquals(0, done)

        viewModel.onBackClick(typedName = "Pull day") { done++ }
        viewModel.onDiscardConfirmed { done++ }
        assertEquals(1, done)
        assertTrue(routines.saves.isEmpty())
    }

    @Test
    fun `leaving twice only closes once`() {
        val viewModel = existingEditor()
        var done = 0

        viewModel.onBackClick(typedName = "Push day") { done++ }
        viewModel.onBackClick(typedName = "Push day") { done++ }

        assertEquals(1, done)
    }

    // --- Deleting -------------------------------------------------------------------------------

    @Test
    fun `deleting asks first and then removes the routine`() = runTest {
        val viewModel = existingEditor()
        var done = 0

        viewModel.onDeleteClick()
        assertTrue(viewModel.content.confirmingDelete)
        assertTrue(routines.deleted.isEmpty())

        viewModel.onDeleteConfirmed { done++ }

        assertEquals(listOf(7L), routines.deleted)
        assertEquals(1, done)
    }

    @Test
    fun `dismissing the delete confirmation keeps the routine`() {
        val viewModel = existingEditor()
        viewModel.onDeleteClick()

        viewModel.onDeleteDismissed()

        assertFalse(viewModel.content.confirmingDelete)
        assertTrue(routines.deleted.isEmpty())
    }

    @Test
    fun `a routine that was never saved cannot be deleted`() = runTest {
        val viewModel = newEditor()

        viewModel.onDeleteClick()
        viewModel.onDeleteConfirmed {}

        assertFalse(viewModel.content.confirmingDelete)
        assertTrue(routines.deleted.isEmpty())
    }
}
