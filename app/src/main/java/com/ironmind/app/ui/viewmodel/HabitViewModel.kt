package com.ironmind.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.app.data.local.entity.*
import com.ironmind.app.data.repository.HabitRepository
import com.ironmind.app.domain.HabitStreakCalculator
import com.ironmind.app.domain.StreakResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class HabitTab {
    TODAY,
    THIS_WEEK,
    THIS_MONTH
}

data class HabitItemUiModel(
    val habit: HabitEntity,
    val isDoneToday: Boolean,
    val streakResult: StreakResult,
    val recentDoneDates: List<LocalDate>
)

data class HabitTrackerUiState(
    val selectedTab: HabitTab = HabitTab.TODAY,
    val habits: List<HabitItemUiModel> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@HiltViewModel
class HabitViewModel @Inject constructor(
    private val habitRepository: HabitRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HabitTrackerUiState())
    val uiState: StateFlow<HabitTrackerUiState> = _uiState.asStateFlow()

    init {
        loadHabits()
    }

    private fun loadHabits() {
        val today = LocalDate.now()

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            habitRepository.getActiveHabits()
                .catch { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
                .collect { habitsList ->
                    if (habitsList.isEmpty()) {
                        // Seed default foundation habits on first run if empty
                        seedDefaultHabitsIfEmpty()
                    }

                    // Build UI models for each habit
                    val uiModels = habitsList.map { habit ->
                        val logs = habitRepository.getLogsForHabit(habit.id).first()
                        val isDoneToday = logs.any { it.date == today && it.status == HabitLogStatus.DONE }
                        val streak = HabitStreakCalculator.calculate(habit, logs, today)
                        val recentDone = logs.filter { it.status == HabitLogStatus.DONE }.map { it.date }

                        HabitItemUiModel(
                            habit = habit,
                            isDoneToday = isDoneToday,
                            streakResult = streak,
                            recentDoneDates = recentDone
                        )
                    }

                    _uiState.update {
                        it.copy(
                            habits = uiModels,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    private suspend fun seedDefaultHabitsIfEmpty() {
        val defaults = listOf(
            HabitEntity(name = "Morning Mindfulness", icon = "lotus", type = HabitType.GOOD, graceDaysAllowed = 1),
            HabitEntity(name = "Cold Shower / Willpower", icon = "water", type = HabitType.GOOD, graceDaysAllowed = 1),
            HabitEntity(name = "Read 10 Pages", icon = "book", type = HabitType.GOOD, graceDaysAllowed = 0),
            HabitEntity(name = "Deep Focus (No Distractions)", icon = "brain", type = HabitType.GOOD, graceDaysAllowed = 1)
        )
        defaults.forEach { habitRepository.createHabit(it) }
    }

    fun selectTab(tab: HabitTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleHabitToday(habitId: Long) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val logs = habitRepository.getLogsForHabit(habitId).first()
            val existing = logs.find { it.date == today }

            if (existing != null) {
                if (existing.status == HabitLogStatus.DONE) {
                    habitRepository.logHabit(existing.copy(status = HabitLogStatus.MISSED))
                } else {
                    habitRepository.logHabit(existing.copy(status = HabitLogStatus.DONE))
                }
            } else {
                habitRepository.logHabit(
                    HabitLogEntity(habitId = habitId, date = today, status = HabitLogStatus.DONE)
                )
            }
            loadHabits()
        }
    }

    fun addHabit(
        name: String,
        icon: String,
        type: HabitType,
        scheduleType: ScheduleType,
        weekdaysMask: Int,
        graceDays: Int,
        reminderTime: String?
    ) {
        viewModelScope.launch {
            val habit = HabitEntity(
                name = name,
                icon = icon,
                type = type,
                scheduleType = scheduleType,
                weekdaysMask = weekdaysMask,
                graceDaysAllowed = graceDays,
                reminderTime = reminderTime
            )
            habitRepository.createHabit(habit)
            loadHabits()
        }
    }

    fun updateHabit(habit: HabitEntity) {
        viewModelScope.launch {
            habitRepository.updateHabit(habit)
            loadHabits()
        }
    }

    fun archiveHabit(habitId: Long) {
        viewModelScope.launch {
            habitRepository.archiveHabit(habitId, true)
            loadHabits()
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habit)
            loadHabits()
        }
    }
}
