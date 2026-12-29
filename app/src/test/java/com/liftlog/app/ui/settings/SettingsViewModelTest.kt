package com.liftlog.app.ui.settings

import com.liftlog.app.domain.model.BackupResult
import com.liftlog.app.domain.model.BackupSummary
import com.liftlog.app.domain.model.RestTimerRules
import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.BackupRepository
import com.liftlog.app.testing.FakeClock
import com.liftlog.app.testing.FakeSettingsRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private object NoBackups : BackupRepository {
        private val unused = BackupResult.Success(BackupSummary(0, 0, 0, 0, 0))
        override suspend fun export(uri: String): BackupResult = unused
        override suspend fun restore(uri: String): BackupResult = unused
    }

    private lateinit var settings: FakeSettingsRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        settings = FakeSettingsRepository()
        viewModel = SettingsViewModel(settings, NoBackups, FakeClock())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.collectState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    }

    private fun content(): SettingsUiState.Content = viewModel.uiState.value as SettingsUiState.Content

    @Test
    fun `starts with the defaults from the spec`() = runTest {
        collectState()

        val state = content()
        assertEquals(ThemeMode.SYSTEM, state.appearance.themeMode)
        assertFalse("dynamic color is opt-in", state.appearance.dynamicColor)
        assertEquals(WeightUnit.KG, state.weightUnit)
        assertEquals(RestTimerSettings(enabled = true, seconds = 90), state.restTimer)
        assertFalse("workout time is opt-in", state.showWorkoutTime)
    }

    @Test
    fun `workout time can be switched on and off`() = runTest {
        collectState()

        viewModel.onShowWorkoutTimeChanged(true)
        assertTrue(content().showWorkoutTime)

        viewModel.onShowWorkoutTimeChanged(false)
        assertFalse(content().showWorkoutTime)
    }

    @Test
    fun `theme, dynamic color and unit changes reach the state`() = runTest {
        collectState()

        viewModel.onThemeModeSelected(ThemeMode.DARK)
        viewModel.onDynamicColorChanged(true)
        viewModel.onWeightUnitSelected(WeightUnit.LB)

        val state = content()
        assertEquals(ThemeMode.DARK, state.appearance.themeMode)
        assertTrue(state.appearance.dynamicColor)
        assertEquals(WeightUnit.LB, state.weightUnit)
    }

    @Test
    fun `the rest timer switch is saved`() = runTest {
        collectState()

        viewModel.onRestTimerEnabledChanged(false)

        assertFalse(content().restTimer.enabled)
        assertEquals("the time is kept while it is off", 90, content().restTimer.seconds)
    }

    @Test
    fun `the default rest time moves one step per tap`() = runTest {
        collectState()

        viewModel.onRestSecondsStep(RestTimerRules.STEP_SECONDS)
        assertEquals(105, content().restTimer.seconds)

        viewModel.onRestSecondsStep(-RestTimerRules.STEP_SECONDS)
        viewModel.onRestSecondsStep(-RestTimerRules.STEP_SECONDS)
        assertEquals(75, content().restTimer.seconds)
    }

    @Test
    fun `the default rest time stops at the limits`() = runTest {
        collectState()

        repeat(100) { viewModel.onRestSecondsStep(-RestTimerRules.STEP_SECONDS) }
        assertEquals(RestTimerRules.MIN_SECONDS, content().restTimer.seconds)

        repeat(100) { viewModel.onRestSecondsStep(RestTimerRules.STEP_SECONDS) }
        assertEquals(RestTimerRules.MAX_SECONDS, content().restTimer.seconds)
    }
}
