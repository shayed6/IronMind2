package com.ironmind.app.ui.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.app.data.local.AppDatabase
import com.ironmind.app.data.local.dao.UserStatsDao
import com.ironmind.app.data.local.entity.UserStatsEntity
import com.ironmind.app.util.LevelBadgeRules
import com.ironmind.app.util.LevelTier
import com.ironmind.app.util.XpRules
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ProfileUiState(
    val xp: Int = 0,
    val level: Int = 1,
    val xpInLevel: Int = 0,
    val xpThreshold: Int = 100,
    val progressRatio: Float = 0f,
    val currentTier: LevelTier = LevelBadgeRules.getTierForLevel(1),
    val celebrationTier: LevelTier? = null,
    val avatarUri: String? = null,
    val isBiometricLockEnabled: Boolean = false,
    val isFlagSecureEnabled: Boolean = false,
    val isMaskNotificationsEnabled: Boolean = true,
    val autoLockTimeout: String = "IMMEDIATE", // IMMEDIATE, 1MIN, 5MIN
    val selectedLanguage: String = "en",
    val fontSize: String = "NORMAL", // NORMAL, LARGE
    val appTheme: String = "DARK", // DARK, LIGHT, SYSTEM
    val isDeleteDataInProgress: Boolean = false,
    val dataWipedSuccessfully: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userStatsDao: UserStatsDao,
    private val appDatabase: AppDatabase,
    private val userPreferencesDataStore: com.ironmind.app.data.local.datastore.UserPreferencesDataStore,
    private val languagePreferenceManager: com.ironmind.app.data.local.datastore.LanguagePreferenceManager
) : ViewModel() {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadPreferences()
        observeUserStats()
        observeAppTheme()
        observeLanguage()
    }

    private fun observeLanguage() {
        viewModelScope.launch {
            languagePreferenceManager.currentLanguageCode.collect { lang ->
                _uiState.update { it.copy(selectedLanguage = lang) }
            }
        }
    }

    private fun observeAppTheme() {
        viewModelScope.launch {
            userPreferencesDataStore.appTheme.collect { theme ->
                _uiState.update { it.copy(appTheme = theme) }
            }
        }
    }

    private fun loadPreferences() {
        val avatar = prefs.getString("user_avatar_uri", null)
        val biometric = prefs.getBoolean("pref_biometric_lock", false)
        val flagSecure = prefs.getBoolean("pref_flag_secure", false)
        val maskNotifs = prefs.getBoolean("pref_mask_notifications", true)
        val autoLock = prefs.getString("pref_auto_lock_timeout", "IMMEDIATE") ?: "IMMEDIATE"
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        val lang = if (!currentLocales.isEmpty) {
            currentLocales[0]?.language ?: "en"
        } else {
            prefs.getString("pref_app_language", "en") ?: "en"
        }
        val font = prefs.getString("pref_font_size", "NORMAL") ?: "NORMAL"

        _uiState.update {
            it.copy(
                avatarUri = avatar,
                isBiometricLockEnabled = biometric,
                isFlagSecureEnabled = flagSecure,
                isMaskNotificationsEnabled = maskNotifs,
                autoLockTimeout = autoLock,
                selectedLanguage = lang,
                fontSize = font
            )
        }
    }

    private fun observeUserStats() {
        viewModelScope.launch {
            userStatsDao.getUserStats().collect { stats ->
                val xp = stats?.xp ?: 0
                val level = stats?.level ?: XpRules.calculateLevel(xp)
                val (currentXpInLevel, maxLevelXp) = XpRules.getLevelProgress(xp)
                val ratio = XpRules.getProgressRatio(xp)
                val tier = LevelBadgeRules.getTierForLevel(level)

                // Check for milestone level tier upgrade celebration
                val lastCelebratedTier = prefs.getString("last_celebrated_tier", null)
                val newCelebration = if (lastCelebratedTier != null && lastCelebratedTier != tier.type.name) {
                    tier
                } else null

                _uiState.update { current ->
                    current.copy(
                        xp = xp,
                        level = level,
                        xpInLevel = currentXpInLevel,
                        xpThreshold = maxLevelXp,
                        progressRatio = ratio,
                        currentTier = tier,
                        celebrationTier = newCelebration ?: current.celebrationTier
                    )
                }

                // If first time setting up, record current tier
                if (lastCelebratedTier == null) {
                    prefs.edit().putString("last_celebrated_tier", tier.type.name).apply()
                }
            }
        }
    }

    fun dismissCelebration() {
        val currentTier = _uiState.value.currentTier
        prefs.edit().putString("last_celebrated_tier", currentTier.type.name).apply()
        _uiState.update { it.copy(celebrationTier = null) }
    }

    fun setAvatarUri(uriString: String?) {
        prefs.edit().putString("user_avatar_uri", uriString).apply()
        _uiState.update { it.copy(avatarUri = uriString) }
    }

    fun setBiometricLock(enabled: Boolean) {
        prefs.edit().putBoolean("pref_biometric_lock", enabled).apply()
        _uiState.update { it.copy(isBiometricLockEnabled = enabled) }
    }

    fun setFlagSecure(enabled: Boolean) {
        prefs.edit().putBoolean("pref_flag_secure", enabled).apply()
        _uiState.update { it.copy(isFlagSecureEnabled = enabled) }
    }

    fun setMaskNotifications(enabled: Boolean) {
        prefs.edit().putBoolean("pref_mask_notifications", enabled).apply()
        _uiState.update { it.copy(isMaskNotificationsEnabled = enabled) }
    }

    fun setAutoLockTimeout(timeout: String) {
        prefs.edit().putString("pref_auto_lock_timeout", timeout).apply()
        _uiState.update { it.copy(autoLockTimeout = timeout) }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            languagePreferenceManager.setLanguage(lang)
            _uiState.update { it.copy(selectedLanguage = lang) }
        }
    }

    fun setFontSize(size: String) {
        prefs.edit().putString("pref_font_size", size).apply()
        _uiState.update { it.copy(fontSize = size) }
    }

    fun setAppTheme(theme: String) {
        viewModelScope.launch {
            userPreferencesDataStore.setAppTheme(theme)
            _uiState.update { it.copy(appTheme = theme) }
        }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleteDataInProgress = true) }
            withContext(Dispatchers.IO) {
                try {
                    // Purge every local database table
                    appDatabase.clearAllTables()

                    // Reset SharedPreferences and DataStore
                    prefs.edit().clear().apply()
                    userPreferencesDataStore.clearPreferences()

                    // Re-seed clean guest user stats
                    userStatsDao.upsertUserStats(UserStatsEntity(id = "guest_stats", xp = 0, level = 1))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            _uiState.update {
                it.copy(
                    isDeleteDataInProgress = false,
                    dataWipedSuccessfully = true,
                    xp = 0,
                    level = 1,
                    xpInLevel = 0,
                    xpThreshold = 100,
                    progressRatio = 0f,
                    currentTier = LevelBadgeRules.getTierForLevel(1),
                    avatarUri = null
                )
            }
        }
    }

    fun resetDataWipedFlag() {
        _uiState.update { it.copy(dataWipedSuccessfully = false) }
    }
}
