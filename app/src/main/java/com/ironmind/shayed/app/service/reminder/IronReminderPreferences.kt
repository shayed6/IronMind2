package com.ironmind.shayed.app.service.reminder

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IronReminderPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("ironmind_reminder_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_NOTIFICATIONS_ENABLED = "key_notifications_enabled"
        private const val KEY_QUIET_HOURS_ENABLED = "key_quiet_hours_enabled"
        private const val KEY_QUIET_HOURS_START_HOUR = "key_quiet_hours_start_hour"
        private const val KEY_QUIET_HOURS_START_MIN = "key_quiet_hours_start_min"
        private const val KEY_QUIET_HOURS_END_HOUR = "key_quiet_hours_end_hour"
        private const val KEY_QUIET_HOURS_END_MIN = "key_quiet_hours_end_min"

        private const val KEY_HABITS_REMINDER = "key_habits_reminder"
        private const val KEY_ROUTINE_REMINDER = "key_routine_reminder"
        private const val KEY_FOCUS_REMINDER = "key_focus_reminder"
        private const val KEY_GOALS_REMINDER = "key_goals_reminder"
        private const val KEY_REFLECTION_REMINDER = "key_reflection_reminder"
    }

    var isNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    var isQuietHoursEnabled: Boolean
        get() = prefs.getBoolean(KEY_QUIET_HOURS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_QUIET_HOURS_ENABLED, value).apply()

    // Default quiet hours: 22:00 (10 PM) to 07:00 (7 AM)
    var quietHoursStartHour: Int
        get() = prefs.getInt(KEY_QUIET_HOURS_START_HOUR, 22)
        set(value) = prefs.edit().putInt(KEY_QUIET_HOURS_START_HOUR, value).apply()

    var quietHoursStartMin: Int
        get() = prefs.getInt(KEY_QUIET_HOURS_START_MIN, 0)
        set(value) = prefs.edit().putInt(KEY_QUIET_HOURS_START_MIN, value).apply()

    var quietHoursEndHour: Int
        get() = prefs.getInt(KEY_QUIET_HOURS_END_HOUR, 7)
        set(value) = prefs.edit().putInt(KEY_QUIET_HOURS_END_HOUR, value).apply()

    var quietHoursEndMin: Int
        get() = prefs.getInt(KEY_QUIET_HOURS_END_MIN, 0)
        set(value) = prefs.edit().putInt(KEY_QUIET_HOURS_END_MIN, value).apply()

    // Per-module switches
    var isHabitsReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_HABITS_REMINDER, true)
        set(value) = prefs.edit().putBoolean(KEY_HABITS_REMINDER, value).apply()

    var isRoutineReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_ROUTINE_REMINDER, true)
        set(value) = prefs.edit().putBoolean(KEY_ROUTINE_REMINDER, value).apply()

    var isFocusReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_FOCUS_REMINDER, true)
        set(value) = prefs.edit().putBoolean(KEY_FOCUS_REMINDER, value).apply()

    var isGoalsReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_GOALS_REMINDER, true)
        set(value) = prefs.edit().putBoolean(KEY_GOALS_REMINDER, value).apply()

    var isReflectionReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_REFLECTION_REMINDER, true)
        set(value) = prefs.edit().putBoolean(KEY_REFLECTION_REMINDER, value).apply()

    /**
     * Checks if current hour and minute fall inside quiet hours window.
     */
    fun isCurrentlyInQuietHours(hour: Int, minute: Int): Boolean {
        if (!isQuietHoursEnabled) return false

        val currentMinutes = hour * 60 + minute
        val startMinutes = quietHoursStartHour * 60 + quietHoursStartMin
        val endMinutes = quietHoursEndHour * 60 + quietHoursEndMin

        return if (startMinutes < endMinutes) {
            // e.g. 01:00 to 06:00
            currentMinutes in startMinutes..endMinutes
        } else {
            // e.g. 22:00 to 07:00 (spans midnight)
            currentMinutes >= startMinutes || currentMinutes <= endMinutes
        }
    }

    fun setScheduledFireTime(key: String, triggerAtMillis: Long) {
        prefs.edit().putLong("fire_time_$key", triggerAtMillis).apply()
    }

    fun clearScheduledFireTime(key: String) {
        prefs.edit().remove("fire_time_$key").apply()
    }

    fun clearDailyScheduledFireTimes() {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("fire_time_daily_") }.forEach { editor.remove(it) }
        editor.apply()
    }

    fun clearFaithScheduledFireTimes() {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("fire_time_faith_") }.forEach { editor.remove(it) }
        editor.apply()
    }

    fun getUpcomingScheduledFireTimes(nowMillis: Long = System.currentTimeMillis()): List<Long> {
        return prefs.all.entries
            .filter { it.key.startsWith("fire_time_") }
            .mapNotNull { it.value as? Long }
            .filter { it > nowMillis }
            .sorted()
    }
}
