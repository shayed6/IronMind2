package com.ironmind.app.data.local.datastore

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class AppLanguage(val code: String, val displayNameEn: String, val displayNameBn: String) {
    ENGLISH("en", "English", "ইংরেজি"),
    BANGLA("bn", "Bangla", "বাংলা");

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.lowercase()) {
                "bn", "bangla" -> BANGLA
                else -> ENGLISH
            }
        }
    }
}

/**
 * DataStore-based preference manager for toggling UI languages (English and Bangla)
 * across the entire application.
 *
 * Guarantees:
 * - Persistent DataStore storage under PreferencesKeys.LANGUAGE_CODE.
 * - Reactive Flow emission so UI recomposes dynamically.
 * - Android AppCompatDelegate per-app locale synchronization.
 * - Seamless fallback and legacy SharedPreferences synchronization.
 */
@Singleton
class LanguagePreferenceManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {
    private val scope = CoroutineScope(Dispatchers.Main)

    val currentLanguageCode: Flow<String> = userPreferencesDataStore.languageCode

    val currentLanguage: Flow<AppLanguage> = userPreferencesDataStore.languageCode.map { code ->
        AppLanguage.fromCode(code)
    }

    /**
     * Toggles or sets the application UI language to English or Bangla.
     * Persists in DataStore, updates AppCompatDelegate application locales, and updates default JVM Locale.
     */
    suspend fun setLanguage(language: AppLanguage) {
        setLanguage(language.code)
    }

    suspend fun setLanguage(languageCode: String) {
        val safeCode = if (languageCode == "bn") "bn" else "en"
        
        // 1. Persist to DataStore
        userPreferencesDataStore.setLanguage(safeCode)

        // 2. Sync to legacy SharedPreferences for backward compatibility
        context.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("pref_app_language", safeCode)
            .apply()

        // 3. Update Android system per-app locales via AppCompatDelegate
        val appLocale = LocaleListCompat.forLanguageTags(safeCode)
        AppCompatDelegate.setApplicationLocales(appLocale)

        // 4. Update JVM default locale
        Locale.setDefault(Locale(safeCode))
    }

    /**
     * Toggles between English and Bangla.
     */
    suspend fun toggleLanguage(currentCode: String) {
        val nextCode = if (currentCode == "bn") "en" else "bn"
        setLanguage(nextCode)
    }
}
