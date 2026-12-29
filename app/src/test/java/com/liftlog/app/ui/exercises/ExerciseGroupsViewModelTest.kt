package com.liftlog.app.ui.exercises

import com.liftlog.app.domain.model.Equipment
import com.liftlog.app.domain.model.Exercise
import com.liftlog.app.domain.model.MuscleGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseGroupsViewModelTest {

    private val builtInNames = listOf("Chest", "Back", "Biceps")

    private lateinit var repository: FakeLibraryRepository
    private lateinit var viewModel: ExerciseGroupsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeLibraryRepository(
            listOf(
                Exercise(1, "Bench Press", MuscleGroup.CHEST, Equipment.BARBELL),
                Exercise(2, "Dumbbell Fly", MuscleGroup.CHEST, Equipment.DUMBBELL),
            ),
        )
        viewModel = ExerciseGroupsViewModel(repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    private fun groups() = (viewModel.uiState.value as ExerciseGroupsUiState.Content).groups

    @Test
    fun `lists every built-in group in order with its exercise count`() = runTest {
        collectState()

        assertEquals(MuscleGroup.entries, groups().map { it.group })
        assertEquals(2, groups().first { it.group == MuscleGroup.CHEST }.exerciseCount)
        assertEquals(0, groups().first { it.group == MuscleGroup.BACK }.exerciseCount)
    }

    @Test
    fun `adding a group trims the name, closes the dialog and lists the group after the built-in ones`() = runTest {
        collectState()
        viewModel.onAddClick()
        assertNotNull(viewModel.addDialog.value)

        viewModel.onAddConfirm("  Neck ", builtInNames)

        assertNull(viewModel.addDialog.value)
        assertEquals(MuscleGroup.custom("Neck"), groups().last().group)
        assertEquals(0, groups().last().exerciseCount)
    }

    @Test
    fun `a blank name is rejected and the dialog stays open`() = runTest {
        collectState()
        viewModel.onAddClick()

        viewModel.onAddConfirm("   ", builtInNames)

        assertEquals(MuscleGroupNameError.REQUIRED, viewModel.addDialog.value!!.error)
        assertEquals(MuscleGroup.entries.size, groups().size)
    }

    @Test
    fun `the name of a built-in group is rejected whatever its case`() = runTest {
        collectState()
        viewModel.onAddClick()

        viewModel.onAddConfirm("chest", builtInNames)

        assertEquals(MuscleGroupNameError.TAKEN, viewModel.addDialog.value!!.error)
        assertEquals(MuscleGroup.entries.size, groups().size)
    }

    @Test
    fun `adding the same group twice is rejected, and typing clears the error`() = runTest {
        collectState()
        viewModel.onAddClick()
        viewModel.onAddConfirm("Neck", builtInNames)
        viewModel.onAddClick()

        viewModel.onAddConfirm("NECK", builtInNames)
        assertEquals(MuscleGroupNameError.TAKEN, viewModel.addDialog.value!!.error)

        viewModel.onNameEdited()
        assertNull(viewModel.addDialog.value!!.error)
        assertTrue(groups().count { it.group.customName != null } == 1)
    }

    @Test
    fun `cancelling the dialog adds nothing`() = runTest {
        collectState()
        viewModel.onAddClick()

        viewModel.onAddDismiss()
        viewModel.onAddConfirm("Neck", builtInNames)

        assertNull(viewModel.addDialog.value)
        assertEquals(MuscleGroup.entries.size, groups().size)
    }
}
