package com.ironmind.shayed.app.service.security

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.annotation.StringRes
import com.ironmind.shayed.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

enum class AutoLockTimeout(val key: String, val durationMs: Long) {
    IMMEDIATE("IMMEDIATE", 0L),
    ONE_MINUTE("1MIN", 60_000L),
    FIVE_MINUTES("5MIN", 300_000L);

    companion object {
        fun fromKey(key: String?): AutoLockTimeout {
            return entries.find { it.key == key } ?: IMMEDIATE
        }
    }
}

enum class SensitiveSection(
    val key: String,
    val route: String,
    val childRoutes: Set<String> = emptySet(),
    @StringRes val titleRes: Int
) {
    SELF_CONTROL(
        key = "nofap_tracker",
        route = "nofap_tracker",
        childRoutes = setOf("emergency_urge"),
        titleRes = R.string.self_control_tracker_title
    ),
    JOURNAL(
        key = "journal",
        route = "journal",
        titleRes = R.string.action_journal
    ),
    FAITH(
        key = "faith",
        route = "faith",
        titleRes = R.string.faith_feature_title
    ),
    ANALYTICS(
        key = "analytics",
        route = "analytics",
        titleRes = R.string.nav_analytics
    ),
    GOALS(
        key = "goals",
        route = "goals",
        titleRes = R.string.action_goals
    );

    fun matchesRoute(currentRoute: String?): Boolean {
        if (currentRoute == null) return false
        return currentRoute == route || currentRoute in childRoutes
    }

    companion object {
        fun fromKey(key: String): SensitiveSection? {
            return entries.find { it.key == key }
        }

        fun fromRoute(route: String?): SensitiveSection? {
            if (route == null) return null
            return entries.find { it.matchesRoute(route) }
        }
    }
}

enum class BiometricAvailability {
    READY,
    NONE_ENROLLED,
    UNAVAILABLE
}

data class SecurityLockState(
    val isAppLockEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val lockedSections: Set<SensitiveSection> = emptySet(),
    val isAppUnlocked: Boolean = true,
    val unlockedSections: Set<SensitiveSection> = emptySet()
) {
    fun lockedSectionForRoute(route: String?): SensitiveSection? {
        val section = SensitiveSection.fromRoute(route) ?: return null
        return if (section in lockedSections && section !in unlockedSections) section else null
    }
}

@Singleton
class BiometricSecurityManager internal constructor(
    context: Context,
    private val clockMs: () -> Long
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        context = context,
        clockMs = { SystemClock.elapsedRealtime() }
    )

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private var lastBackgroundTimestampMs: Long? = null
    private var isAuthPromptActive: Boolean = false

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<SecurityLockState> = _state.asStateFlow()

    private fun loadInitialState(): SecurityLockState {
        val appLockEnabled = prefs.getBoolean(KEY_APP_LOCK, false)
        val timeout = AutoLockTimeout.fromKey(prefs.getString(KEY_AUTO_LOCK_TIMEOUT, AutoLockTimeout.IMMEDIATE.key))
        val lockedSectionKeys = prefs.getStringSet(KEY_LOCKED_SECTIONS, emptySet()).orEmpty()
        val lockedSections = lockedSectionKeys.mapNotNull { SensitiveSection.fromKey(it) }.toSet()

        return SecurityLockState(
            isAppLockEnabled = appLockEnabled,
            autoLockTimeout = timeout,
            lockedSections = lockedSections,
            isAppUnlocked = !appLockEnabled,
            unlockedSections = emptySet()
        )
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _state.update { current ->
            current.copy(
                isAppLockEnabled = enabled,
                // Keep active session unlocked right after owner toggles setting via BiometricPrompt
                isAppUnlocked = true
            )
        }
    }

    fun setSectionLocked(section: SensitiveSection, locked: Boolean) {
        val updatedSections = _state.value.lockedSections.toMutableSet().apply {
            if (locked) add(section) else remove(section)
        }.toSet()
        prefs.edit().putStringSet(KEY_LOCKED_SECTIONS, updatedSections.map { it.key }.toSet()).apply()

        _state.update { current ->
            val updatedUnlocked = current.unlockedSections.toMutableSet().apply {
                if (locked) remove(section)
            }.toSet()
            current.copy(
                lockedSections = updatedSections,
                unlockedSections = updatedUnlocked
            )
        }
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        prefs.edit().putString(KEY_AUTO_LOCK_TIMEOUT, timeout.key).apply()
        _state.update { it.copy(autoLockTimeout = timeout) }
    }

    fun unlockApp() {
        lastBackgroundTimestampMs = null
        _state.update { it.copy(isAppUnlocked = true) }
    }

    fun lockAppNow() {
        lastBackgroundTimestampMs = null
        _state.update { current ->
            current.copy(
                isAppUnlocked = !current.isAppLockEnabled,
                unlockedSections = emptySet()
            )
        }
    }

    fun unlockSection(section: SensitiveSection) {
        _state.update { current ->
            current.copy(unlockedSections = current.unlockedSections + section)
        }
    }

    /**
     * Automatically re-locks any sensitive section once the user leaves its route and child routes.
     */
    fun onRouteChanged(currentRoute: String?) {
        val current = _state.value
        if (current.unlockedSections.isEmpty()) return

        val stillActiveUnlocked = current.unlockedSections.filter { section ->
            section.matchesRoute(currentRoute)
        }.toSet()

        if (stillActiveUnlocked.size != current.unlockedSections.size) {
            _state.update { it.copy(unlockedSections = stillActiveUnlocked) }
        }
    }

    fun setBiometricPromptActive(active: Boolean) {
        isAuthPromptActive = active
    }

    fun onAppMovedToBackground() {
        if (isAuthPromptActive) return
        val current = _state.value
        if (current.isAppLockEnabled || current.unlockedSections.isNotEmpty()) {
            lastBackgroundTimestampMs = clockMs()
        }
    }

    fun onAppReturnedToForeground() {
        val backgroundAt = lastBackgroundTimestampMs ?: return
        lastBackgroundTimestampMs = null
        if (isAuthPromptActive) return

        val current = _state.value
        val elapsedMs = (clockMs() - backgroundAt).coerceAtLeast(0L)
        if (elapsedMs >= current.autoLockTimeout.durationMs) {
            _state.update {
                it.copy(
                    isAppUnlocked = !it.isAppLockEnabled,
                    unlockedSections = emptySet()
                )
            }
        }
    }

    fun resetAllSecurityPrefs() {
        lastBackgroundTimestampMs = null
        isAuthPromptActive = false
        prefs.edit()
            .remove(KEY_APP_LOCK)
            .remove(KEY_AUTO_LOCK_TIMEOUT)
            .remove(KEY_LOCKED_SECTIONS)
            .apply()
        _state.value = SecurityLockState()
    }

    companion object {
        const val PREFS_NAME = "iron_mind_profile_prefs"
        const val KEY_APP_LOCK = "pref_biometric_lock"
        const val KEY_AUTO_LOCK_TIMEOUT = "pref_auto_lock_timeout"
        const val KEY_LOCKED_SECTIONS = "pref_locked_sections"
    }
}
