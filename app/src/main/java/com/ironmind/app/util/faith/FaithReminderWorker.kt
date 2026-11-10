package com.ironmind.app.util.faith

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.ironmind.app.R
import com.ironmind.app.data.local.datastore.UserPreferencesDataStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class FaithReminderWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val userPreferencesDataStore: UserPreferencesDataStore
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val itemId = inputData.getString(KEY_ITEM_ID) ?: return Result.success()
        val itemName = inputData.getString(KEY_ITEM_NAME) ?: "Prayer / Practice"
        val showNamesOnLock = userPreferencesDataStore.faithShowNamesOnLock.first()

        val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "faith_reminders_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                appContext.getString(R.string.faith_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = appContext.getString(R.string.faith_notification_channel_desc)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Neutral wording on lock screen if showNamesOnLock is off
        val title = if (showNamesOnLock) itemName else appContext.getString(R.string.faith_notification_neutral_title)
        val body = if (showNamesOnLock) {
            appContext.getString(R.string.faith_notification_body_named, itemName)
        } else {
            appContext.getString(R.string.faith_notification_neutral_body)
        }

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setVisibility(if (showNamesOnLock) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        notificationManager.notify(itemId.hashCode(), notification)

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
            WorkManager.getInstance(context).cancelUniqueWork("faith_reminder_$itemId")
        }
    }
}
