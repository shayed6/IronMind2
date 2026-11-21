package com.ironmind.shayed.app.service.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class ReminderHealthSnapshot(
    val hasPermission: Boolean,
    val channelsEnabled: Boolean,
    val scheduledCount: Int,
    val nextFireTimeMillis: Long?,
    val isBatteryUnrestricted: Boolean
)

@Singleton
class IronReminderManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: IronReminderPreferences
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    companion object {
        const val RC_HABITS = 101
        const val RC_ROUTINE = 102
        const val RC_FOCUS = 103
        const val RC_GOALS = 104
        const val RC_REFLECTION = 105
        const val RC_DIAGNOSTIC_TEST = 199

        const val ACTION_DISCREET_REMINDER = "com.ironmind.shayed.app.ACTION_DISCREET_REMINDER"
        const val ACTION_DIAGNOSTIC_TEST_REMINDER = "com.ironmind.shayed.app.ACTION_DIAGNOSTIC_TEST_REMINDER"
    }

    /**
     * Schedules standard daily alignment reminders for active modules.
     */
    fun scheduleAllActiveReminders() {
        NotificationHelper.ensureChannelsCreated(context)

        if (!preferences.isNotificationsEnabled) {
            cancelAllReminders()
            return
        }

        // Habit Morning Alignment (08:00 AM)
        if (preferences.isHabitsReminderEnabled) {
            scheduleDailyAlarm(8, 0, IronAlarmReceiver.MODULE_HABITS, RC_HABITS)
        } else {
            cancelAlarm(RC_HABITS, "daily_${IronAlarmReceiver.MODULE_HABITS}")
        }

        // Routine Kickoff (09:00 AM)
        if (preferences.isRoutineReminderEnabled) {
            scheduleDailyAlarm(9, 0, IronAlarmReceiver.MODULE_ROUTINE, RC_ROUTINE)
        } else {
            cancelAlarm(RC_ROUTINE, "daily_${IronAlarmReceiver.MODULE_ROUTINE}")
        }

        // Focus Window Invitation (02:00 PM)
        if (preferences.isFocusReminderEnabled) {
            scheduleDailyAlarm(14, 0, IronAlarmReceiver.MODULE_FOCUS, RC_FOCUS)
        } else {
            cancelAlarm(RC_FOCUS, "daily_${IronAlarmReceiver.MODULE_FOCUS}")
        }

        // Goal Midday Review (05:00 PM)
        if (preferences.isGoalsReminderEnabled) {
            scheduleDailyAlarm(17, 0, IronAlarmReceiver.MODULE_GOALS, RC_GOALS)
        } else {
            cancelAlarm(RC_GOALS, "daily_${IronAlarmReceiver.MODULE_GOALS}")
        }

        // Evening Reflection (09:00 PM)
        if (preferences.isReflectionReminderEnabled) {
            scheduleDailyAlarm(21, 0, IronAlarmReceiver.MODULE_REFLECTION, RC_REFLECTION)
        } else {
            cancelAlarm(RC_REFLECTION, "daily_${IronAlarmReceiver.MODULE_REFLECTION}")
        }
    }

    /**
     * Schedules tomorrow's occurrence when a daily alarm fires.
     */
    fun scheduleNextOccurrenceForModule(moduleType: String) {
        if (!preferences.isNotificationsEnabled) return
        when (moduleType) {
            IronAlarmReceiver.MODULE_HABITS -> if (preferences.isHabitsReminderEnabled) {
                scheduleDailyAlarm(8, 0, moduleType, RC_HABITS, forceTomorrow = true)
            }
            IronAlarmReceiver.MODULE_ROUTINE -> if (preferences.isRoutineReminderEnabled) {
                scheduleDailyAlarm(9, 0, moduleType, RC_ROUTINE, forceTomorrow = true)
            }
            IronAlarmReceiver.MODULE_FOCUS -> if (preferences.isFocusReminderEnabled) {
                scheduleDailyAlarm(14, 0, moduleType, RC_FOCUS, forceTomorrow = true)
            }
            IronAlarmReceiver.MODULE_GOALS -> if (preferences.isGoalsReminderEnabled) {
                scheduleDailyAlarm(17, 0, moduleType, RC_GOALS, forceTomorrow = true)
            }
            IronAlarmReceiver.MODULE_REFLECTION -> if (preferences.isReflectionReminderEnabled) {
                scheduleDailyAlarm(21, 0, moduleType, RC_REFLECTION, forceTomorrow = true)
            }
        }
    }

    /**
     * Schedules a one-time diagnostic test reminder 1 minute from now using setAndAllowWhileIdle.
     */
    fun scheduleOneMinuteTestReminder(): Long? {
        NotificationHelper.ensureChannelsCreated(context)
        if (alarmManager == null) return null

        val triggerAtMillis = System.currentTimeMillis() + 60_000L
        val intent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = ACTION_DIAGNOSTIC_TEST_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            RC_DIAGNOSTIC_TEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleWithAllowWhileIdle(triggerAtMillis, pendingIntent)
        preferences.setScheduledFireTime("diagnostic_test", triggerAtMillis)
        return triggerAtMillis
    }

    private fun scheduleDailyAlarm(
        hour: Int,
        minute: Int,
        moduleType: String,
        requestCode: Int,
        forceTomorrow: Boolean = false
    ) {
        if (alarmManager == null) return

        val intent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = ACTION_DISCREET_REMINDER
            putExtra(IronAlarmReceiver.EXTRA_MODULE_TYPE, moduleType)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceTomorrow || timeInMillis <= now) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        scheduleWithAllowWhileIdle(calendar.timeInMillis, pendingIntent)
        preferences.setScheduledFireTime("daily_$moduleType", calendar.timeInMillis)
    }

    private fun scheduleWithAllowWhileIdle(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val manager = alarmManager ?: return
        try {
            // Standard inexact scheduling: setAndAllowWhileIdle does not require SCHEDULE_EXACT_ALARM
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (_: Exception) {
            try {
                manager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: Exception) {
                // Ignore on restricted environments
            }
        }
    }

    fun cancelAlarm(requestCode: Int, fireTimeKey: String? = null, action: String = ACTION_DISCREET_REMINDER) {
        fireTimeKey?.let { preferences.clearScheduledFireTime(it) }
        if (alarmManager == null) return
        val intent = Intent(context, IronAlarmReceiver::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelAllReminders() {
        cancelAlarm(RC_HABITS, "daily_${IronAlarmReceiver.MODULE_HABITS}")
        cancelAlarm(RC_ROUTINE, "daily_${IronAlarmReceiver.MODULE_ROUTINE}")
        cancelAlarm(RC_FOCUS, "daily_${IronAlarmReceiver.MODULE_FOCUS}")
        cancelAlarm(RC_GOALS, "daily_${IronAlarmReceiver.MODULE_GOALS}")
        cancelAlarm(RC_REFLECTION, "daily_${IronAlarmReceiver.MODULE_REFLECTION}")
        preferences.clearDailyScheduledFireTimes()
    }

    fun getReminderHealthSnapshot(): ReminderHealthSnapshot {
        val upcoming = preferences.getUpcomingScheduledFireTimes()
        return ReminderHealthSnapshot(
            hasPermission = NotificationHelper.hasNotificationPermission(context),
            channelsEnabled = NotificationHelper.areReminderChannelsEnabled(context),
            scheduledCount = upcoming.size,
            nextFireTimeMillis = upcoming.firstOrNull(),
            isBatteryUnrestricted = NotificationHelper.isIgnoringBatteryOptimizations(context)
        )
    }
}
