package com.ironmind.shayed.app.data.local.datastore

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
            "learning",
            "faith"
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
        
        // Faith / Religion preferences
        val FAITH_RELIGION = stringPreferencesKey("faith_religion") // "NONE", "MUSLIM", "HINDU", "CHRISTIAN", "BUDDHIST", "OTHER"
        val FAITH_PLACE_NAME = stringPreferencesKey("faith_place_name")
        val FAITH_PLACE_LAT = doublePreferencesKey("faith_place_lat")
        val FAITH_PLACE_LNG = doublePreferencesKey("faith_place_lng")
        val FAITH_PLACE_ZONE = stringPreferencesKey("faith_place_zone")
        val FAITH_CALC_METHOD = stringPreferencesKey("faith_calc_method") // "KARACHI", "MWL", "MAKKAH", "EGYPT", "ISNA"
        val FAITH_ASR_SCHOOL = stringPreferencesKey("faith_asr_school") // "HANAFI", "SHAFI"
        val FAITH_ADJUSTMENTS = stringPreferencesKey("faith_adjustments") // JSON/key-value adjustments e.g. "fajr:0,dhuhr:0..."
        val FAITH_SHOW_NAMES_ON_LOCK = booleanPreferencesKey("faith_show_names_on_lock") // default false
        val FAITH_REMINDERS = stringPreferencesKey("faith_reminders") // comma-separated enabled itemIds e.g. "fajr,dhuhr"
        val FAITH_SUNDAY_SERVICE_TIME = stringPreferencesKey("faith_sunday_service_time") // default "10:00"
        val FAITH_NEVER_USE_GPS = booleanPreferencesKey("faith_never_use_gps") // default false
        val FAITH_IS_GPS_DETECTED = booleanPreferencesKey("faith_is_gps_detected") // default false
    }

    val faithNeverUseGps: Flow<Boolean> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_NEVER_USE_GPS] ?: false }

    val faithIsGpsDetected: Flow<Boolean> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_IS_GPS_DETECTED] ?: false }

    val faithReligion: Flow<String?> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_RELIGION] }

    val faithPlaceName: Flow<String> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_PLACE_NAME] ?: "Dhaka, Bangladesh" }

    val faithPlaceLat: Flow<Double> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_PLACE_LAT] ?: 23.8103 }

    val faithPlaceLng: Flow<Double> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_PLACE_LNG] ?: 90.4125 }

    val faithPlaceZone: Flow<String> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_PLACE_ZONE] ?: "Asia/Dhaka" }

    val faithCalcMethod: Flow<String> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_CALC_METHOD] ?: "KARACHI" }

    val faithAsrSchool: Flow<String> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_ASR_SCHOOL] ?: "HANAFI" }

    val faithShowNamesOnLock: Flow<Boolean> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_SHOW_NAMES_ON_LOCK] ?: false }

    val faithReminders: Flow<Set<String>> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences ->
            preferences[PreferencesKeys.FAITH_REMINDERS]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        }

    val faithSundayServiceTime: Flow<String> = context.dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> preferences[PreferencesKeys.FAITH_SUNDAY_SERVICE_TIME] ?: "10:00" }

    suspend fun setFaithReligion(religion: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_RELIGION] = religion
        }
    }

    suspend fun setFaithPlace(name: String, lat: Double, lng: Double, zoneId: String, isGpsDetected: Boolean = false) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_PLACE_NAME] = name
            preferences[PreferencesKeys.FAITH_PLACE_LAT] = lat
            preferences[PreferencesKeys.FAITH_PLACE_LNG] = lng
            preferences[PreferencesKeys.FAITH_PLACE_ZONE] = zoneId
            preferences[PreferencesKeys.FAITH_IS_GPS_DETECTED] = isGpsDetected
        }
    }

    suspend fun setFaithNeverUseGps(neverUse: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_NEVER_USE_GPS] = neverUse
            if (neverUse) {
                // If current place was GPS detected, revert to default place
                if (preferences[PreferencesKeys.FAITH_IS_GPS_DETECTED] == true) {
                    preferences[PreferencesKeys.FAITH_PLACE_NAME] = "Dhaka, Bangladesh"
                    preferences[PreferencesKeys.FAITH_PLACE_LAT] = 23.8103
                    preferences[PreferencesKeys.FAITH_PLACE_LNG] = 90.4125
                    preferences[PreferencesKeys.FAITH_PLACE_ZONE] = "Asia/Dhaka"
                    preferences[PreferencesKeys.FAITH_IS_GPS_DETECTED] = false
                }
            }
        }
    }

    suspend fun setFaithCalcMethod(method: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_CALC_METHOD] = method
        }
    }

    suspend fun setFaithAsrSchool(school: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_ASR_SCHOOL] = school
        }
    }

    suspend fun setFaithShowNamesOnLock(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_SHOW_NAMES_ON_LOCK] = show
        }
    }

    suspend fun toggleFaithReminder(itemId: String, enable: Boolean) {
        context.dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.FAITH_REMINDERS]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            if (enable) current.add(itemId) else current.remove(itemId)
            preferences[PreferencesKeys.FAITH_REMINDERS] = current.joinToString(",")
        }
    }

    suspend fun setFaithSundayServiceTime(time: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FAITH_SUNDAY_SERVICE_TIME] = time
        }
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

    val storedLanguageCode: Flow<String?> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[PreferencesKeys.LANGUAGE_CODE]
        }

    val languageCode: Flow<String> = storedLanguageCode
        .map { it ?: "en" }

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
