package com.ironmind.shayed.app.util.faith

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerReminderWorkerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(context, Configuration.Builder().build())
        }
        NotificationHelper.ensureChannelsCreated(context, "en")
    }

    @Test
    fun workerExposesStandardWorkerFactoryConstructor() {
        val ctor = PrayerReminderWorker::class.java.getConstructor(
            Context::class.java,
            WorkerParameters::class.java
        )
        assertNotNull(ctor)
    }

    @Test
    fun calculateNextPrayerOccurrence_selectsNextPrayerForSavedLocationAndRollsToTomorrow() {
        val dhakaZone = ZoneId.of("Asia/Dhaka")
        val enabledPrayers = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")

        // Morning after Fajr (~06:30) should pick Dhuhr
        val morningNow = ZonedDateTime.of(2026, 11, 17, 6, 30, 0, 0, dhakaZone)
        val nextFromMorning = PrayerReminderWorker.calculateNextPrayerOccurrence(
            now = morningNow,
            religion = "MUSLIM",
            latitude = 23.8103,
            longitude = 90.4125,
            zoneId = dhakaZone,
            calcMethod = SolarCalculations.CalculationMethod.KARACHI,
            asrSchool = "HANAFI",
            sundayServiceTime = "10:00",
            enabledIds = enabledPrayers
        )
        assertNotNull(nextFromMorning)
        assertEquals("dhuhr", nextFromMorning!!.itemId)
        assertTrue(nextFromMorning.triggerDateTime.isAfter(morningNow))

        // Late night (23:30) after Isha should roll over to tomorrow's Fajr
        val lateNightNow = ZonedDateTime.of(2026, 11, 17, 23, 30, 0, 0, dhakaZone)
        val nextFromNight = PrayerReminderWorker.calculateNextPrayerOccurrence(
            now = lateNightNow,
            religion = "MUSLIM",
            latitude = 23.8103,
            longitude = 90.4125,
            zoneId = dhakaZone,
            calcMethod = SolarCalculations.CalculationMethod.KARACHI,
            asrSchool = "HANAFI",
            sundayServiceTime = "10:00",
            enabledIds = enabledPrayers
        )
        assertNotNull(nextFromNight)
        assertEquals("fajr", nextFromNight!!.itemId)
        assertEquals(lateNightNow.toLocalDate().plusDays(1), nextFromNight.triggerDateTime.toLocalDate())
    }

    @Test
    fun calculateNextPrayerOccurrence_returnsNullWhenDisabledOrNoReligion() {
        val dhakaZone = ZoneId.of("Asia/Dhaka")
        val now = ZonedDateTime.of(2026, 11, 17, 10, 0, 0, 0, dhakaZone)

        val noneReligion = PrayerReminderWorker.calculateNextPrayerOccurrence(
            now = now,
            religion = "NONE",
            latitude = 23.8103,
            longitude = 90.4125,
            zoneId = dhakaZone,
            calcMethod = SolarCalculations.CalculationMethod.KARACHI,
            asrSchool = "HANAFI",
            sundayServiceTime = "10:00",
            enabledIds = setOf("fajr")
        )
        assertNull(noneReligion)

        val noEnabledPrayers = PrayerReminderWorker.calculateNextPrayerOccurrence(
            now = now,
            religion = "MUSLIM",
            latitude = 23.8103,
            longitude = 90.4125,
            zoneId = dhakaZone,
            calcMethod = SolarCalculations.CalculationMethod.KARACHI,
            asrSchool = "HANAFI",
            sundayServiceTime = "10:00",
            enabledIds = emptySet()
        )
        assertNull(noEnabledPrayers)
    }

    @Test
    fun scheduleNextNotificationWork_respectsPostNotificationsPermission() {
        val shadowApp = shadowOf(context as Application)
        val zone = ZoneId.of("Asia/Dhaka")
        val occurrence = NextPrayerOccurrence(
            itemId = "asr",
            nameEn = "Asr",
            nameBn = "আসর",
            triggerDateTime = ZonedDateTime.now(zone).plusHours(2)
        )

        // 1. Denied POST_NOTIFICATIONS -> must NOT enqueue notification work
        shadowApp.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(PrayerReminderWorker.hasPostNotificationsPermission(context))

        PrayerReminderWorker.scheduleNextNotificationWork(context, occurrence, 60_000L)
        val deniedInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(PrayerReminderWorker.NEXT_NOTIFICATION_WORK_NAME)
            .get()
        assertTrue(
            "No active WorkManager notification should be enqueued when POST_NOTIFICATIONS is denied",
            deniedInfos.none { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING }
        )

        // 2. Granted POST_NOTIFICATIONS -> schedules OneTimeWorkRequest
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(PrayerReminderWorker.hasPostNotificationsPermission(context))

        PrayerReminderWorker.scheduleNextNotificationWork(context, occurrence, 60_000L)
        val grantedInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(PrayerReminderWorker.NEXT_NOTIFICATION_WORK_NAME)
            .get()
        assertTrue(
            "WorkManager notification should be enqueued when POST_NOTIFICATIONS is granted",
            grantedInfos.any { it.state == WorkInfo.State.ENQUEUED }
        )
    }
}
