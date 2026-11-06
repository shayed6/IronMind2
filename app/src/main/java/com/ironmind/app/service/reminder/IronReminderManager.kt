package com.ironmind.app.service.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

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
    }

    /**
     * Schedules standard daily alignment reminders for active modules.
     */
    fun scheduleAllActiveReminders() {
        if (!preferences.isNotificationsEnabled) {
            cancelAllReminders()
            return
        }

        // Habit Morning Alignment (08:00 AM)
        if (preferences.isHabitsReminderEnabled) {
            scheduleDailyAlarm(8, 0, IronAlarmReceiver.MODULE_HABITS, RC_HABITS)
        } else {
            cancelAlarm(RC_HABITS)
        }

        // Routine Kickoff (09:00 AM)
        if (preferences.isRoutineReminderEnabled) {
            scheduleDailyAlarm(9, 0, IronAlarmReceiver.MODULE_ROUTINE, RC_ROUTINE)
        } else {
            cancelAlarm(RC_ROUTINE)
        }

        // Focus Window Invitation (02:00 PM)
        if (preferences.isFocusReminderEnabled) {
            scheduleDailyAlarm(14, 0, IronAlarmReceiver.MODULE_FOCUS, RC_FOCUS)
        } else {
            cancelAlarm(RC_FOCUS)
        }

        // Goal Midday Review (05:00 PM)
        if (preferences.isGoalsReminderEnabled) {
            scheduleDailyAlarm(17, 0, IronAlarmReceiver.MODULE_GOALS, RC_GOALS)
        } else {
            cancelAlarm(RC_GOALS)
        }

        // Evening Reflection (09:00 PM)
        if (preferences.isReflectionReminderEnabled) {
            scheduleDailyAlarm(21, 0, IronAlarmReceiver.MODULE_REFLECTION, RC_REFLECTION)
        } else {
            cancelAlarm(RC_REFLECTION)
        }
    }

    private fun scheduleDailyAlarm(hour: Int, minute: Int, moduleType: String, requestCode: Int) {
        if (alarmManager == null) return

        val intent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = "com.ironmind.app.ACTION_DISCREET_REMINDER"
            putExtra(IronAlarmReceiver.EXTRA_MODULE_TYPE, moduleType)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // If time already passed today, advance to tomorrow
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Fallback for devices without exact alarm privileges
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelAlarm(requestCode: Int) {
        if (alarmManager == null) return
        val intent = Intent(context, IronAlarmReceiver::class.java)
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
        cancelAlarm(RC_HABITS)
        cancelAlarm(RC_ROUTINE)
        cancelAlarm(RC_FOCUS)
        cancelAlarm(RC_GOALS)
        cancelAlarm(RC_REFLECTION)
    }
}
