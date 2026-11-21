package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.dao.FocusSessionDao
import com.ironmind.shayed.app.data.local.dao.SelfControlDao
import com.ironmind.shayed.app.data.local.dao.UserStatsDao
import com.ironmind.shayed.app.data.local.entity.DailyAffirmationEntity
import com.ironmind.shayed.app.data.local.entity.FocusSessionEntity
import com.ironmind.shayed.app.data.local.entity.HabitEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogStatus
import com.ironmind.shayed.app.data.local.entity.SelfControlCommitmentEntity
import com.ironmind.shayed.app.data.local.entity.UserStatsEntity
import com.ironmind.shayed.app.data.repository.DailyAffirmationRepository
import com.ironmind.shayed.app.data.repository.HabitRepository
import com.ironmind.shayed.app.util.XpRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore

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

data class DailyConsistencyPoint(
    val date: LocalDate,
    val completionRatio: Float,
    val habitsDone: Int,
    val habitsTotal: Int,
    val focusMinutes: Int,
    val focusTargetMinutes: Int,
    val isSelfControlClean: Boolean,
    val isGoalMet: Boolean
)

data class SevenDayConsistencySummary(
    val points: List<DailyConsistencyPoint>,
    val streakDays: Int,
    val averagePercent: Int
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
    val lastSevenDaysConsistency: List<DailyConsistencyPoint> = emptyList(),
    val weeklyConsistencyStreakDays: Int = 0,
    val weeklyAveragePercent: Int = 0,
    val currentLevel: Int = 1,
    val totalXp: Int = 0,
    val featuredAffirmation: DailyAffirmationEntity? = null,
    val isLoading: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val focusSessionDao: FocusSessionDao,
    private val selfControlDao: SelfControlDao,
    private val userStatsDao: UserStatsDao,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val dailyAffirmationRepository: DailyAffirmationRepository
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
        val rollingStart = today.minusDays(6)

        viewModelScope.launch {
            val datesFlow = combine(_selectedDate, _weekStartDate) { sel, week -> Pair(sel, week) }

            combine(
                datesFlow,
                habitRepository.getActiveHabits(),
                userStatsDao.getUserStats(),
                focusSessionDao.getAllSessions(),
                selfControlDao.getActiveCommitment()
            ) { dates, habits, stats, focusSessions, commitment ->
                val (selDate, weekStart) = dates
                HomeCombinedData(selDate, weekStart, habits, stats, focusSessions, commitment)
            }.flatMapLatest { data ->
                val weekEnd = data.weekStart.plusDays(6)
                combine(
                    habitRepository.getLogsForDate(data.selectedDate),
                    habitRepository.getLogsForDateRange(data.weekStart, weekEnd),
                    habitRepository.getLogsForDateRange(rollingStart, today),
                    dailyAffirmationRepository.getDailyFeaturedAffirmation(today)
                ) { selectedDayLogs, weekLogs, rollingSevenDayLogs, featuredAffirmation ->
                    buildHomeUiState(
                        today = today,
                        selectedDate = data.selectedDate,
                        weekStartDate = data.weekStart,
                        habits = data.habits,
                        selectedDayLogs = selectedDayLogs,
                        weekLogs = weekLogs,
                        rollingSevenDayLogs = rollingSevenDayLogs,
                        stats = data.stats,
                        focusSessions = data.focusSessions,
                        activeCommitment = data.commitment,
                        featuredAffirmation = featuredAffirmation
                    )
                }
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    private fun buildHomeUiState(
        today: LocalDate,
        selectedDate: LocalDate,
        weekStartDate: LocalDate,
        habits: List<HabitEntity>,
        selectedDayLogs: List<HabitLogEntity>,
        weekLogs: List<HabitLogEntity>,
        rollingSevenDayLogs: List<HabitLogEntity>,
        stats: UserStatsEntity?,
        focusSessions: List<FocusSessionEntity>,
        activeCommitment: SelfControlCommitmentEntity?,
        featuredAffirmation: DailyAffirmationEntity?
    ): HomeUiState {
        val totalHabits = habits.size
        val todayFocusMinutes = focusSessions
            .filter { it.completed && it.startedAt.toLocalDate() == today }
            .sumOf { it.actualMinutes }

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
        val focusTarget = DEFAULT_FOCUS_TARGET_MINUTES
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

        val consistencySummary = calculateSevenDayConsistency(
            today = today,
            habits = habits,
            rollingHabitLogs = rollingSevenDayLogs,
            focusSessions = focusSessions,
            activeCommitment = activeCommitment
        )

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
            lastSevenDaysConsistency = consistencySummary.points,
            weeklyConsistencyStreakDays = consistencySummary.streakDays,
            weeklyAveragePercent = consistencySummary.averagePercent,
            currentLevel = level,
            totalXp = xp,
            featuredAffirmation = featuredAffirmation,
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
        val stats: UserStatsEntity?,
        val focusSessions: List<FocusSessionEntity>,
        val commitment: SelfControlCommitmentEntity?
    )

    companion object {
        const val DEFAULT_FOCUS_TARGET_MINUTES = 60

        fun calculateSevenDayConsistency(
            today: LocalDate,
            habits: List<HabitEntity>,
            rollingHabitLogs: List<HabitLogEntity>,
            focusSessions: List<FocusSessionEntity>,
            activeCommitment: SelfControlCommitmentEntity?,
            focusTargetMinutes: Int = DEFAULT_FOCUS_TARGET_MINUTES
        ): SevenDayConsistencySummary {
            val totalHabits = habits.size
            val activeHabitIds = habits.map { it.id }.toSet()
            val commitmentStartDate = activeCommitment?.startDate?.toLocalDate()

            val points = (6 downTo 0).map { daysAgo ->
                val date = today.minusDays(daysAgo.toLong())
                val habitsDone = rollingHabitLogs
                    .asSequence()
                    .filter {
                        it.date == date &&
                            it.status == HabitLogStatus.DONE &&
                            (activeHabitIds.isEmpty() || it.habitId in activeHabitIds)
                    }
                    .map { it.habitId }
                    .distinct()
                    .count()
                    .let { count -> if (totalHabits > 0) count.coerceAtMost(totalHabits) else count }

                val focusMinutes = focusSessions
                    .asSequence()
                    .filter { it.completed && it.startedAt.toLocalDate() == date }
                    .sumOf { it.actualMinutes }

                val isSelfControlClean = commitmentStartDate != null &&
                    !date.isBefore(commitmentStartDate) &&
                    !date.isAfter(today)

                val habitRatio = if (totalHabits > 0) {
                    (habitsDone.toFloat() / totalHabits.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val focusRatio = if (focusTargetMinutes > 0) {
                    (focusMinutes.toFloat() / focusTargetMinutes.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val selfControlRatio = if (isSelfControlClean) 1f else 0f

                val habitWeight = if (totalHabits > 0) 0.5f else 0f
                val focusWeight = if (focusMinutes > 0) 0.3f else 0f
                val selfControlWeight = if (isSelfControlClean) 0.2f else 0f
                val totalWeight = habitWeight + focusWeight + selfControlWeight

                val completionRatio = if (totalWeight > 0f) {
                    (((habitRatio * habitWeight) + (focusRatio * focusWeight) + (selfControlRatio * selfControlWeight)) / totalWeight)
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }

                val isGoalMet = completionRatio >= 0.5f || (totalHabits > 0 && habitsDone >= totalHabits)

                DailyConsistencyPoint(
                    date = date,
                    completionRatio = completionRatio,
                    habitsDone = habitsDone,
                    habitsTotal = totalHabits,
                    focusMinutes = focusMinutes,
                    focusTargetMinutes = focusTargetMinutes,
                    isSelfControlClean = isSelfControlClean,
                    isGoalMet = isGoalMet
                )
            }

            // Consecutive streak ending today, or preserved through yesterday if today is still in progress
            val startIndex = when {
                points.isEmpty() -> -1
                points.last().isGoalMet -> points.lastIndex
                else -> points.lastIndex - 1
            }
            var streak = 0
            for (idx in startIndex downTo 0) {
                if (points[idx].isGoalMet) {
                    streak++
                } else {
                    break
                }
            }

            val averagePercent = if (points.isNotEmpty()) {
                (points.sumOf { (it.completionRatio * 100f).toDouble() } / points.size).toInt().coerceIn(0, 100)
            } else {
                0
            }

            return SevenDayConsistencySummary(
                points = points,
                streakDays = streak,
                averagePercent = averagePercent
            )
        }
    }
}
