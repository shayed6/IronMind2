package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.entity.GoalEntity
import com.ironmind.shayed.app.data.local.entity.GoalTimeframe
import com.ironmind.shayed.app.data.local.entity.MilestoneEntity
import com.ironmind.shayed.app.data.repository.GoalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class GoalWithMilestones(
    val goal: GoalEntity,
    val milestones: List<MilestoneEntity>
)

data class GoalsUiState(
    val activeGoals: List<GoalWithMilestones> = emptyList(),
    val archivedGoals: List<GoalEntity> = emptyList(),
    val selectedTimeframeFilter: GoalTimeframe? = null,
    val selectedCategoryFilter: String? = null,
    val categories: List<String> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalRepository: GoalRepository
) : ViewModel() {

    private val _timeframeFilter = MutableStateFlow<GoalTimeframe?>(null)
    private val _categoryFilter = MutableStateFlow<String?>(null)

    val uiState: StateFlow<GoalsUiState> = combine(
        goalRepository.getAllGoals(),
        goalRepository.getAllMilestones(),
        _timeframeFilter,
        _categoryFilter
    ) { allGoals, allMilestones, timeframeFilter, categoryFilter ->
        val milestonesByGoal = allMilestones.groupBy { it.goalId }

        val active = allGoals.filter { !it.completed }
        val archived = allGoals.filter { it.completed }

        val activeWithMilestones = active.map { goal ->
            GoalWithMilestones(
                goal = goal,
                milestones = milestonesByGoal[goal.id] ?: emptyList()
            )
        }

        val filteredActive = activeWithMilestones.filter { item ->
            val matchesTimeframe = timeframeFilter == null || item.goal.timeframe == timeframeFilter
            val matchesCategory = categoryFilter == null || item.goal.category.equals(categoryFilter, ignoreCase = true)
            matchesTimeframe && matchesCategory
        }

        val categories = allGoals.map { it.category }.distinct().filter { it.isNotBlank() }

        GoalsUiState(
            activeGoals = filteredActive,
            archivedGoals = archived,
            selectedTimeframeFilter = timeframeFilter,
            selectedCategoryFilter = categoryFilter,
            categories = categories,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoalsUiState(isLoading = true)
    )

    fun setTimeframeFilter(timeframe: GoalTimeframe?) {
        _timeframeFilter.value = timeframe
    }

    fun setCategoryFilter(category: String?) {
        _categoryFilter.value = category
    }

    fun createGoal(
        title: String,
        category: String,
        timeframe: GoalTimeframe,
        targetDate: LocalDate?,
        milestones: List<String>
    ) {
        viewModelScope.launch {
            val goalId = goalRepository.upsertGoal(
                GoalEntity(
                    title = title,
                    category = category.ifBlank { "Discipline" },
                    timeframe = timeframe,
                    targetDate = targetDate,
                    progress = 0f,
                    completed = false
                )
            )

            milestones.forEachIndexed { index, mTitle ->
                if (mTitle.isNotBlank()) {
                    goalRepository.upsertMilestone(
                        MilestoneEntity(
                            goalId = goalId,
                            title = mTitle.trim(),
                            done = false,
                            orderIndex = index
                        )
                    )
                }
            }
        }
    }

    fun toggleMilestone(goalId: Long, milestoneId: Long, done: Boolean) {
        viewModelScope.launch {
            goalRepository.setMilestoneDone(goalId, milestoneId, done)
        }
    }

    fun addMilestone(goalId: Long, title: String) {
        viewModelScope.launch {
            val current = uiState.value.activeGoals.find { it.goal.id == goalId }?.milestones ?: emptyList()
            goalRepository.upsertMilestone(
                MilestoneEntity(
                    goalId = goalId,
                    title = title.trim(),
                    done = false,
                    orderIndex = current.size
                )
            )
        }
    }

    fun completeGoal(goalId: Long, lessonLearned: String) {
        viewModelScope.launch {
            goalRepository.completeGoalWithLesson(goalId, lessonLearned.trim())
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            goalRepository.deleteGoal(goal)
        }
    }
}
