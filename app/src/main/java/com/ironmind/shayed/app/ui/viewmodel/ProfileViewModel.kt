package com.ironmind.shayed.app.ui.viewmodel

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.AppDatabase
import com.ironmind.shayed.app.data.local.dao.UserStatsDao
import com.ironmind.shayed.app.data.local.entity.UserStatsEntity
import com.ironmind.shayed.app.service.reminder.IronReminderManager
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import com.ironmind.shayed.app.service.reminder.ReminderHealthSnapshot
import com.ironmind.shayed.app.service.security.AutoLockTimeout
import com.ironmind.shayed.app.service.security.BiometricAvailability
import com.ironmind.shayed.app.service.security.BiometricPromptHelper
import com.ironmind.shayed.app.service.security.BiometricSecurityManager
import com.ironmind.shayed.app.service.security.SecurityLockState
import com.ironmind.shayed.app.service.security.SensitiveSection
import com.ironmind.shayed.app.util.LevelBadgeRules
import com.ironmind.shayed.app.util.LevelTier
import com.ironmind.shayed.app.util.XpRules
import com.ironmind.shayed.app.util.faith.FaithReminderScheduler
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
    val lockedSections: Set<SensitiveSection> = emptySet(),
    val biometricAvailability: BiometricAvailability = BiometricAvailability.READY,
    val isFlagSecureEnabled: Boolean = false,
    val isMaskNotificationsEnabled: Boolean = true,
    val autoLockTimeout: String = "IMMEDIATE", // IMMEDIATE, 1MIN, 5MIN
    val selectedLanguage: String = "en",
    val fontSize: String = "NORMAL", // NORMAL, LARGE
    val appTheme: String = "DARK", // DARK, LIGHT, SYSTEM
    val isDeleteDataInProgress: Boolean = false,
    val dataWipedSuccessfully: Boolean = false,
    val reminderHealth: ReminderHealthSnapshot? = null,
    val notificationDiagnosticMessageRes: Int? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userStatsDao: UserStatsDao,
    private val appDatabase: AppDatabase,
    private val userPreferencesDataStore: com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore,
    private val languagePreferenceManager: com.ironmind.shayed.app.data.local.datastore.LanguagePreferenceManager,
    private val reminderManager: IronReminderManager,
    private val faithReminderScheduler: FaithReminderScheduler,
    private val biometricSecurityManager: BiometricSecurityManager
) : ViewModel() {

    val securityState: StateFlow<SecurityLockState> = biometricSecurityManager.state

    private val prefs: SharedPreferences =
        context.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadPreferences()
        observeSecurityState()
        refreshBiometricAvailability()
        observeUserStats()
        observeAppTheme()
        observeLanguage()
        refreshReminderHealth()
    }

    private fun observeSecurityState() {
        viewModelScope.launch {
            biometricSecurityManager.state.collect { security ->
                _uiState.update {
                    it.copy(
                        isBiometricLockEnabled = security.isAppLockEnabled,
                        lockedSections = security.lockedSections,
                        autoLockTimeout = security.autoLockTimeout.key
                    )
                }
            }
        }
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
        val lang = languagePreferenceManager.initialLanguageCode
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

    fun refreshBiometricAvailability() {
        val availability = BiometricPromptHelper.checkBiometricAvailability(context)
        _uiState.update { it.copy(biometricAvailability = availability) }
    }

    fun setBiometricPromptActive(active: Boolean) {
        biometricSecurityManager.setBiometricPromptActive(active)
    }

    fun setBiometricLock(enabled: Boolean) {
        biometricSecurityManager.setAppLockEnabled(enabled)
    }

    fun setSectionLocked(section: SensitiveSection, locked: Boolean) {
        biometricSecurityManager.setSectionLocked(section, locked)
    }

    fun unlockSection(section: SensitiveSection) {
        biometricSecurityManager.unlockSection(section)
    }

    fun lockAppNow() {
        biometricSecurityManager.lockAppNow()
    }

    fun onNavigationRouteChanged(route: String?) {
        biometricSecurityManager.onRouteChanged(route)
    }

    fun setFlagSecure(enabled: Boolean) {
        prefs.edit().putBoolean("pref_flag_secure", enabled).apply()
        viewModelScope.launch {
            userPreferencesDataStore.setHideFromRecentApps(enabled)
        }
        _uiState.update { it.copy(isFlagSecureEnabled = enabled) }
    }

    fun setMaskNotifications(enabled: Boolean) {
        prefs.edit().putBoolean("pref_mask_notifications", enabled).apply()
        _uiState.update { it.copy(isMaskNotificationsEnabled = enabled) }
    }

    fun setAutoLockTimeout(timeout: String) {
        biometricSecurityManager.setAutoLockTimeout(AutoLockTimeout.fromKey(timeout))
    }

    fun setLanguage(lang: String) {
        val safeCode = com.ironmind.shayed.app.data.local.datastore.AppLanguage.normalizeCode(lang)
        _uiState.update { it.copy(selectedLanguage = safeCode) }
        viewModelScope.launch {
            languagePreferenceManager.setLanguage(safeCode)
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

    fun refreshReminderHealth(rescheduleIfReady: Boolean = false) {
        viewModelScope.launch {
            NotificationHelper.ensureChannelsCreated(context, _uiState.value.selectedLanguage)
            if (rescheduleIfReady &&
                NotificationHelper.hasNotificationPermission(context) &&
                NotificationHelper.areReminderChannelsEnabled(context)
            ) {
                reminderManager.scheduleAllActiveReminders()
                faithReminderScheduler.rescheduleAllActiveFaithReminders()
            }
            val snapshot = reminderManager.getReminderHealthSnapshot()
            _uiState.update { it.copy(reminderHealth = snapshot) }
        }
    }

    fun sendTestNotificationNow() {
        viewModelScope.launch {
            val lang = _uiState.value.selectedLanguage
            val sent = NotificationHelper.sendImmediateTestNotification(context, lang)
            val snapshot = reminderManager.getReminderHealthSnapshot()
            _uiState.update {
                it.copy(
                    reminderHealth = snapshot,
                    notificationDiagnosticMessageRes = if (sent) {
                        R.string.notification_test_sent
                    } else {
                        R.string.notification_test_blocked
                    }
                )
            }
        }
    }

    fun scheduleOneMinuteTestNotification() {
        viewModelScope.launch {
            NotificationHelper.ensureChannelsCreated(context, _uiState.value.selectedLanguage)
            if (!NotificationHelper.hasNotificationPermission(context) ||
                !NotificationHelper.areReminderChannelsEnabled(context)
            ) {
                _uiState.update {
                    it.copy(
                        reminderHealth = reminderManager.getReminderHealthSnapshot(),
                        notificationDiagnosticMessageRes = R.string.notification_test_blocked
                    )
                }
                return@launch
            }
            val triggerAt = reminderManager.scheduleOneMinuteTestReminder()
            val snapshot = reminderManager.getReminderHealthSnapshot()
            _uiState.update {
                it.copy(
                    reminderHealth = snapshot,
                    notificationDiagnosticMessageRes = if (triggerAt != null) {
                        R.string.notification_test_1min_scheduled
                    } else {
                        R.string.notification_test_blocked
                    }
                )
            }
        }
    }

    fun clearDiagnosticMessage() {
        _uiState.update { it.copy(notificationDiagnosticMessageRes = null) }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleteDataInProgress = true) }
            withContext(Dispatchers.IO) {
                try {
                    reminderManager.cancelAllReminders()
                    faithReminderScheduler.cancelAllFaithReminders()

                    // Purge every local database table
                    appDatabase.clearAllTables()

                    // Reset SharedPreferences, Security Manager, and DataStore
                    prefs.edit().clear().apply()
                    biometricSecurityManager.resetAllSecurityPrefs()
                    userPreferencesDataStore.clearPreferences()

                    // Re-seed clean guest user stats
                    userStatsDao.upsertUserStats(UserStatsEntity(id = "guest_stats", xp = 0, level = 1))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            languagePreferenceManager.setLanguage(com.ironmind.shayed.app.data.local.datastore.AppLanguage.ENGLISH)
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
            refreshReminderHealth()
        }
    }

    fun resetDataWipedFlag() {
        _uiState.update { it.copy(dataWipedSuccessfully = false) }
    }
}
