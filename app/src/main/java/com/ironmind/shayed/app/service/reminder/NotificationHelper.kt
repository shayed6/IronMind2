package com.ironmind.shayed.app.service.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ironmind.shayed.app.MainActivity
import com.ironmind.shayed.app.R
import java.util.Locale

object NotificationHelper {

    const val CHANNEL_ID_REMINDERS = "ironmind_reminders_channel"
    const val CHANNEL_ID_FAITH = "faith_reminders_channel"
    const val CHANNEL_ID_FOCUS = "ironmind_focus_timer_channel"

    const val NOTIFICATION_ID_DIAGNOSTIC_TEST = 3999

    fun ensureChannelsCreated(context: Context, languageCode: String? = null) {
        val locCtx = localizedContext(context, languageCode)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val remindersChannel = NotificationChannel(
            CHANNEL_ID_REMINDERS,
            locCtx.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = locCtx.getString(R.string.reminder_channel_desc)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val faithChannel = NotificationChannel(
            CHANNEL_ID_FAITH,
            locCtx.getString(R.string.faith_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = locCtx.getString(R.string.faith_notification_channel_desc)
            enableVibration(true)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val focusChannel = NotificationChannel(
            CHANNEL_ID_FOCUS,
            "Focus & Productivity Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows live remaining focus time and session status"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(remindersChannel)
        manager.createNotificationChannel(faithChannel)
        manager.createNotificationChannel(focusChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areNotificationsEnabled(context: Context): Boolean {
        return try {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        } catch (_: Exception) {
            false
        }
    }

    fun isChannelEnabled(context: Context, channelId: String): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        val channel = manager.getNotificationChannel(channelId) ?: return false
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun areReminderChannelsEnabled(context: Context): Boolean {
        ensureChannelsCreated(context)
        return areNotificationsEnabled(context) &&
            isChannelEnabled(context, CHANNEL_ID_REMINDERS) &&
            isChannelEnabled(context, CHANNEL_ID_FAITH)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }

    /**
     * Opens the system App Info / Battery settings page for this app without requesting
     * REQUEST_IGNORE_BATTERY_OPTIMIZATIONS.
     */
    fun openAppBatterySettings(context: Context) {
        openAppDetailsSettings(context)
    }

    private fun openAppDetailsSettings(context: Context) {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallback)
        } catch (_: Exception) {
            // No-op on devices without settings handler
        }
    }

    fun localizedContext(context: Context, languageCode: String? = null): Context {
        val resolvedLang = languageCode?.takeIf { it.isNotBlank() }
            ?: AppCompatDelegate.getApplicationLocales()[0]?.language
            ?: Locale.getDefault().language
        val locale = Locale(resolvedLang)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(config)
    }

    fun sendImmediateTestNotification(context: Context, languageCode: String? = null): Boolean {
        ensureChannelsCreated(context, languageCode)
        if (!hasNotificationPermission(context) ||
            !areNotificationsEnabled(context) ||
            !isChannelEnabled(context, CHANNEL_ID_REMINDERS)
        ) {
            return false
        }

        val locCtx = localizedContext(context, languageCode)
        val title = locCtx.getString(R.string.notification_test_title).ifBlank { "Test Notification" }
        val body = locCtx.getString(R.string.notification_test_body).ifBlank { "Notifications are active." }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_DIAGNOSTIC_TEST,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        manager.notify(NOTIFICATION_ID_DIAGNOSTIC_TEST, notification)
        return true
    }
}
