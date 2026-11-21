package com.ironmind.shayed.app.data.local.datastore

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class AppLanguage(
    val code: String,
    val displayNameEn: String,
    val displayNameBn: String
) {
    ENGLISH("en", "English", "ইংরেজি"),
    BANGLA("bn", "Bangla", "বাংলা");

    fun toLocale(): Locale = Locale.forLanguageTag(code)

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return when (code?.trim()?.lowercase(Locale.ROOT)) {
                "bn", "bn-bd", "bn-in", "bangla", "bengali" -> BANGLA
                else -> ENGLISH
            }
        }

        fun normalizeCode(code: String?): String = fromCode(code).code

        fun isSupportedCode(code: String?): Boolean {
            return when (code?.trim()?.lowercase(Locale.ROOT)) {
                "en", "bn" -> true
                else -> false
            }
        }
    }
}

/**
 * Global locale preference manager for switching UI languages (English and Bangla)
 * across the entire application.
 *
 * Responsibilities:
 * - Synchronous initial language resolution (prevents Frame-1 English flash on cold start).
 * - Persistent DataStore storage synchronized with legacy SharedPreferences.
 * - Android 13+ per-app locale synchronization via [AppCompatDelegate].
 * - Bidirectional sync if the user changes per-app language from Android System Settings.
 * - Localized notification channel updates on language switch.
 */
@Singleton
class LanguagePreferenceManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesDataStore: UserPreferencesDataStore
) {
    private val legacyPrefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _activeLanguage = MutableStateFlow(resolveInitialLanguage())
    val activeLanguage: StateFlow<AppLanguage> = _activeLanguage.asStateFlow()

    val initialLanguageCode: String
        get() = _activeLanguage.value.code

    val currentLanguageCode: Flow<String> = userPreferencesDataStore.storedLanguageCode.map { stored ->
        val resolved = stored?.let { AppLanguage.normalizeCode(it) }
            ?: resolveSystemSupportedLanguageCode()
            ?: AppLanguage.ENGLISH.code
        _activeLanguage.value = AppLanguage.fromCode(resolved)
        resolved
    }

    val currentLanguage: Flow<AppLanguage> = currentLanguageCode.map { code ->
        AppLanguage.fromCode(code)
    }

    /**
     * Resolves the active language synchronously before the first Compose frame renders.
     */
    fun resolveInitialLanguage(): AppLanguage {
        val legacyCode = legacyPrefs.getString(KEY_PREF_LANGUAGE, null)
        val systemCode = resolveSystemSupportedLanguageCode()
        val chosen = when {
            systemCode != null -> systemCode
            !legacyCode.isNullOrBlank() -> AppLanguage.normalizeCode(legacyCode)
            else -> AppLanguage.ENGLISH.code
        }
        return AppLanguage.fromCode(chosen)
    }

    /**
     * Switches the app UI language to [language], persists it, updates JVM [Locale],
     * updates notification channel localization, and syncs Android's per-app locale.
     */
    suspend fun setLanguage(language: AppLanguage) {
        setLanguage(language.code)
    }

    suspend fun setLanguage(languageCode: String) {
        val safeLanguage = AppLanguage.fromCode(languageCode)
        val safeCode = safeLanguage.code
        val locale = safeLanguage.toLocale()

        _activeLanguage.value = safeLanguage
        Locale.setDefault(locale)

        // 1. Persist to DataStore
        userPreferencesDataStore.setLanguage(safeCode)

        // 2. Sync to SharedPreferences for synchronous cold-start reads
        legacyPrefs.edit()
            .putString(KEY_PREF_LANGUAGE, safeCode)
            .apply()

        // 3. Re-localize Android Notification Channels
        NotificationHelper.ensureChannelsCreated(context, safeCode)

        // 4. Sync Android per-app locale on Main thread (only when changed to avoid redundant recreation)
        withContext(Dispatchers.Main.immediate) {
            writeSystemAppLocales(safeCode)
        }
    }

    /**
     * Toggles between English and Bangla.
     */
    suspend fun toggleLanguage(currentCode: String) {
        val next = if (AppLanguage.fromCode(currentCode) == AppLanguage.BANGLA) {
            AppLanguage.ENGLISH
        } else {
            AppLanguage.BANGLA
        }
        setLanguage(next)
    }

    /**
     * Reconciles Android System per-app language settings with DataStore:
     * - If the user picked a language in Android System Settings before DataStore had a value,
     *   or updated it while the app was backgrounded, persist that system choice.
     * - If DataStore already holds an explicit choice and Android per-app locales are empty,
     *   propagate the DataStore choice to AppCompatDelegate.
     */
    suspend fun syncWithSystemLocale(fromResume: Boolean = false) {
        val systemCode = resolveSystemSupportedLanguageCode()
        val storedCode = userPreferencesDataStore.storedLanguageCode.first()

        if (systemCode != null && (storedCode == null || (fromResume && systemCode != AppLanguage.normalizeCode(storedCode)))) {
            val lang = AppLanguage.fromCode(systemCode)
            _activeLanguage.value = lang
            Locale.setDefault(lang.toLocale())
            userPreferencesDataStore.setLanguage(lang.code)
            legacyPrefs.edit().putString(KEY_PREF_LANGUAGE, lang.code).apply()
            NotificationHelper.ensureChannelsCreated(context, lang.code)
        } else {
            val targetCode = storedCode?.let { AppLanguage.normalizeCode(it) } ?: AppLanguage.ENGLISH.code
            val lang = AppLanguage.fromCode(targetCode)
            _activeLanguage.value = lang
            Locale.setDefault(lang.toLocale())
            withContext(Dispatchers.Main.immediate) {
                writeSystemAppLocales(lang.code)
            }
        }
    }

    private fun readSystemAppLocales(): LocaleListCompat {
        val compatLocales = AppCompatDelegate.getApplicationLocales()
        if (!compatLocales.isEmpty) return compatLocales
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val fwLocales = localeManager?.applicationLocales
            if (fwLocales != null && !fwLocales.isEmpty) {
                return LocaleListCompat.wrap(fwLocales)
            }
        }
        return LocaleListCompat.getEmptyLocaleList()
    }

    private fun writeSystemAppLocales(languageTag: String) {
        val currentLocales = readSystemAppLocales()
        if (currentLocales.isEmpty || currentLocales[0]?.language != languageTag) {
            val targetCompat = LocaleListCompat.forLanguageTags(languageTag)
            AppCompatDelegate.setApplicationLocales(targetCompat)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val afterCompat = AppCompatDelegate.getApplicationLocales()
                if (afterCompat.isEmpty || afterCompat[0]?.language != languageTag) {
                    context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                        LocaleList.forLanguageTags(languageTag)
                }
            }
        }
    }

    private fun resolveSystemSupportedLanguageCode(): String? {
        val appLocales = readSystemAppLocales()
        if (appLocales.isEmpty) return null
        val sysLang = appLocales[0]?.language
        return if (AppLanguage.isSupportedCode(sysLang)) sysLang?.lowercase(Locale.ROOT) else null
    }

    companion object {
        private const val PREFS_NAME = "iron_mind_profile_prefs"
        private const val KEY_PREF_LANGUAGE = "pref_app_language"
    }
}
