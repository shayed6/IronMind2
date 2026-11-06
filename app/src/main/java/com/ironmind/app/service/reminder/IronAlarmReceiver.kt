package com.ironmind.app.service.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.ironmind.app.MainActivity
import com.ironmind.app.R
import java.util.Calendar

/**
 * BroadcastReceiver responsible for delivering scheduled reminders.
 * 
 * CORE PRIVACY RULES:
 * 1. Lock Screen Discretion: VISIBILITY_PRIVATE is enforced. All titles and
 *    messages use neutral, stoic alignment wording.
 * 2. Absolute Sensitive Word Prohibition: Never display "NoFap", "Relapse",
 *    "Urge", or intimate habit titles on public lock screens.
 * 3. Quiet Hours: Suppresses delivery if the user is in their configured quiet hours.
 */
class IronAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "ironmind_reminders_channel"

        const val EXTRA_MODULE_TYPE = "extra_module_type"
        const val MODULE_HABITS = "module_habits"
        const val MODULE_ROUTINE = "module_routine"
        const val MODULE_FOCUS = "module_focus"
        const val MODULE_GOALS = "module_goals"
        const val MODULE_REFLECTION = "module_reflection"

        private const val BASE_NOTIFICATION_ID = 3000
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = IronReminderPreferences(context)
        if (!prefs.isNotificationsEnabled) return

        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)

        // Respect quiet hours
        if (prefs.isCurrentlyInQuietHours(currentHour, currentMinute)) {
            return
        }

        val moduleType = intent?.getStringExtra(EXTRA_MODULE_TYPE) ?: MODULE_HABITS

        // Check per-module toggles
        val shouldShow = when (moduleType) {
            MODULE_HABITS -> prefs.isHabitsReminderEnabled
            MODULE_ROUTINE -> prefs.isRoutineReminderEnabled
            MODULE_FOCUS -> prefs.isFocusReminderEnabled
            MODULE_GOALS -> prefs.isGoalsReminderEnabled
            MODULE_REFLECTION -> prefs.isReflectionReminderEnabled
            else -> true
        }

        if (!shouldShow) return

        createNotificationChannel(context)
        displayNeutralNotification(context, moduleType)
    }

    private fun displayNeutralNotification(context: Context, moduleType: String) {
        val (title, text, notificationId) = when (moduleType) {
            MODULE_HABITS -> Triple(
                "Daily Discipline Check",
                "Time for your daily alignment. Consistent small steps forge character.",
                BASE_NOTIFICATION_ID + 1
            )
            MODULE_ROUTINE -> Triple(
                "Routine Ritual",
                "Your routine is ready. Center your mindset for the next block of the day.",
                BASE_NOTIFICATION_ID + 2
            )
            MODULE_FOCUS -> Triple(
                "Focus Session Ready",
                "Carve out your deliberate focus block. Eliminate distractions.",
                BASE_NOTIFICATION_ID + 3
            )
            MODULE_GOALS -> Triple(
                "Vision Alignment",
                "Review your milestones and keep your long-term compass true.",
                BASE_NOTIFICATION_ID + 4
            )
            MODULE_REFLECTION -> Triple(
                "Evening Reflection",
                "A quiet moment to review today's lessons, victories, and mindset.",
                BASE_NOTIFICATION_ID + 5
            )
            else -> Triple(
                "Iron Mind",
                "Discipline. Growth. Mindset. Progress.",
                BASE_NOTIFICATION_ID
            )
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Discipline Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Discreet, neutral notifications for habits, routines, focus, and evening reflection"
                setShowBadge(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
