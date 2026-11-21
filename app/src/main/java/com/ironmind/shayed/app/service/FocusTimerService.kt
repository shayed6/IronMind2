package com.ironmind.shayed.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.ironmind.shayed.app.MainActivity
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Robust, process-death resilient Foreground Service for the Focus Timer.
 * 
 * CRITICAL ARCHITECTURAL DECISIONS:
 * 1. Wall-Clock Arithmetic: Remaining duration is ALWAYS computed from
 *    `targetEndTimeMs - System.currentTimeMillis()`. Never depends on tick counters.
 * 2. Process Death Resilience: State and timestamps are persistently mirrored in
 *    SharedPreferences. If Android kills the service under memory pressure,
 *    onStartCommand recalculates the exact remaining time from wall-clock timestamps.
 * 3. Android 14+ Foreground Service Type: Declared as `specialUse` with
 *    `PROPERTY_SPECIAL_USE_FGS_SUBTYPE = "focus_pomodoro_timer"`.
 * 4. Zero Ads: No advertisement hooks or network calls in background or timer view.
 */
class FocusTimerService : Service() {

    enum class TimerMode {
        FOCUS, BREAK
    }

    enum class ServiceState {
        IDLE, RUNNING, PAUSED, COMPLETED
    }

    data class TimerStateSnapshot(
        val state: ServiceState = ServiceState.IDLE,
        val mode: TimerMode = TimerMode.FOCUS,
        val category: String = "Deep Work",
        val remainingSeconds: Int = 25 * 60,
        val totalSeconds: Int = 25 * 60,
        val isRunning: Boolean = false
    )

    companion object {
        const val CHANNEL_ID = "ironmind_focus_timer_channel"
        const val NOTIFICATION_ID = 2001

        const val ACTION_START = "com.ironmind.shayed.app.action.START_TIMER"
        const val ACTION_PAUSE = "com.ironmind.shayed.app.action.PAUSE_TIMER"
        const val ACTION_RESUME = "com.ironmind.shayed.app.action.RESUME_TIMER"
        const val ACTION_STOP = "com.ironmind.shayed.app.action.STOP_TIMER"
        const val ACTION_START_BREAK = "com.ironmind.shayed.app.action.START_BREAK"

        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_MODE = "extra_mode"

        private const val PREFS_NAME = "ironmind_focus_timer_prefs"
        private const val KEY_STATE = "key_state"
        private const val KEY_MODE = "key_mode"
        private const val KEY_CATEGORY = "key_category"
        private const val KEY_TARGET_END_TIME_MS = "key_target_end_time_ms"
        private const val KEY_REMAINING_WHEN_PAUSED_MS = "key_remaining_when_paused_ms"
        private const val KEY_TOTAL_SECONDS = "key_total_seconds"

        // In-process observable state for Compose ViewModels
        private val _timerStateFlow = MutableStateFlow(TimerStateSnapshot())
        val timerStateFlow: StateFlow<TimerStateSnapshot> = _timerStateFlow.asStateFlow()

        fun startFocusTimer(context: Context, category: String, durationSeconds: Int) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CATEGORY, category)
                putExtra(EXTRA_DURATION_SECONDS, durationSeconds)
                putExtra(EXTRA_MODE, TimerMode.FOCUS.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun startBreakTimer(context: Context, durationSeconds: Int) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START_BREAK
                putExtra(EXTRA_DURATION_SECONDS, durationSeconds)
                putExtra(EXTRA_MODE, TimerMode.BREAK.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pauseTimer(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_PAUSE
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }

        fun resumeTimer(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_RESUME
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }

        fun stopTimer(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {}
        }
    }

    private lateinit var prefs: SharedPreferences
    private var internalTicker: CountDownTimer? = null

    private var currentState = ServiceState.IDLE
    private var currentMode = TimerMode.FOCUS
    private var currentCategory = "Deep Work"
    private var targetEndTimeMs: Long = 0L
    private var remainingWhenPausedMs: Long = 0L
    private var totalSessionSeconds: Int = 25 * 60

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        createNotificationChannel()
        restoreStateFromPrefs()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            ACTION_START -> {
                val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "Deep Work"
                val duration = intent.getIntExtra(EXTRA_DURATION_SECONDS, 25 * 60)
                handleStart(category, duration, TimerMode.FOCUS)
            }
            ACTION_START_BREAK -> {
                val duration = intent.getIntExtra(EXTRA_DURATION_SECONDS, 5 * 60)
                handleStart("Break", duration, TimerMode.BREAK)
            }
            ACTION_PAUSE -> {
                handlePause()
            }
            ACTION_RESUME -> {
                handleResume()
            }
            ACTION_STOP -> {
                handleStop()
            }
        }

        return START_STICKY
    }

    private fun handleStart(category: String, durationSeconds: Int, mode: TimerMode) {
        currentCategory = category
        totalSessionSeconds = durationSeconds
        currentMode = mode
        currentState = ServiceState.RUNNING

        val now = System.currentTimeMillis()
        targetEndTimeMs = now + (durationSeconds * 1000L)
        remainingWhenPausedMs = 0L

        saveStateToPrefs()
        startForegroundNotification()
        startWallClockTicker()
    }

    private fun handlePause() {
        if (currentState != ServiceState.RUNNING) return
        internalTicker?.cancel()

        val remainingMs = maxOf(0L, targetEndTimeMs - System.currentTimeMillis())
        remainingWhenPausedMs = remainingMs
        currentState = ServiceState.PAUSED

        saveStateToPrefs()
        updateNotification()
        broadcastState()
    }

    private fun handleResume() {
        if (currentState != ServiceState.PAUSED) return

        val now = System.currentTimeMillis()
        targetEndTimeMs = now + remainingWhenPausedMs
        currentState = ServiceState.RUNNING

        saveStateToPrefs()
        startForegroundNotification()
        startWallClockTicker()
    }

    private fun handleStop() {
        internalTicker?.cancel()
        currentState = ServiceState.IDLE
        clearPrefs()
        broadcastState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startWallClockTicker() {
        internalTicker?.cancel()

        val remainingMs = maxOf(0L, targetEndTimeMs - System.currentTimeMillis())
        if (remainingMs <= 0L) {
            onTimerComplete()
            return
        }

        internalTicker = object : CountDownTimer(remainingMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                // Always compute from wall clock
                val actualRemainingMs = maxOf(0L, targetEndTimeMs - System.currentTimeMillis())
                val remainingSec = (actualRemainingMs / 1000L).toInt()

                broadcastState(remainingSec)
                updateNotification()

                if (actualRemainingMs <= 500L) {
                    cancel()
                    onTimerComplete()
                }
            }

            override fun onFinish() {
                onTimerComplete()
            }
        }.start()
    }

    private fun onTimerComplete() {
        internalTicker?.cancel()
        currentState = ServiceState.COMPLETED
        triggerHapticAndSoundFeedback()

        broadcastState(0)
        showCompletionNotification()
        clearPrefs()

        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun broadcastState(remainingSec: Int? = null) {
        val calcRemaining = remainingSec ?: when (currentState) {
            ServiceState.RUNNING -> maxOf(0, ((targetEndTimeMs - System.currentTimeMillis()) / 1000L).toInt())
            ServiceState.PAUSED -> (remainingWhenPausedMs / 1000L).toInt()
            ServiceState.COMPLETED -> 0
            ServiceState.IDLE -> totalSessionSeconds
        }

        _timerStateFlow.value = TimerStateSnapshot(
            state = currentState,
            mode = currentMode,
            category = currentCategory,
            remainingSeconds = calcRemaining,
            totalSeconds = totalSessionSeconds,
            isRunning = (currentState == ServiceState.RUNNING)
        )
    }

    private fun triggerHapticAndSoundFeedback() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Triple pulse victory vibration: [wait 0ms, buzz 500ms, pause 200ms, buzz 500ms, pause 200ms, buzz 800ms]
                val timings = longArrayOf(0, 500, 200, 500, 200, 800)
                val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 200, 500, 200, 800), -1)
            }
        } catch (_: Exception) {}
    }

    private fun startForegroundNotification() {
        val notification = buildTimerNotification()
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            foregroundType
        )
    }

    private fun updateNotification() {
        if (currentState == ServiceState.RUNNING || currentState == ServiceState.PAUSED) {
            if (!NotificationHelper.hasNotificationPermission(this)) return
            val notification = buildTimerNotification()
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            try {
                manager.notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {}
        }
    }

    private fun showCompletionNotification() {
        if (!NotificationHelper.hasNotificationPermission(this)) return
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (currentMode == TimerMode.FOCUS) {
            "Focus Session Complete!"
        } else {
            "Break Finished!"
        }

        val message = if (currentMode == TimerMode.FOCUS) {
            "Iron character forged through uninterrupted discipline. Time to rate your focus."
        } else {
            "Ready for your next cycle of deep deliberate action."
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {}
    }

    private fun buildTimerNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingOpenApp = PendingIntent.getActivity(
            this, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remainingSec = when (currentState) {
            ServiceState.RUNNING -> maxOf(0, ((targetEndTimeMs - System.currentTimeMillis()) / 1000L).toInt())
            ServiceState.PAUSED -> (remainingWhenPausedMs / 1000L).toInt()
            else -> totalSessionSeconds
        }

        val minutes = remainingSec / 60
        val seconds = remainingSec % 60
        val formattedTime = String.format("%02d:%02d", minutes, seconds)

        val title = if (currentMode == TimerMode.FOCUS) {
            "$currentCategory: $formattedTime"
        } else {
            "Recharge Break: $formattedTime"
        }

        val subtitle = if (currentState == ServiceState.PAUSED) {
            "Paused — Tap to resume"
        } else {
            "Discipline in motion. Screen can be locked safely."
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_logo)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(pendingOpenApp)
            .setOngoing(currentState == ServiceState.RUNNING)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        // Add Play/Pause Action
        if (currentState == ServiceState.RUNNING) {
            val pauseIntent = Intent(this, FocusTimerService::class.java).apply { action = ACTION_PAUSE }
            val pendingPause = PendingIntent.getService(
                this, 1, pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_pause, "Pause", pendingPause)
        } else if (currentState == ServiceState.PAUSED) {
            val resumeIntent = Intent(this, FocusTimerService::class.java).apply { action = ACTION_RESUME }
            val pendingResume = PendingIntent.getService(
                this, 2, resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(android.R.drawable.ic_media_play, "Resume", pendingResume)
        }

        // Add Stop Action
        val stopIntent = Intent(this, FocusTimerService::class.java).apply { action = ACTION_STOP }
        val pendingStop = PendingIntent.getService(
            this, 3, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", pendingStop)

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus & Productivity Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live remaining focus time and session status"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun saveStateToPrefs() {
        prefs.edit()
            .putString(KEY_STATE, currentState.name)
            .putString(KEY_MODE, currentMode.name)
            .putString(KEY_CATEGORY, currentCategory)
            .putLong(KEY_TARGET_END_TIME_MS, targetEndTimeMs)
            .putLong(KEY_REMAINING_WHEN_PAUSED_MS, remainingWhenPausedMs)
            .putInt(KEY_TOTAL_SECONDS, totalSessionSeconds)
            .apply()
    }

    private fun restoreStateFromPrefs() {
        val stateName = prefs.getString(KEY_STATE, null) ?: return
        currentState = try { ServiceState.valueOf(stateName) } catch (_: Exception) { ServiceState.IDLE }
        currentMode = try { TimerMode.valueOf(prefs.getString(KEY_MODE, TimerMode.FOCUS.name)!!) } catch (_: Exception) { TimerMode.FOCUS }
        currentCategory = prefs.getString(KEY_CATEGORY, "Deep Work") ?: "Deep Work"
        targetEndTimeMs = prefs.getLong(KEY_TARGET_END_TIME_MS, 0L)
        remainingWhenPausedMs = prefs.getLong(KEY_REMAINING_WHEN_PAUSED_MS, 0L)
        totalSessionSeconds = prefs.getInt(KEY_TOTAL_SECONDS, 25 * 60)

        if (currentState == ServiceState.RUNNING) {
            val actualRemainingMs = targetEndTimeMs - System.currentTimeMillis()
            if (actualRemainingMs > 0) {
                startForegroundNotification()
                startWallClockTicker()
            } else {
                onTimerComplete()
            }
        } else if (currentState == ServiceState.PAUSED) {
            broadcastState()
        }
    }

    private fun clearPrefs() {
        prefs.edit().clear().apply()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        internalTicker?.cancel()
        super.onDestroy()
    }
}
