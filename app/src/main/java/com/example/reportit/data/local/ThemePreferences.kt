package com.example.reportit.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_settings")

/**
 * Persists the user's dark-mode preference using Jetpack DataStore.
 * Call [init] once from Application.onCreate().
 */
object ThemePreferences {

    private val DARK_MODE_KEY = booleanPreferencesKey("is_dark_mode")

    private lateinit var dataStore: DataStore<Preferences>

    fun init(context: Context) {
        dataStore = context.dataStore
    }

    /** Emits `true` when dark mode is enabled, `false` otherwise. */
    val isDarkMode: Flow<Boolean>
        get() = dataStore.data.map { prefs ->
            prefs[DARK_MODE_KEY] ?: false
        }

    /** Toggle or explicitly set the dark mode preference. */
    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[DARK_MODE_KEY] = enabled
        }
    }
}
