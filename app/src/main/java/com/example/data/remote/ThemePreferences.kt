package com.example.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.orbitThemeDataStore: DataStore<Preferences> by preferencesDataStore(name = "orbit_theme_prefs")

class ThemePreferences(context: Context) {
    private val appContext = context.applicationContext
    private val themeKey = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = appContext.orbitThemeDataStore.data.map { prefs ->
        ThemeMode.fromWire(prefs[themeKey])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.orbitThemeDataStore.edit { prefs ->
            prefs[themeKey] = mode.wireValue
        }
    }
}
