package com.liftlog.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.liftlog.app.domain.model.RestTimerRules
import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a device: DataStore's atomic file replace is unreliable on a Windows JVM. */
@RunWith(AndroidJUnit4::class)
class DataStoreSettingsRepositoryTest {

    private lateinit var scope: CoroutineScope
    private lateinit var file: File
    private lateinit var repository: DataStoreSettingsRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        file = File(context.cacheDir, "test-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        repository = DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope) { file },
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    @Test
    fun defaultsAreSystemThemeAndDynamicColorOff() = runTest {
        assertEquals(ThemeMode.SYSTEM, repository.themeMode.first())
        assertFalse(repository.dynamicColor.first())
    }

    @Test
    fun trueBlackAndOnboardingAreOffByDefaultAndSavedAndReadBack() = runTest {
        assertFalse(repository.trueBlack.first())
        assertFalse(repository.onboardingDone.first())

        repository.setTrueBlack(true)
        repository.setOnboardingDone()

        assertTrue(repository.trueBlack.first())
        assertTrue(repository.onboardingDone.first())
    }

    @Test
    fun weightUnitDefaultsToKilogramsAndIsSavedAndReadBack() = runTest {
        assertEquals(WeightUnit.KG, repository.weightUnit.first())

        repository.setWeightUnit(WeightUnit.LB)
        assertEquals(WeightUnit.LB, repository.weightUnit.first())

        repository.setWeightUnit(WeightUnit.KG)
        assertEquals(WeightUnit.KG, repository.weightUnit.first())
    }

    @Test
    fun restTimerDefaultsToOnAt90SecondsAndIsSavedAndReadBack() = runTest {
        assertEquals(RestTimerSettings(enabled = true, seconds = 90), repository.restTimer.first())

        repository.setRestTimerEnabled(false)
        repository.setRestSeconds(120)

        assertEquals(RestTimerSettings(enabled = false, seconds = 120), repository.restTimer.first())
    }

    @Test
    fun workoutTimeIsOffByDefaultAndIsSavedAndReadBack() = runTest {
        assertFalse(repository.showWorkoutTime.first())

        repository.setShowWorkoutTime(true)
        assertTrue(repository.showWorkoutTime.first())

        repository.setShowWorkoutTime(false)
        assertFalse(repository.showWorkoutTime.first())
    }

    @Test
    fun restSecondsAreKeptWithinTheAllowedRange() = runTest {
        repository.setRestSeconds(1)
        assertEquals(RestTimerRules.MIN_SECONDS, repository.restTimer.first().seconds)

        repository.setRestSeconds(100_000)
        assertEquals(RestTimerRules.MAX_SECONDS, repository.restTimer.first().seconds)
    }

    @Test
    fun themeModeIsSavedAndReadBack() = runTest {
        repository.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repository.themeMode.first())

        repository.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, repository.themeMode.first())
    }

    @Test
    fun dynamicColorIsSavedIndependentlyOfTheme() = runTest {
        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicColor(true)

        assertTrue(repository.dynamicColor.first())
        assertEquals(ThemeMode.DARK, repository.themeMode.first())

        repository.setDynamicColor(false)
        assertFalse(repository.dynamicColor.first())
    }
}
