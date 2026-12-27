package com.liftlog.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

private const val SETTINGS_STORE_NAME = "settings"

/** Single DataStore instance for user preferences. Provided to Hilt in [com.liftlog.app.di.DataModule]. */
internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_STORE_NAME,
)
