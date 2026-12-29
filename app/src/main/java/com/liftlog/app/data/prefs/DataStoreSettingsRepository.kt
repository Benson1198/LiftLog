package com.liftlog.app.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.liftlog.app.domain.model.RestTimerRules
import com.liftlog.app.domain.model.RestTimerSettings
import com.liftlog.app.domain.model.ThemeMode
import com.liftlog.app.domain.model.WeightUnit
import com.liftlog.app.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val themeMode: Flow<ThemeMode> = preferences
        .map { prefs -> ThemeMode.fromName(prefs[KEY_THEME_MODE]) }
        .distinctUntilChanged()

    override val dynamicColor: Flow<Boolean> = preferences
        .map { prefs -> prefs[KEY_DYNAMIC_COLOR] ?: DEFAULT_DYNAMIC_COLOR }
        .distinctUntilChanged()

    override val weightUnit: Flow<WeightUnit> = preferences
        .map { prefs -> WeightUnit.entries.firstOrNull { it.name == prefs[KEY_WEIGHT_UNIT] } ?: WeightUnit.KG }
        .distinctUntilChanged()

    override val restTimer: Flow<RestTimerSettings> = preferences
        .map { prefs ->
            RestTimerSettings(
                enabled = prefs[KEY_REST_ENABLED] ?: RestTimerRules.DEFAULT_ENABLED,
                seconds = RestTimerRules.clampSeconds(prefs[KEY_REST_SECONDS] ?: RestTimerRules.DEFAULT_SECONDS),
            )
        }
        .distinctUntilChanged()

    override val showWorkoutTime: Flow<Boolean> = preferences
        .map { prefs -> prefs[KEY_SHOW_WORKOUT_TIME] ?: DEFAULT_SHOW_WORKOUT_TIME }
        .distinctUntilChanged()

    override suspend fun setShowWorkoutTime(show: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SHOW_WORKOUT_TIME] = show }
    }

    override suspend fun setRestTimerEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_REST_ENABLED] = enabled }
    }

    override suspend fun setRestSeconds(seconds: Int) {
        dataStore.edit { prefs -> prefs[KEY_REST_SECONDS] = RestTimerRules.clampSeconds(seconds) }
    }

    override suspend fun setWeightUnit(unit: WeightUnit) {
        dataStore.edit { prefs -> prefs[KEY_WEIGHT_UNIT] = unit.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[KEY_THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_DYNAMIC_COLOR] = enabled }
    }

    override val trueBlack: Flow<Boolean> = preferences
        .map { prefs -> prefs[KEY_TRUE_BLACK] ?: DEFAULT_TRUE_BLACK }
        .distinctUntilChanged()

    override val onboardingDone: Flow<Boolean> = preferences
        .map { prefs -> prefs[KEY_ONBOARDING_DONE] ?: false }
        .distinctUntilChanged()

    override suspend fun setTrueBlack(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_TRUE_BLACK] = enabled }
    }

    override suspend fun setOnboardingDone() {
        dataStore.edit { prefs -> prefs[KEY_ONBOARDING_DONE] = true }
    }

    companion object {
        const val DEFAULT_DYNAMIC_COLOR = false
        const val DEFAULT_TRUE_BLACK = false
        const val DEFAULT_SHOW_WORKOUT_TIME = false
        private val KEY_SHOW_WORKOUT_TIME = booleanPreferencesKey("show_workout_time")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val KEY_TRUE_BLACK = booleanPreferencesKey("true_black")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        private val KEY_REST_ENABLED = booleanPreferencesKey("rest_timer_enabled")
        private val KEY_REST_SECONDS = intPreferencesKey("rest_timer_seconds")
    }
}
