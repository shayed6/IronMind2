package com.ironmind.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "iron_mind_prefs")

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val DEFAULT_QUICK_ACTIONS = listOf(
            "habits",
            "focus_timer",
            "nofap_tracker",
            "challenges",
            "routine",
            "goals",
            "journal",
            "learning"
        )
    }

    private object PreferencesKeys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SELECTED_FOCUS_AREAS = stringSetPreferencesKey("selected_focus_areas")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DISCREET_NOTIFICATIONS = booleanPreferencesKey("discreet_notifications")
        val HIDE_FROM_RECENTS = booleanPreferencesKey("hide_from_recents")
        val HOME_QUICK_ACTIONS = stringPreferencesKey("home_quick_actions")
        val APP_THEME = stringPreferencesKey("app_theme") // "DARK", "LIGHT", "SYSTEM"
    }

    val appTheme: Flow<String> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.APP_THEME] ?: "DARK"
        }

    val homeQuickActions: Flow<List<String>> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val raw = preferences[PreferencesKeys.HOME_QUICK_ACTIONS]
            if (raw == null) {
                DEFAULT_QUICK_ACTIONS
            } else if (raw.isEmpty()) {
                emptyList()
            } else {
                raw.split(",").filter { it.isNotBlank() }
            }
        }

    suspend fun saveHomeQuickActions(actions: List<String>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HOME_QUICK_ACTIONS] = actions.joinToString(",")
        }
    }

    val hideFromRecentApps: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.HIDE_FROM_RECENTS] ?: false
        }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.ONBOARDING_COMPLETED] == true
        }

    val selectedFocusAreas: Flow<Set<String>> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.SELECTED_FOCUS_AREAS] ?: emptySet()
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun saveSelectedFocusAreas(focusAreas: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SELECTED_FOCUS_AREAS] = focusAreas
        }
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANGUAGE_CODE] = languageCode
        }
    }

    suspend fun setHideFromRecentApps(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HIDE_FROM_RECENTS] = enabled
        }
    }

    suspend fun setAppTheme(theme: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_THEME] = theme
        }
    }

    suspend fun clearPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
