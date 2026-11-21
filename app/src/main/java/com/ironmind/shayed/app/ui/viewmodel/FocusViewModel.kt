package com.ironmind.shayed.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.entity.FocusSessionEntity
import com.ironmind.shayed.app.data.repository.FocusRepository
import com.ironmind.shayed.app.service.FocusTimerService
import com.ironmind.shayed.app.service.reminder.IronReminderManager
import com.ironmind.shayed.app.service.reminder.IronReminderPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FocusPreset(val displayName: String, val focusMinutes: Int, val breakMinutes: Int) {
    POMODORO_25_5("25 / 5", 25, 5),
    POMODORO_50_10("50 / 10", 50, 10),
    CUSTOM("Custom", 45, 15)
}

data class CompletedSessionSummary(
    val category: String,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val rating: Int = 5,
    val completedAt: Long = System.currentTimeMillis()
)

data class FocusUiState(
    val selectedPreset: FocusPreset = FocusPreset.POMODORO_25_5,
    val customFocusMinutes: Int = 45,
    val customBreakMinutes: Int = 15,
    val selectedCategory: String = "Deep Work",
    val availableCategories: List<String> = listOf("Deep Work", "Study", "Work", "Reading", "Code"),
    val timerMode: FocusTimerService.TimerMode = FocusTimerService.TimerMode.FOCUS,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val weeklyMinutes: Int = 0,
    val weeklyTargetMinutes: Int = 600, // 10 Hours default target
    val totalFocusHours: Float = 0f,
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val completedSummary: CompletedSessionSummary? = null,
    val showRatingDialog: Boolean = false,
    val showReminderSettings: Boolean = false,
    val quote: String = "The successful warrior is the average man, with laser-like focus."
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    application: Application,
    private val focusRepository: FocusRepository,
    private val reminderPreferences: IronReminderPreferences,
    private val reminderManager: IronReminderManager
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    private val quotes = listOf(
        "The successful warrior is the average man, with laser-like focus.",
        "Focus is saying no to the hundred other good ideas.",
        "Concentration is the secret of strength in politics, in war, in trade, in all management of human affairs.",
        "Where attention goes, neural energy flows and character grows.",
        "He who conquers himself is the mightiest warrior."
    )

    init {
        // Collect DB stats
        viewModelScope.launch {
            focusRepository.getWeeklyFocusMinutes().collect { weeklyMin ->
                _uiState.update { it.copy(weeklyMinutes = weeklyMin) }
            }
        }

        viewModelScope.launch {
            focusRepository.getTotalFocusHours().collect { hours ->
                _uiState.update { it.copy(totalFocusHours = hours) }
            }
        }

        viewModelScope.launch {
            focusRepository.getRecentSessions(10).collect { sessions ->
                _uiState.update { it.copy(recentSessions = sessions) }
            }
        }

        // Collect Service state
        viewModelScope.launch {
            FocusTimerService.timerStateFlow.collect { serviceSnapshot ->
                val wasRunningOrPaused = _uiState.value.isRunning || _uiState.value.isPaused
                val justCompleted = serviceSnapshot.state == FocusTimerService.ServiceState.COMPLETED && wasRunningOrPaused

                _uiState.update { current ->
                    current.copy(
                        isRunning = serviceSnapshot.isRunning,
                        isPaused = serviceSnapshot.state == FocusTimerService.ServiceState.PAUSED,
                        timerMode = serviceSnapshot.mode,
                        remainingSeconds = serviceSnapshot.remainingSeconds,
                        totalSeconds = serviceSnapshot.totalSeconds,
                        selectedCategory = if (serviceSnapshot.isRunning || serviceSnapshot.state == FocusTimerService.ServiceState.PAUSED) {
                            serviceSnapshot.category
                        } else current.selectedCategory
                    )
                }

                if (justCompleted && serviceSnapshot.mode == FocusTimerService.TimerMode.FOCUS) {
                    val actualMins = serviceSnapshot.totalSeconds / 60
                    _uiState.update {
                        it.copy(
                            completedSummary = CompletedSessionSummary(
                                category = serviceSnapshot.category,
                                plannedMinutes = actualMins,
                                actualMinutes = actualMins
                            ),
                            showRatingDialog = true
                        )
                    }
                }
            }
        }

        // Cycle quotes
        _uiState.update { it.copy(quote = quotes.random()) }
    }

    fun selectPreset(preset: FocusPreset) {
        if (_uiState.value.isRunning || _uiState.value.isPaused) return

        val durationMins = when (preset) {
            FocusPreset.POMODORO_25_5 -> 25
            FocusPreset.POMODORO_50_10 -> 50
            FocusPreset.CUSTOM -> _uiState.value.customFocusMinutes
        }

        _uiState.update {
            it.copy(
                selectedPreset = preset,
                timerMode = FocusTimerService.TimerMode.FOCUS,
                totalSeconds = durationMins * 60,
                remainingSeconds = durationMins * 60
            )
        }
    }

    fun setCustomDurations(focusMins: Int, breakMins: Int) {
        _uiState.update {
            it.copy(
                customFocusMinutes = focusMins,
                customBreakMinutes = breakMins,
                selectedPreset = FocusPreset.CUSTOM,
                totalSeconds = focusMins * 60,
                remainingSeconds = focusMins * 60
            )
        }
    }

    fun selectCategory(category: String) {
        if (_uiState.value.isRunning || _uiState.value.isPaused) return
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun startTimer() {
        val state = _uiState.value
        val durationSec = when (state.selectedPreset) {
            FocusPreset.POMODORO_25_5 -> 25 * 60
            FocusPreset.POMODORO_50_10 -> 50 * 60
            FocusPreset.CUSTOM -> state.customFocusMinutes * 60
        }

        FocusTimerService.startFocusTimer(
            context = getApplication(),
            category = state.selectedCategory,
            durationSeconds = durationSec
        )
    }

    fun startBreak() {
        val state = _uiState.value
        val breakSec = when (state.selectedPreset) {
            FocusPreset.POMODORO_25_5 -> 5 * 60
            FocusPreset.POMODORO_50_10 -> 10 * 60
            FocusPreset.CUSTOM -> state.customBreakMinutes * 60
        }

        FocusTimerService.startBreakTimer(
            context = getApplication(),
            durationSeconds = breakSec
        )
    }

    fun pauseTimer() {
        FocusTimerService.pauseTimer(getApplication())
    }

    fun resumeTimer() {
        FocusTimerService.resumeTimer(getApplication())
    }

    fun stopTimer() {
        FocusTimerService.stopTimer(getApplication())
        val initialMins = when (_uiState.value.selectedPreset) {
            FocusPreset.POMODORO_25_5 -> 25
            FocusPreset.POMODORO_50_10 -> 50
            FocusPreset.CUSTOM -> _uiState.value.customFocusMinutes
        }
        _uiState.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                remainingSeconds = initialMins * 60,
                totalSeconds = initialMins * 60
            )
        }
    }

    fun saveCompletedSession(rating: Int) {
        val summary = _uiState.value.completedSummary ?: return
        viewModelScope.launch {
            focusRepository.saveSession(
                category = summary.category,
                plannedMinutes = summary.plannedMinutes,
                actualMinutes = summary.actualMinutes,
                selfRating = rating,
                completed = true
            )
            _uiState.update {
                it.copy(
                    completedSummary = summary.copy(rating = rating),
                    showRatingDialog = false
                )
            }
        }
    }

    fun dismissSummary() {
        _uiState.update {
            it.copy(
                completedSummary = null,
                showRatingDialog = false
            )
        }
        selectPreset(_uiState.value.selectedPreset)
    }

    fun toggleReminderSettings(show: Boolean) {
        _uiState.update { it.copy(showReminderSettings = show) }
    }

    // Reminders settings actions
    fun getReminderPreferences(): IronReminderPreferences = reminderPreferences
    fun rescheduleReminders() {
        reminderManager.scheduleAllActiveReminders()
    }
}
