package com.ironmind.shayed.app.util.faith

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ironmind.shayed.app.MainActivity
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class NextPrayerOccurrence(
    val itemId: String,
    val nameEn: String,
    val nameBn: String,
    val triggerDateTime: ZonedDateTime
)

/**
 * Daily WorkManager worker that calculates the next upcoming prayer time
 * based on the user's saved location and schedules a local notification,
 * strictly respecting the Android 13+ POST_NOTIFICATIONS runtime permission.
 */
class PrayerReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            FaithWorkerEntryPoint::class.java
        )
        val mode = inputData.getString(KEY_WORK_MODE) ?: MODE_CALCULATE_DAILY

        return when (mode) {
            MODE_SHOW_NOTIFICATION -> handleShowNotification(entryPoint)
            else -> handleCalculateAndScheduleNext(entryPoint)
        }
    }

    private suspend fun handleCalculateAndScheduleNext(
        entryPoint: FaithWorkerEntryPoint,
        excludeCurrentNowItemId: String? = null
    ): Result {
        val userPreferencesDataStore = entryPoint.userPreferencesDataStore()
        val religion = userPreferencesDataStore.faithReligion.first()
        val enabledIds = userPreferencesDataStore.faithReminders.first()

        if (religion.isNullOrBlank() || religion == "NONE" || enabledIds.isEmpty()) {
            cancelScheduledNotification(applicationContext)
            return Result.success()
        }

        val langCode = entryPoint.languagePreferenceManager().currentLanguageCode.first()
        NotificationHelper.ensureChannelsCreated(applicationContext, langCode)

        if (!canPostNotifications(applicationContext)) {
            cancelScheduledNotification(applicationContext)
            return Result.success()
        }

        val lat = userPreferencesDataStore.faithPlaceLat.first()
        val lng = userPreferencesDataStore.faithPlaceLng.first()
        val zoneStr = userPreferencesDataStore.faithPlaceZone.first()
        val calcMethodStr = userPreferencesDataStore.faithCalcMethod.first()
        val asrSchool = userPreferencesDataStore.faithAsrSchool.first()
        val sundayTimeStr = userPreferencesDataStore.faithSundayServiceTime.first()

        val zoneId = try {
            ZoneId.of(zoneStr)
        } catch (_: Exception) {
            ZoneId.systemDefault()
        }

        val calcMethod = when (calcMethodStr) {
            "MWL" -> SolarCalculations.CalculationMethod.MWL
            "MAKKAH" -> SolarCalculations.CalculationMethod.MAKKAH
            "EGYPT" -> SolarCalculations.CalculationMethod.EGYPT
            "ISNA" -> SolarCalculations.CalculationMethod.ISNA
            else -> SolarCalculations.CalculationMethod.KARACHI
        }

        val now = ZonedDateTime.now(zoneId)
        val nextPrayer = calculateNextPrayerOccurrence(
            now = if (excludeCurrentNowItemId != null) now.plusSeconds(60) else now,
            religion = religion,
            latitude = lat,
            longitude = lng,
            zoneId = zoneId,
            calcMethod = calcMethod,
            asrSchool = asrSchool,
            sundayServiceTime = sundayTimeStr,
            enabledIds = enabledIds
        )

        if (nextPrayer == null) {
            cancelScheduledNotification(applicationContext)
            return Result.success()
        }

        val delayMillis = Duration.between(now, nextPrayer.triggerDateTime)
            .toMillis()
            .coerceAtLeast(0L)

        scheduleNextNotificationWork(
            context = applicationContext,
            occurrence = nextPrayer,
            delayMillis = delayMillis
        )
        return Result.success()
    }

    private suspend fun handleShowNotification(entryPoint: FaithWorkerEntryPoint): Result {
        val itemId = inputData.getString(KEY_ITEM_ID) ?: return Result.success()
        val nameEn = inputData.getString(KEY_ITEM_NAME_EN)
        val nameBn = inputData.getString(KEY_ITEM_NAME_BN)

        val userPreferencesDataStore = entryPoint.userPreferencesDataStore()
        val enabledIds = userPreferencesDataStore.faithReminders.first()
        val langCode = entryPoint.languagePreferenceManager().currentLanguageCode.first()

        NotificationHelper.ensureChannelsCreated(applicationContext, langCode)

        if (itemId in enabledIds && canPostNotifications(applicationContext)) {
            val showNamesOnLock = userPreferencesDataStore.faithShowNamesOnLock.first()
            val practiceName = if (langCode == "bn") nameBn else nameEn
            postLocalNotification(
                context = applicationContext,
                itemId = itemId,
                practiceName = practiceName,
                showNamesOnLock = showNamesOnLock,
                langCode = langCode
            )
        }

        // Chain calculation for the next upcoming prayer
        return handleCalculateAndScheduleNext(
            entryPoint = entryPoint,
            excludeCurrentNowItemId = itemId
        )
    }

    private fun postLocalNotification(
        context: Context,
        itemId: String,
        practiceName: String?,
        showNamesOnLock: Boolean,
        langCode: String
    ) {
        if (!hasPostNotificationsPermission(context)) return

        val locCtx = NotificationHelper.localizedContext(context, langCode)
        val neutralTitle = locCtx.getString(R.string.faith_notification_neutral_title).ifBlank { "Reminder" }
        val neutralBody = locCtx.getString(R.string.faith_notification_neutral_body)
            .ifBlank { "Time for your scheduled practice" }

        val safeName = practiceName?.takeIf { it.isNotBlank() } ?: neutralTitle
        val title = if (showNamesOnLock) safeName else neutralTitle
        val body = if (showNamesOnLock) {
            locCtx.getString(R.string.faith_notification_body_named, safeName).ifBlank { neutralBody }
        } else {
            neutralBody
        }

        val notificationId = BASE_FAITH_NOTIFICATION_ID + (abs(itemId.hashCode()) % 500)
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

        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently on Android 13+
        }
    }

    companion object {
        const val DAILY_WORK_NAME = "prayer_reminder_daily_work"
        const val NEXT_NOTIFICATION_WORK_NAME = "prayer_reminder_next_notification_work"

        const val KEY_WORK_MODE = "key_work_mode"
        const val MODE_CALCULATE_DAILY = "mode_calculate_daily"
        const val MODE_SHOW_NOTIFICATION = "mode_show_notification"

        const val KEY_ITEM_ID = "key_prayer_item_id"
        const val KEY_ITEM_NAME_EN = "key_prayer_item_name_en"
        const val KEY_ITEM_NAME_BN = "key_prayer_item_name_bn"

        private const val BASE_FAITH_NOTIFICATION_ID = 4000

        fun hasPostNotificationsPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun canPostNotifications(context: Context): Boolean {
            return hasPostNotificationsPermission(context) &&
                NotificationHelper.areNotificationsEnabled(context) &&
                NotificationHelper.isChannelEnabled(context, NotificationHelper.CHANNEL_ID_FAITH)
        }

        fun scheduleDaily(context: Context) {
            try {
                val request = PeriodicWorkRequestBuilder<PrayerReminderWorker>(
                    24,
                    TimeUnit.HOURS
                ).setInputData(
                    workDataOf(KEY_WORK_MODE to MODE_CALCULATE_DAILY)
                ).build()

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    DAILY_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } catch (_: Exception) {
                // Ignore if WorkManager is not initialized in unit test environments
            }
        }

        fun triggerImmediateRecalculation(context: Context) {
            try {
                val request = OneTimeWorkRequestBuilder<PrayerReminderWorker>()
                    .setInputData(workDataOf(KEY_WORK_MODE to MODE_CALCULATE_DAILY))
                    .build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    "prayer_reminder_recalc_now",
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            } catch (_: Exception) {
            }
        }

        fun cancelScheduledNotification(context: Context) {
            try {
                WorkManager.getInstance(context).cancelUniqueWork(NEXT_NOTIFICATION_WORK_NAME)
            } catch (_: Exception) {
            }
        }

        fun cancelAll(context: Context) {
            try {
                val wm = WorkManager.getInstance(context)
                wm.cancelUniqueWork(DAILY_WORK_NAME)
                wm.cancelUniqueWork(NEXT_NOTIFICATION_WORK_NAME)
                wm.cancelUniqueWork("prayer_reminder_recalc_now")
            } catch (_: Exception) {
            }
        }

        internal fun scheduleNextNotificationWork(
            context: Context,
            occurrence: NextPrayerOccurrence,
            delayMillis: Long
        ) {
            if (!hasPostNotificationsPermission(context)) {
                cancelScheduledNotification(context)
                return
            }
            try {
                val request = OneTimeWorkRequestBuilder<PrayerReminderWorker>()
                    .setInitialDelay(delayMillis.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
                    .setInputData(
                        workDataOf(
                            KEY_WORK_MODE to MODE_SHOW_NOTIFICATION,
                            KEY_ITEM_ID to occurrence.itemId,
                            KEY_ITEM_NAME_EN to occurrence.nameEn,
                            KEY_ITEM_NAME_BN to occurrence.nameBn
                        )
                    )
                    .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    NEXT_NOTIFICATION_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            } catch (_: Exception) {
            }
        }

        /**
         * Calculates the earliest upcoming enabled prayer occurrence from [now]
         * using the user's saved coordinates, time zone, and calculation preferences.
         */
        fun calculateNextPrayerOccurrence(
            now: ZonedDateTime,
            religion: String,
            latitude: Double,
            longitude: Double,
            zoneId: ZoneId,
            calcMethod: SolarCalculations.CalculationMethod,
            asrSchool: String,
            sundayServiceTime: String,
            enabledIds: Set<String>
        ): NextPrayerOccurrence? {
            if (religion.isBlank() || religion == "NONE" || enabledIds.isEmpty()) return null

            val candidateIds = itemIdsForReligion(religion).filter { it in enabledIds }
            if (candidateIds.isEmpty()) return null

            val today = now.toLocalDate()
            val tomorrow = today.plusDays(1)
            val todaySolar = SolarCalculations.calculateSolarTimes(
                date = today,
                latitude = latitude,
                longitude = longitude,
                zoneId = zoneId,
                calcMethod = calcMethod
            )
            val tomorrowSolar = SolarCalculations.calculateSolarTimes(
                date = tomorrow,
                latitude = latitude,
                longitude = longitude,
                zoneId = zoneId,
                calcMethod = calcMethod
            )

            var earliest: NextPrayerOccurrence? = null

            for (itemId in candidateIds) {
                val todayTime = FaithReminderScheduler.getItemTimeForDate(
                    itemId = itemId,
                    solar = todaySolar,
                    asrSchool = asrSchool,
                    sundayServiceTime = sundayServiceTime
                )
                val tomorrowTime = FaithReminderScheduler.getItemTimeForDate(
                    itemId = itemId,
                    solar = tomorrowSolar,
                    asrSchool = asrSchool,
                    sundayServiceTime = sundayServiceTime
                )
                if (todayTime == null || tomorrowTime == null) continue

                var targetZdt = if (itemId == "sunday_service") {
                    var checkDate = today
                    val candidateToday = today.atTime(todayTime).atZone(zoneId)
                    if (checkDate.dayOfWeek == DayOfWeek.SUNDAY && candidateToday.isAfter(now)) {
                        candidateToday
                    } else {
                        checkDate = tomorrow
                        while (checkDate.dayOfWeek != DayOfWeek.SUNDAY) {
                            checkDate = checkDate.plusDays(1)
                        }
                        checkDate.atTime(todayTime).atZone(zoneId)
                    }
                } else {
                    val candidateToday = today.atTime(todayTime).atZone(zoneId)
                    if (candidateToday.isAfter(now)) {
                        candidateToday
                    } else {
                        tomorrow.atTime(tomorrowTime).atZone(zoneId)
                    }
                }

                if (earliest == null || targetZdt.isBefore(earliest.triggerDateTime)) {
                    val names = FaithReminderScheduler.getDisplayNamesForItem(itemId)
                    earliest = NextPrayerOccurrence(
                        itemId = itemId,
                        nameEn = names.first,
                        nameBn = names.second,
                        triggerDateTime = targetZdt
                    )
                }
            }

            return earliest
        }

        private fun itemIdsForReligion(religion: String): List<String> {
            return when (religion) {
                "MUSLIM" -> listOf("tahajjud", "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
                "HINDU" -> listOf("brahma_muhurta", "pratah_sandhya", "madhyahna_sandhya", "sayam_sandhya")
                "CHRISTIAN" -> listOf(
                    "morning_prayer", "terce", "sext", "none",
                    "evening_prayer", "compline", "sunday_service"
                )
                "BUDDHIST" -> listOf("buddhist_morning", "buddhist_midday", "buddhist_evening")
                "OTHER" -> listOf("custom_morning", "custom_midday", "custom_evening")
                else -> emptyList()
            }
        }
    }
}
