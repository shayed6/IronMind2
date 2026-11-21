package com.ironmind.shayed.app.util.faith

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.ironmind.shayed.app.MainActivity
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.LanguagePreferenceManager
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface FaithWorkerEntryPoint {
    fun userPreferencesDataStore(): UserPreferencesDataStore
    fun faithReminderScheduler(): FaithReminderScheduler
    fun languagePreferenceManager(): LanguagePreferenceManager
}

class FaithReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            FaithWorkerEntryPoint::class.java
        )
        val userPreferencesDataStore = entryPoint.userPreferencesDataStore()
        val scheduler = entryPoint.faithReminderScheduler()
        val langCode = entryPoint.languagePreferenceManager().currentLanguageCode.first()

        val itemId = inputData.getString(KEY_ITEM_ID) ?: return Result.success()
        val itemName = inputData.getString(KEY_ITEM_NAME)?.takeIf { it.isNotBlank() }
            ?: "Scheduled Practice"

        // Always reschedule next day's prayer reminder for the saved place
        scheduler.rescheduleAllActiveFaithReminders(forceTomorrowForItemId = itemId)

        val locCtx = NotificationHelper.localizedContext(applicationContext, langCode)
        NotificationHelper.ensureChannelsCreated(applicationContext, langCode)

        if (!NotificationHelper.hasNotificationPermission(applicationContext) ||
            !NotificationHelper.areNotificationsEnabled(applicationContext) ||
            !NotificationHelper.isChannelEnabled(applicationContext, NotificationHelper.CHANNEL_ID_FAITH)
        ) {
            return Result.success()
        }

        val showNamesOnLock = userPreferencesDataStore.faithShowNamesOnLock.first()

        val neutralTitle = locCtx.getString(R.string.faith_notification_neutral_title).ifBlank { "Reminder" }
        val neutralBody = locCtx.getString(R.string.faith_notification_neutral_body).ifBlank { "Time for your scheduled practice" }

        val title = if (showNamesOnLock) itemName.ifBlank { neutralTitle } else neutralTitle
        val body = if (showNamesOnLock) {
            locCtx.getString(R.string.faith_notification_body_named, itemName).ifBlank { neutralBody }
        } else {
            neutralBody
        }

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            itemId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicVersion = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_ID_FAITH)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(neutralTitle)
            .setContentText(neutralBody)
            .build()

        val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_ID_FAITH)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVisibility(
                if (showNamesOnLock) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setPublicVersion(publicVersion)
            .build()

        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.notify(itemId.hashCode(), notification)

        return Result.success()
    }

    companion object {
        const val KEY_ITEM_ID = "key_item_id"
        const val KEY_ITEM_NAME = "key_item_name"

        fun scheduleReminder(
            context: Context,
            itemId: String,
            itemName: String,
            targetTime: LocalTime
        ) {
            val now = LocalDateTime.now()
            var targetDateTime = now.toLocalDate().atTime(targetTime)
            if (targetDateTime.isBefore(now)) {
                targetDateTime = targetDateTime.plusDays(1)
            }

            val delayDuration = Duration.between(now, targetDateTime)
            val workRequest = OneTimeWorkRequestBuilder<FaithReminderWorker>()
                .setInitialDelay(delayDuration.toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        KEY_ITEM_ID to itemId,
                        KEY_ITEM_NAME to itemName
                    )
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "faith_reminder_$itemId",
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }

        fun cancelReminder(context: Context, itemId: String) {
            try {
                WorkManager.getInstance(context).cancelUniqueWork("faith_reminder_$itemId")
            } catch (_: Exception) {
            }
        }
    }
}

class FaithDailyRecomputeWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val entryPoint = EntryPointAccessors.fromApplication(
                applicationContext,
                FaithWorkerEntryPoint::class.java
            )
            entryPoint.faithReminderScheduler().rescheduleAllActiveFaithReminders()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
