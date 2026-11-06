package com.ironmind.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.app.data.local.dao.FocusSessionDao
import com.ironmind.app.data.local.dao.SelfControlDao
import com.ironmind.app.data.local.dao.UserStatsDao
import com.ironmind.app.data.repository.HabitRepository
import com.ironmind.app.util.XpRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

import com.ironmind.app.data.local.datastore.UserPreferencesDataStore

data class HomeUiState(
    val habitsTotal: Int = 0,
    val habitsCompleted: Int = 0,
    val focusMinutesDone: Int = 45,
    val focusMinutesTarget: Int = 60,
    val isSelfControlCleanToday: Boolean = true,
    val todayProgressPercent: Float = 0f,
    val currentLevel: Int = 6,
    val totalXp: Int = 850,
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

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadTodayDashboard()
    }

    private fun loadTodayDashboard() {
        val today = LocalDate.now()

        viewModelScope.launch {
            combine(
                habitRepository.getActiveHabits(),
                habitRepository.getLogsForDate(today),
                userStatsDao.getUserStats()
            ) { habits, logs, stats ->
                val total = habits.size
                val completed = logs.count { it.status.name == "DONE" }
                val habitRatio = if (total > 0) completed.toFloat() / total.toFloat() else 0f

                // Focus ratio
                val focusRatio = 45f / 60f
                val selfControlRatio = 1f // clean today

                val overallPercent = ((habitRatio * 0.5f) + (focusRatio * 0.3f) + (selfControlRatio * 0.2f)) * 100f
                val xp = stats?.xp ?: 850
                val level = stats?.level ?: XpRules.calculateLevel(xp)

                HomeUiState(
                    habitsTotal = total,
                    habitsCompleted = completed,
                    focusMinutesDone = 45,
                    focusMinutesTarget = 60,
                    isSelfControlCleanToday = true,
                    todayProgressPercent = overallPercent.coerceIn(0f, 100f),
                    currentLevel = level,
                    totalXp = xp,
                    isLoading = false
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}
