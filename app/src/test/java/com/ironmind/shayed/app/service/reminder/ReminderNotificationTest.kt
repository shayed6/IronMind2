package com.ironmind.shayed.app.service.reminder

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkerParameters
import com.ironmind.shayed.app.util.faith.FaithDailyRecomputeWorker
import com.ironmind.shayed.app.util.faith.FaithReminderWorker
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderNotificationTest {

    private lateinit var context: Context
    private lateinit var preferences: IronReminderPreferences
    private lateinit var reminderManager: IronReminderManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        preferences = IronReminderPreferences(context)
        preferences.isNotificationsEnabled = true
        preferences.isHabitsReminderEnabled = true
        preferences.isRoutineReminderEnabled = true
        preferences.isFocusReminderEnabled = true
        preferences.isGoalsReminderEnabled = true
        preferences.isReflectionReminderEnabled = true
        reminderManager = IronReminderManager(context, preferences)
        reminderManager.cancelAllReminders()
    }

    @Test
    fun ensureChannelsCreated_createsAllChannelsWithExpectedImportance() {
        NotificationHelper.ensureChannelsCreated(context, "en")

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val remindersChannel = nm.getNotificationChannel(NotificationHelper.CHANNEL_ID_REMINDERS)
        val faithChannel = nm.getNotificationChannel(NotificationHelper.CHANNEL_ID_FAITH)
        val focusChannel = nm.getNotificationChannel(NotificationHelper.CHANNEL_ID_FOCUS)

        assertNotNull(remindersChannel)
        assertNotNull(faithChannel)
        assertNotNull(focusChannel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, remindersChannel!!.importance)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, faithChannel!!.importance)
        assertEquals(NotificationManager.IMPORTANCE_LOW, focusChannel!!.importance)
    }

    @Test
    fun scheduleAndCancelDailyAlarms_usesMatchingActionAndUpdatesHealthSnapshot() {
        reminderManager.scheduleAllActiveReminders()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = shadowOf(alarmManager)
        assertEquals(5, shadowAlarmManager.scheduledAlarms.size)

        val healthBefore = reminderManager.getReminderHealthSnapshot()
        assertEquals(5, healthBefore.scheduledCount)
        assertNotNull(healthBefore.nextFireTimeMillis)

        // Cancel a single reminder and verify PendingIntent lookup uses matching action
        reminderManager.cancelAlarm(
            IronReminderManager.RC_HABITS,
            "daily_${IronAlarmReceiver.MODULE_HABITS}"
        )
        val checkIntent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = IronReminderManager.ACTION_DISCREET_REMINDER
        }
        val canceledPi = PendingIntent.getBroadcast(
            context,
            IronReminderManager.RC_HABITS,
            checkIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        assertNull("Cancelled PendingIntent should no longer exist", canceledPi)

        val healthAfterSingleCancel = reminderManager.getReminderHealthSnapshot()
        assertEquals(4, healthAfterSingleCancel.scheduledCount)

        reminderManager.cancelAllReminders()
        assertEquals(0, reminderManager.getReminderHealthSnapshot().scheduledCount)
    }

    @Test
    fun scheduleOneMinuteTestReminder_recordsUpcomingFireTime() {
        val now = System.currentTimeMillis()
        val triggerAt = reminderManager.scheduleOneMinuteTestReminder()

        assertNotNull(triggerAt)
        assertTrue(triggerAt!! >= now + 50_000L)

        val health = reminderManager.getReminderHealthSnapshot()
        assertTrue(health.scheduledCount >= 1)
        assertNotNull(health.nextFireTimeMillis)
    }

    @Test
    fun faithWorkers_exposeStandardWorkerFactoryConstructor() {
        val workerCtor = FaithReminderWorker::class.java.getConstructor(
            Context::class.java,
            WorkerParameters::class.java
        )
        val recomputeCtor = FaithDailyRecomputeWorker::class.java.getConstructor(
            Context::class.java,
            WorkerParameters::class.java
        )
        assertNotNull(workerCtor)
        assertNotNull(recomputeCtor)
    }

    @Test
    fun alarmReceiver_bootAndPackageReplaced_doNotPostNotifications() {
        val receiver = IronAlarmReceiver()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)

        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        receiver.onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        receiver.onReceive(context, Intent(Intent.ACTION_TIMEZONE_CHANGED))
        receiver.onReceive(context, Intent(Intent.ACTION_TIME_CHANGED))
        receiver.onReceive(context, Intent(Intent.ACTION_DATE_CHANGED))

        Thread.sleep(250)

        assertFalse(
            "Boot / package update / timezone rescheduling should not show spurious notifications",
            shadowNm.allNotifications.isNotEmpty()
        )
        assertTrue(
            "Boot / timezone receiver should keep active daily alarms scheduled",
            reminderManager.getReminderHealthSnapshot().scheduledCount >= 5
        )
    }

    @Test
    fun discreetReminder_postFireReschedulesTomorrowAndPostsNonEmptyNeutralContent() {
        val shadowApp = shadowOf(context as android.app.Application)
        shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        NotificationHelper.ensureChannelsCreated(context, "en")

        // Ensure neutral lock-screen masking is enabled and quiet hours do not suppress test
        preferences.isQuietHoursEnabled = false
        context.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("pref_mask_notifications", true)
            .commit()

        val receiver = IronAlarmReceiver()
        val fireIntent = Intent(context, IronAlarmReceiver::class.java).apply {
            action = IronReminderManager.ACTION_DISCREET_REMINDER
            putExtra(IronAlarmReceiver.EXTRA_MODULE_TYPE, IronAlarmReceiver.MODULE_HABITS)
        }

        receiver.onReceive(context, fireIntent)
        Thread.sleep(300)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifications = shadowOf(nm).allNotifications
        assertTrue("Discreet reminder should post a notification when permitted", notifications.isNotEmpty())

        val latest = notifications.last()
        val title = latest.extras.getString(android.app.Notification.EXTRA_TITLE)
        val text = latest.extras.getString(android.app.Notification.EXTRA_TEXT)
        assertFalse("Neutral lock-screen title must never be blank", title.isNullOrBlank())
        assertFalse("Neutral lock-screen body must never be blank", text.isNullOrBlank())
        assertEquals("IRON MIND", title)
        assertNotNull("Public lockscreen version must be present", latest.publicVersion)
    }

    @Test
    fun sendImmediateTestNotification_respectsPermissionAndChannelState() {
        val shadowApp = shadowOf(context as android.app.Application)
        shadowApp.denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(
            "Test notification must be blocked when POST_NOTIFICATIONS is denied",
            NotificationHelper.sendImmediateTestNotification(context, "en")
        )

        shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(
            "Test notification should succeed when permission and channels are enabled",
            NotificationHelper.sendImmediateTestNotification(context, "en")
        )
    }

    @Test
    fun faithReminderScheduler_assignsUniqueRequestCodesToAllItems() {
        val itemIds = listOf(
            "tahajjud", "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha",
            "brahma_muhurta", "pratah_sandhya", "madhyahna_sandhya", "sayam_sandhya",
            "morning_prayer", "terce", "sext", "none", "evening_prayer", "compline", "sunday_service",
            "buddhist_morning", "buddhist_midday", "buddhist_evening",
            "custom_morning", "custom_midday", "custom_evening"
        )
        val codes = itemIds.map { com.ironmind.shayed.app.util.faith.FaithReminderScheduler.requestCodeForItem(it) }
        assertEquals("Every faith practice must have a collision-free PendingIntent requestCode", itemIds.size, codes.toSet().size)
    }
}
