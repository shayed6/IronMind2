package com.ironmind.app

import android.app.Application
import com.ironmind.app.service.reminder.IronReminderManager
import com.ironmind.app.service.reminder.NotificationHelper
import com.ironmind.app.util.IronAdManager
import com.ironmind.app.util.faith.FaithReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class IronMindApplication : Application() {

    @Inject
    lateinit var ironReminderManager: IronReminderManager

    @Inject
    lateinit var faithReminderScheduler: FaithReminderScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Initialize AdMob RequestConfiguration (Content rating G, sensitive categories blocked)
        IronAdManager.configureRequestConfiguration()

        // Ensure all notification channels exist before any reminder or settings check
        NotificationHelper.ensureChannelsCreated(this)

        // Schedule active daily & faith reminders on startup
        appScope.launch {
            try {
                ironReminderManager.scheduleAllActiveReminders()
                faithReminderScheduler.rescheduleAllActiveFaithReminders()
            } catch (_: Exception) {
                // Safe guard for unit test environments
            }
        }
    }
}
