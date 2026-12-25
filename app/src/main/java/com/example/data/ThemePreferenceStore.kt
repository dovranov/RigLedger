package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

private val Context.themePreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rigledger_theme_prefs",
)

class ThemePreferenceStore(context: Context) {
    private val appContext = context.applicationContext

    val themeModeFlow: Flow<ThemeMode> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            when (prefs[KEY_THEME_MODE]) {
                ThemeMode.LIGHT.name -> ThemeMode.LIGHT
                ThemeMode.DARK.name -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
        }

    val overviewRoadViewFlow: Flow<Boolean> = appContext.themePreferencesDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            prefs[KEY_OVERVIEW_ROAD_VIEW] ?: false
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        val targetMode = if (enabled) ThemeMode.DARK else ThemeMode.LIGHT
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = targetMode.name
        }
    }

    suspend fun setOverviewRoadView(enabled: Boolean) {
        appContext.themePreferencesDataStore.edit { prefs ->
            prefs[KEY_OVERVIEW_ROAD_VIEW] = enabled
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_OVERVIEW_ROAD_VIEW = androidx.datastore.preferences.core.booleanPreferencesKey("overview_road_view")
    }
}
