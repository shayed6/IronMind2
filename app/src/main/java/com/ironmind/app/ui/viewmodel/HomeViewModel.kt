package com.ironmind.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.app.data.local.dao.FocusSessionDao
import com.ironmind.app.data.local.dao.SelfControlDao
import com.ironmind.app.data.local.dao.UserStatsDao
import com.ironmind.app.data.local.entity.HabitEntity
import com.ironmind.app.data.local.entity.HabitLogEntity
import com.ironmind.app.data.local.entity.HabitLogStatus
import com.ironmind.app.data.repository.HabitRepository
import com.ironmind.app.util.XpRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import javax.inject.Inject

import com.ironmind.app.data.local.datastore.UserPreferencesDataStore

data class DaySummary(
    val date: LocalDate,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isCompleted: Boolean,
    val completedCount: Int,
    val totalCount: Int
)

data class HomeHabitItem(
    val habit: HabitEntity,
    val isDone: Boolean
)

data class HomeUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekStartDate: LocalDate = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)),
    val weekDays: List<DaySummary> = emptyList(),
    val habitsTotal: Int = 0,
    val habitsCompleted: Int = 0,
    val selectedDateHabits: List<HomeHabitItem> = emptyList(),
    val focusMinutesDone: Int = 0,
    val focusMinutesTarget: Int = 60,
    val hasActiveSelfControlCommitment: Boolean = false,
    val isSelfControlCleanToday: Boolean = false,
    val todayProgressPercent: Float = 0f,
    val currentLevel: Int = 1,
    val totalXp: Int = 0,
    val isLoading: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val focusSessionDao: FocusSessionDao,
    private val selfControlDao: SelfControlDao,
    private val userStatsDao: UserStatsDao,
    private val userPreferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    val homeQuickActions: StateFlow<List<String>> = userPreferencesDataStore.homeQuickActions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferencesDataStore.DEFAULT_QUICK_ACTIONS
        )

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _weekStartDate = MutableStateFlow(
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    )
    val weekStartDate: StateFlow<LocalDate> = _weekStartDate.asStateFlow()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeDashboard()
    }

    private fun observeDashboard() {
        val today = LocalDate.now()

        viewModelScope.launch {
            val startOfDayEpochMs = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val datesFlow = combine(_selectedDate, _weekStartDate) { sel, week -> Pair(sel, week) }

            combine(
                datesFlow,
                habitRepository.getActiveHabits(),
                userStatsDao.getUserStats(),
                focusSessionDao.getFocusMinutesSince(startOfDayEpochMs),
                selfControlDao.getActiveCommitment()
            ) { dates, habits, stats, todayFocusMins, commitment ->
                val (selDate, weekStart) = dates
                HomeCombinedData(selDate, weekStart, habits, stats, todayFocusMins, commitment)
            }.flatMapLatest { data ->
                val weekEnd = data.weekStart.plusDays(6)
                combine(
                    habitRepository.getLogsForDate(data.selectedDate),
                    habitRepository.getLogsForDateRange(data.weekStart, weekEnd)
                ) { selectedDayLogs, weekLogs ->
                    buildHomeUiState(
                        selectedDate = data.selectedDate,
                        weekStartDate = data.weekStart,
                        habits = data.habits,
                        selectedDayLogs = selectedDayLogs,
                        weekLogs = weekLogs,
                        stats = data.stats,
                        todayFocusMinutes = data.todayFocusMinutes,
                        activeCommitment = data.commitment
                    )
                }
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun buildHomeUiState(
        selectedDate: LocalDate,
        weekStartDate: LocalDate,
        habits: List<HabitEntity>,
        selectedDayLogs: List<HabitLogEntity>,
        weekLogs: List<HabitLogEntity>,
        stats: com.ironmind.app.data.local.entity.UserStatsEntity?,
        todayFocusMinutes: Int,
        activeCommitment: com.ironmind.app.data.local.entity.SelfControlCommitmentEntity?
    ): HomeUiState {
        val today = LocalDate.now()
        val totalHabits = habits.size

        // Build 7-day week summary (Sun to Sat)
        val weekDays = (0..6).map { offset ->
            val date = weekStartDate.plusDays(offset.toLong())
            val logsForDay = weekLogs.filter { it.date == date && it.status == HabitLogStatus.DONE }
            val doneCount = logsForDay.size
            val isAllDone = totalHabits > 0 && doneCount >= totalHabits
            DaySummary(
                date = date,
                isToday = date == today,
                isFuture = date.isAfter(today),
                isCompleted = isAllDone,
                completedCount = doneCount,
                totalCount = totalHabits
            )
        }

        // Selected day habits
        val selectedHabits = habits.map { habit ->
            val isDone = selectedDayLogs.any { it.habitId == habit.id && it.status == HabitLogStatus.DONE }
            HomeHabitItem(habit = habit, isDone = isDone)
        }

        val completedCount = selectedHabits.count { it.isDone }
        val habitRatio = if (totalHabits > 0) completedCount.toFloat() / totalHabits.toFloat() else 0f

        val isFutureSelected = selectedDate.isAfter(today)
        val focusTarget = 60
        val focusRatio = if (isFutureSelected || focusTarget <= 0) 0f else (todayFocusMinutes.toFloat() / focusTarget.toFloat()).coerceIn(0f, 1f)

        // Self-control: only considered if user has created an active commitment
        val hasCommitment = activeCommitment != null
        val selfControlRatio = if (hasCommitment && !isFutureSelected) 1f else 0f

        // Calculate progress percentage strictly from real data
        val overallPercent = if (isFutureSelected) {
            0f
        } else if (totalHabits == 0 && todayFocusMinutes == 0 && !hasCommitment) {
            0f
        } else {
            val habitWeight = if (totalHabits > 0) 0.5f else 0f
            val focusWeight = if (todayFocusMinutes > 0) 0.3f else 0f
            val selfControlWeight = if (hasCommitment) 0.2f else 0f
            val totalWeight = habitWeight + focusWeight + selfControlWeight

            if (totalWeight > 0f) {
                ((habitRatio * habitWeight) + (focusRatio * focusWeight) + (selfControlRatio * selfControlWeight)) / totalWeight * 100f
            } else {
                0f
            }
        }

        val xp = stats?.xp ?: 0
        val level = stats?.level ?: XpRules.calculateLevel(xp)

        return HomeUiState(
            selectedDate = selectedDate,
            weekStartDate = weekStartDate,
            weekDays = weekDays,
            habitsTotal = totalHabits,
            habitsCompleted = completedCount,
            selectedDateHabits = selectedHabits,
            focusMinutesDone = if (isFutureSelected) 0 else todayFocusMinutes,
            focusMinutesTarget = focusTarget,
            hasActiveSelfControlCommitment = hasCommitment,
            isSelfControlCleanToday = hasCommitment && !isFutureSelected,
            todayProgressPercent = overallPercent.coerceIn(0f, 100f),
            currentLevel = level,
            totalXp = xp,
            isLoading = false
        )
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun previousWeek() {
        val newWeek = _weekStartDate.value.minusWeeks(1)
        _weekStartDate.value = newWeek
        _selectedDate.value = newWeek
    }

    fun nextWeek() {
        val newWeek = _weekStartDate.value.plusWeeks(1)
        _weekStartDate.value = newWeek
        _selectedDate.value = newWeek
    }

    fun toggleHabitOnSelectedDate(habitId: Long) {
        val selDate = _selectedDate.value
        val today = LocalDate.now()
        // Future days are view-only
        if (selDate.isAfter(today)) return

        viewModelScope.launch {
            val logs = habitRepository.getLogsForHabit(habitId).first()
            val existing = logs.find { it.date == selDate }

            if (existing != null) {
                if (existing.status == HabitLogStatus.DONE) {
                    habitRepository.logHabit(existing.copy(status = HabitLogStatus.MISSED))
                } else {
                    habitRepository.logHabit(existing.copy(status = HabitLogStatus.DONE))
                }
            } else {
                habitRepository.logHabit(
                    HabitLogEntity(habitId = habitId, date = selDate, status = HabitLogStatus.DONE)
                )
            }
        }
    }

    private data class HomeCombinedData(
        val selectedDate: LocalDate,
        val weekStart: LocalDate,
        val habits: List<HabitEntity>,
        val stats: com.ironmind.app.data.local.entity.UserStatsEntity?,
        val todayFocusMinutes: Int,
        val commitment: com.ironmind.app.data.local.entity.SelfControlCommitmentEntity?
    )
}
