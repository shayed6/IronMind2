package com.ironmind.shayed.app.util.faith

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.shayed.app.service.reminder.IronAlarmReceiver
import com.ironmind.shayed.app.service.reminder.IronReminderPreferences
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class FaithReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val reminderPreferences: IronReminderPreferences
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    companion object {
        const val ACTION_FAITH_REMINDER = "com.ironmind.shayed.app.ACTION_FAITH_REMINDER"
        const val EXTRA_FAITH_ITEM_ID = "extra_faith_item_id"
        const val EXTRA_FAITH_ITEM_NAME_EN = "extra_faith_item_name_en"
        const val EXTRA_FAITH_ITEM_NAME_BN = "extra_faith_item_name_bn"

        private const val RC_FAITH_BASE = 2000
        private const val DAILY_RECOMPUTE_WORK_NAME = "faith_daily_recompute_work"

        private val ALL_FAITH_ITEM_IDS = listOf(
            "tahajjud", "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha",
            "brahma_muhurta", "pratah_sandhya", "madhyahna_sandhya", "sayam_sandhya",
            "morning_prayer", "terce", "sext", "none", "evening_prayer", "compline", "sunday_service",
            "buddhist_morning", "buddhist_midday", "buddhist_evening",
            "custom_morning", "custom_midday", "custom_evening"
        )

        fun requestCodeForItem(itemId: String): Int {
            val index = ALL_FAITH_ITEM_IDS.indexOf(itemId)
            return if (index >= 0) {
                RC_FAITH_BASE + index
            } else {
                RC_FAITH_BASE + 500 + ((itemId.hashCode() and 0x7fffffff) % 500)
            }
        }

        internal fun getItemTimeForDate(
            itemId: String,
            solar: SolarCalculations.SolarTimes,
            asrSchool: String,
            sundayServiceTime: String
        ): LocalTime? {
            val asrTime = if (asrSchool == "SHAFI") solar.asrShafi else solar.asrHanafi
            return when (itemId) {
                "tahajjud" -> SolarCalculations.calculateTahajjud(solar.isha, solar.fajr)
                "fajr" -> solar.fajr
                "sunrise", "pratah_sandhya", "morning_prayer", "buddhist_morning", "custom_morning" -> solar.sunrise
                "dhuhr", "madhyahna_sandhya", "buddhist_midday", "custom_midday" -> solar.solarNoon
                "asr" -> asrTime
                "maghrib", "sayam_sandhya", "evening_prayer", "buddhist_evening", "custom_evening" -> solar.sunset
                "isha" -> solar.isha
                "brahma_muhurta" -> solar.brahmaMuhurtaStart
                "terce" -> LocalTime.of(9, 0)
                "sext" -> LocalTime.of(12, 0)
                "none" -> LocalTime.of(15, 0)
                "compline" -> LocalTime.of(21, 0)
                "sunday_service" -> try {
                    LocalTime.parse(sundayServiceTime)
                } catch (_: Exception) {
                    LocalTime.of(10, 0)
                }
                else -> null
            }
        }

        internal fun getDisplayNamesForItem(itemId: String): Pair<String, String> {
            return when (itemId) {
                "tahajjud" -> "Tahajjud" to "তাহাজ্জুদ"
                "fajr" -> "Fajr" to "ফজর"
                "sunrise" -> "Sunrise" to "সূর্যোদয়"
                "dhuhr" -> "Dhuhr" to "যোহর"
                "asr" -> "Asr" to "আসর"
                "maghrib" -> "Maghrib" to "মাগরিব"
                "isha" -> "Isha" to "ইশা"
                "brahma_muhurta" -> "Brahma Muhurta" to "ব্রাহ্ম মুহূর্ত"
                "pratah_sandhya" -> "Pratah Sandhya" to "প্রাতঃসন্ধ্যা"
                "madhyahna_sandhya" -> "Madhyahna Sandhya" to "মধ্যাহ্ন সন্ধ্যা"
                "sayam_sandhya" -> "Sayam Sandhya" to "সায়ংসন্ধ্যা"
                "morning_prayer" -> "Morning Prayer" to "প্রভাতী প্রার্থনা"
                "terce" -> "Terce" to "টার্স"
                "sext" -> "Sext" to "সেক্সট"
                "none" -> "None" to "নান"
                "evening_prayer" -> "Evening Prayer" to "সন্ধ্যা প্রার্থনা"
                "compline" -> "Compline" to "কম্পলাইন"
                "sunday_service" -> "Sunday Service" to "রবিবার উপাসনা"
                "buddhist_morning" -> "Morning Chanting" to "প্রভাতী বন্দনা"
                "buddhist_midday" -> "Midday Meditation" to "মধ্যাহ্ন ভাবনা"
                "buddhist_evening" -> "Evening Chanting" to "সান্ধ্য বন্দনা"
                "custom_morning" -> "Morning Reflection" to "প্রভাতী অনুধ্যান"
                "custom_midday" -> "Midday Pause" to "মধ্যাহ্ন বিরতি"
                "custom_evening" -> "Evening Gratitude" to "সান্ধ্য কৃতজ্ঞতা"
                else -> "Daily Practice" to "দৈনিক অনুশীলন"
            }
        }
    }

    suspend fun rescheduleAllActiveFaithReminders(forceTomorrowForItemId: String? = null) {
        NotificationHelper.ensureChannelsCreated(context)

        val enabledIds = userPreferencesDataStore.faithReminders.first()
        val religion = userPreferencesDataStore.faithReligion.first()

        // Cancel any disabled items first
        ALL_FAITH_ITEM_IDS.filter { it !in enabledIds }.forEach { itemId ->
            cancelFaithAlarm(itemId)
        }

        if (enabledIds.isEmpty() || religion.isNullOrBlank() || religion == "NONE") {
            reminderPreferences.clearFaithScheduledFireTimes()
            PrayerReminderWorker.cancelAll(context)
            return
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
        val today = now.toLocalDate()
        val tomorrow = today.plusDays(1)

        val todaySolar = SolarCalculations.calculateSolarTimes(today, lat, lng, zoneId, calcMethod)
        val tomorrowSolar = SolarCalculations.calculateSolarTimes(tomorrow, lat, lng, zoneId, calcMethod)

        enabledIds.forEach { itemId ->
            val names = getDisplayNamesForItem(itemId)
            val todayTime = getItemTimeForDate(itemId, todaySolar, asrSchool, sundayTimeStr)
            val tomorrowTime = getItemTimeForDate(itemId, tomorrowSolar, asrSchool, sundayTimeStr)

            if (todayTime != null && tomorrowTime != null) {
                var targetZdt = if (forceTomorrowForItemId == itemId) {
                    tomorrow.atTime(tomorrowTime).atZone(zoneId)
                } else {
                    val candidateToday = today.atTime(todayTime).atZone(zoneId)
                    if (candidateToday.isAfter(now)) candidateToday
                    else tomorrow.atTime(tomorrowTime).atZone(zoneId)
                }

                // Sunday service only fires on Sundays if next match isn't Sunday
                if (itemId == "sunday_service") {
                    var checkDate = targetZdt.toLocalDate()
                    while (checkDate.dayOfWeek != DayOfWeek.SUNDAY) {
                        checkDate = checkDate.plusDays(1)
                    }
                    targetZdt = checkDate.atTime(todayTime).atZone(zoneId)
                }

                scheduleFaithAlarm(
                    itemId = itemId,
                    nameEn = names.first,
                    nameBn = names.second,
                    triggerAtMillis = targetZdt.toInstant().toEpochMilli()
                )
            }
        }

        ensureDailyRecomputeScheduled()
    }

    suspend fun scheduleSingleFaithReminder(itemId: String) {
        rescheduleAllActiveFaithReminders()
        // If item isn't in DataStore set yet due to race, ensure it gets scheduled cleanly
        if (itemId !in userPreferencesDataStore.faithReminders.first()) {
            // Wait a moment or rely on rescheduleAllActiveFaithReminders after DataStore edit
        }
    }

    fun cancelFaithAlarm(itemId: String) {
        reminderPreferences.clearScheduledFireTime("faith_$itemId")
        val manager = alarmManager ?: return
        val intent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = ACTION_FAITH_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeForItem(itemId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        FaithReminderWorker.cancelReminder(context, itemId)
    }

    fun cancelAllFaithReminders() {
        ALL_FAITH_ITEM_IDS.forEach { cancelFaithAlarm(it) }
        reminderPreferences.clearFaithScheduledFireTimes()
        PrayerReminderWorker.cancelAll(context)
        try {
            WorkManager.getInstance(context).cancelUniqueWork(DAILY_RECOMPUTE_WORK_NAME)
        } catch (_: Exception) {
        }
    }

    fun ensureDailyRecomputeScheduled() {
        PrayerReminderWorker.scheduleDaily(context)
        if (PrayerReminderWorker.canPostNotifications(context)) {
            PrayerReminderWorker.triggerImmediateRecalculation(context)
        } else {
            PrayerReminderWorker.cancelScheduledNotification(context)
        }
        try {
            val periodicRequest = PeriodicWorkRequestBuilder<FaithDailyRecomputeWorker>(
                24, TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                DAILY_RECOMPUTE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        } catch (_: Exception) {
            // Ignore in test environments if WorkManager isn't initialized
        }
    }

    private fun scheduleFaithAlarm(
        itemId: String,
        nameEn: String,
        nameBn: String,
        triggerAtMillis: Long
    ) {
        val manager = alarmManager ?: return
        val intent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = ACTION_FAITH_REMINDER
            putExtra(EXTRA_FAITH_ITEM_ID, itemId)
            putExtra(EXTRA_FAITH_ITEM_NAME_EN, nameEn)
            putExtra(EXTRA_FAITH_ITEM_NAME_BN, nameBn)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeForItem(itemId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } catch (_: Exception) {
            try {
                manager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } catch (_: Exception) {
            }
        }
        reminderPreferences.setScheduledFireTime("faith_$itemId", triggerAtMillis)
    }

    private fun getItemTimeForDate(
        itemId: String,
        solar: SolarCalculations.SolarTimes,
        asrSchool: String,
        sundayServiceTime: String
    ): LocalTime? = Companion.getItemTimeForDate(itemId, solar, asrSchool, sundayServiceTime)

    private fun getDisplayNamesForItem(itemId: String): Pair<String, String> =
        Companion.getDisplayNamesForItem(itemId)
}
