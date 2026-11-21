package com.ironmind.shayed.app.service.reminder

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ironmind.shayed.app.MainActivity
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.LanguagePreferenceManager
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.shayed.app.util.faith.FaithReminderScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderReceiverEntryPoint {
    fun ironReminderManager(): IronReminderManager
    fun ironReminderPreferences(): IronReminderPreferences
    fun faithReminderScheduler(): FaithReminderScheduler
    fun userPreferencesDataStore(): UserPreferencesDataStore
    fun languagePreferenceManager(): LanguagePreferenceManager
}

/**
 * BroadcastReceiver responsible for delivering scheduled reminders and
 * rescheduling alarms on reboot, app update, date/time/timezone changes, and after delivery.
 */
class IronAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = NotificationHelper.CHANNEL_ID_REMINDERS

        const val EXTRA_MODULE_TYPE = "extra_module_type"
        const val MODULE_HABITS = "module_habits"
        const val MODULE_ROUTINE = "module_routine"
        const val MODULE_FOCUS = "module_focus"
        const val MODULE_GOALS = "module_goals"
        const val MODULE_REFLECTION = "module_reflection"

        private const val BASE_NOTIFICATION_ID = 3000
        private const val BASE_FAITH_NOTIFICATION_ID = 4000
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            ReminderReceiverEntryPoint::class.java
        )

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        entryPoint.ironReminderManager().scheduleAllActiveReminders()
                        entryPoint.faithReminderScheduler().rescheduleAllActiveFaithReminders()
                    } catch (_: Exception) {
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }

            IronReminderManager.ACTION_DIAGNOSTIC_TEST_REMINDER -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        entryPoint.ironReminderPreferences().clearScheduledFireTime("diagnostic_test")
                        val langCode = entryPoint.languagePreferenceManager().currentLanguageCode.first()
                        NotificationHelper.sendImmediateTestNotification(appContext, langCode)
                    } catch (_: Exception) {
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }

            FaithReminderScheduler.ACTION_FAITH_REMINDER -> {
                val itemId = intent.getStringExtra(FaithReminderScheduler.EXTRA_FAITH_ITEM_ID) ?: return
                val nameEn = intent.getStringExtra(FaithReminderScheduler.EXTRA_FAITH_ITEM_NAME_EN)
                val nameBn = intent.getStringExtra(FaithReminderScheduler.EXTRA_FAITH_ITEM_NAME_BN)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        // Always recompute & schedule tomorrow's occurrence for the saved place
                        entryPoint.faithReminderScheduler()
                            .rescheduleAllActiveFaithReminders(forceTomorrowForItemId = itemId)

                        val langCode = entryPoint.languagePreferenceManager().currentLanguageCode.first()
                        NotificationHelper.ensureChannelsCreated(appContext, langCode)

                        if (!NotificationHelper.hasNotificationPermission(appContext) ||
                            !NotificationHelper.areNotificationsEnabled(appContext) ||
                            !NotificationHelper.isChannelEnabled(appContext, NotificationHelper.CHANNEL_ID_FAITH)
                        ) {
                            return@launch
                        }

                        val showNamesOnLock = entryPoint.userPreferencesDataStore().faithShowNamesOnLock.first()
                        val displayName = if (langCode == "bn") nameBn else nameEn
                        displayFaithNotification(appContext, itemId, displayName, showNamesOnLock, langCode)
                    } catch (_: Exception) {
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }

            IronReminderManager.ACTION_DISCREET_REMINDER -> {
                val moduleType = intent.getStringExtra(EXTRA_MODULE_TYPE) ?: MODULE_HABITS
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val prefs = entryPoint.ironReminderPreferences()
                        val reminderManager = entryPoint.ironReminderManager()

                        // Always schedule tomorrow's occurrence even if today's is suppressed by quiet hours
                        reminderManager.scheduleNextOccurrenceForModule(moduleType)

                        if (!prefs.isNotificationsEnabled) return@launch

                        val calendar = Calendar.getInstance()
                        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
                        val currentMinute = calendar.get(Calendar.MINUTE)
                        if (prefs.isCurrentlyInQuietHours(currentHour, currentMinute)) {
                            return@launch
                        }

                        val shouldShow = when (moduleType) {
                            MODULE_HABITS -> prefs.isHabitsReminderEnabled
                            MODULE_ROUTINE -> prefs.isRoutineReminderEnabled
                            MODULE_FOCUS -> prefs.isFocusReminderEnabled
                            MODULE_GOALS -> prefs.isGoalsReminderEnabled
                            MODULE_REFLECTION -> prefs.isReflectionReminderEnabled
                            else -> true
                        }
                        if (!shouldShow) return@launch

                        val langCode = entryPoint.languagePreferenceManager().currentLanguageCode.first()
                        NotificationHelper.ensureChannelsCreated(appContext, langCode)

                        if (!NotificationHelper.hasNotificationPermission(appContext) ||
                            !NotificationHelper.areNotificationsEnabled(appContext) ||
                            !NotificationHelper.isChannelEnabled(appContext, NotificationHelper.CHANNEL_ID_REMINDERS)
                        ) {
                            return@launch
                        }

                        val profilePrefs = appContext.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)
                        val maskNotifications = profilePrefs.getBoolean("pref_mask_notifications", true)

                        displayDiscreetNotification(appContext, moduleType, maskNotifications, langCode)
                    } catch (_: Exception) {
                    } finally {
                        pendingResult?.finish()
                    }
                }
            }
        }
    }

    private fun displayDiscreetNotification(
        context: Context,
        moduleType: String,
        maskContent: Boolean,
        langCode: String
    ) {
        val locCtx = NotificationHelper.localizedContext(context, langCode)
        val maskedTitle = locCtx.getString(R.string.reminder_masked_title).ifBlank { "IRON MIND" }
        val maskedBody = locCtx.getString(R.string.reminder_masked_body).ifBlank { "Time for your scheduled check-in." }

        val (rawTitle, rawBody, notificationId) = when (moduleType) {
            MODULE_HABITS -> Triple(
                locCtx.getString(R.string.reminder_habits_title),
                locCtx.getString(R.string.reminder_habits_body),
                BASE_NOTIFICATION_ID + 1
            )
            MODULE_ROUTINE -> Triple(
                locCtx.getString(R.string.reminder_routine_title),
                locCtx.getString(R.string.reminder_routine_body),
                BASE_NOTIFICATION_ID + 2
            )
            MODULE_FOCUS -> Triple(
                locCtx.getString(R.string.reminder_focus_title),
                locCtx.getString(R.string.reminder_focus_body),
                BASE_NOTIFICATION_ID + 3
            )
            MODULE_GOALS -> Triple(
                locCtx.getString(R.string.reminder_goals_title),
                locCtx.getString(R.string.reminder_goals_body),
                BASE_NOTIFICATION_ID + 4
            )
            MODULE_REFLECTION -> Triple(
                locCtx.getString(R.string.reminder_reflection_title),
                locCtx.getString(R.string.reminder_reflection_body),
                BASE_NOTIFICATION_ID + 5
            )
            else -> Triple(maskedTitle, maskedBody, BASE_NOTIFICATION_ID)
        }

        val finalTitle = if (maskContent) maskedTitle else rawTitle.ifBlank { maskedTitle }
        val finalBody = if (maskContent) maskedBody else rawBody.ifBlank { maskedBody }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(maskedTitle)
            .setContentText(maskedBody)
            .build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(finalTitle)
            .setContentText(finalBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(finalBody))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
    }

    private fun displayFaithNotification(
        context: Context,
        itemId: String,
        practiceName: String?,
        showNamesOnLock: Boolean,
        langCode: String
    ) {
        val locCtx = NotificationHelper.localizedContext(context, langCode)
        val neutralTitle = locCtx.getString(R.string.faith_notification_neutral_title).ifBlank { "Reminder" }
        val neutralBody = locCtx.getString(R.string.faith_notification_neutral_body).ifBlank { "Time for your scheduled practice" }

        val safeName = practiceName?.takeIf { it.isNotBlank() } ?: neutralTitle
        val title = if (showNamesOnLock) safeName else neutralTitle
        val body = if (showNamesOnLock) {
            locCtx.getString(R.string.faith_notification_body_named, safeName).ifBlank { neutralBody }
        } else {
            neutralBody
        }

        val notificationId = BASE_FAITH_NOTIFICATION_ID + (kotlin.math.abs(itemId.hashCode()) % 500)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicVersion = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID_FAITH)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(neutralTitle)
            .setContentText(neutralBody)
            .build()

        val notification = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID_FAITH)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(
                if (showNamesOnLock) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setPublicVersion(publicVersion)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
    }
}
