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

    @Test
    fun `renaming a user group moves its exercises and closes the dialog`() = runTest {
        collectState()
        viewModel.onAddClick()
        viewModel.onAddConfirm("Neck", builtInNames)
        repository.createCustomExercise("Neck Curl", MuscleGroup.custom("Neck"), Equipment.OTHER)

        viewModel.onRenameClick(MuscleGroup.custom("Neck"))
        viewModel.onRenameConfirm("  Neck and traps ", builtInNames)

        assertNull(viewModel.renameDialog.value)
        assertEquals(MuscleGroup.custom("Neck and traps"), repository.exercises.value.single { it.name == "Neck Curl" }.muscleGroup)
        val custom = groups().filter { !it.group.isBuiltIn }
        assertEquals(listOf(MuscleGroup.custom("Neck and traps")), custom.map { it.group })
        assertEquals(1, custom.single().exerciseCount)
    }

    @Test
    fun `renaming to a taken, built-in or blank name keeps the dialog open with an error`() = runTest {
        collectState()
        listOf("Neck", "Grip").forEach {
            viewModel.onAddClick()
            viewModel.onAddConfirm(it, builtInNames)
        }
        viewModel.onRenameClick(MuscleGroup.custom("Grip"))

        viewModel.onRenameConfirm("neck", builtInNames)
        assertEquals(MuscleGroupNameError.TAKEN, viewModel.renameDialog.value!!.error)
        viewModel.onNameEdited()
        assertNull(viewModel.renameDialog.value!!.error)

        viewModel.onRenameConfirm("CHEST", builtInNames)
        assertEquals(MuscleGroupNameError.TAKEN, viewModel.renameDialog.value!!.error)

        viewModel.onRenameConfirm("   ", builtInNames)
        assertEquals(MuscleGroupNameError.REQUIRED, viewModel.renameDialog.value!!.error)
    }

    @Test
    fun `a built-in group cannot be renamed or deleted`() = runTest {
        viewModel.onRenameClick(MuscleGroup.CHEST)
        viewModel.onDeleteClick(MuscleGroup.CHEST)

        assertNull(viewModel.renameDialog.value)
        assertNull(viewModel.deleteTarget.value)
    }

    @Test
    fun `confirming a delete removes an empty user group, and cancelling keeps it`() = runTest {
        collectState()
        viewModel.onAddClick()
        viewModel.onAddConfirm("Neck", builtInNames)

        viewModel.onDeleteClick(MuscleGroup.custom("Neck"))
        viewModel.onDeleteDismiss()
        assertTrue(groups().any { it.group == MuscleGroup.custom("Neck") })

        viewModel.onDeleteClick(MuscleGroup.custom("Neck"))
        viewModel.onDeleteConfirm()

        assertNull(viewModel.deleteTarget.value)
        assertTrue(groups().none { it.group == MuscleGroup.custom("Neck") })
    }

    @Test
    fun `a user group that still has exercises is not deleted`() = runTest {
        collectState()
        repository.createCustomExercise("Neck Curl", MuscleGroup.custom("Neck"), Equipment.OTHER)

        viewModel.onDeleteClick(MuscleGroup.custom("Neck"))
        viewModel.onDeleteConfirm()

        assertTrue(groups().any { it.group == MuscleGroup.custom("Neck") })
    }
}
