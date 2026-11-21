package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.entity.*
import com.ironmind.shayed.app.data.repository.RoutineRepository
import com.ironmind.shayed.app.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class RoutineSummary(
    val morningTotal: Int = 0,
    val morningDone: Int = 0,
    val afternoonTotal: Int = 0,
    val afternoonDone: Int = 0,
    val nightTotal: Int = 0,
    val nightDone: Int = 0,
    val tasksTotal: Int = 0,
    val tasksDone: Int = 0,
    val overallPercent: Int = 0
)

data class RoutinePlannerUiState(
    val selectedPreset: RoutinePreset = RoutinePreset.WORKDAY,
    val templates: List<RoutineTemplateEntity> = emptyList(),
    val itemsByPeriod: Map<RoutinePeriod, List<RoutineItemEntity>> = emptyMap(),
    val tasks: List<TaskEntity> = emptyList(),
    val summary: RoutineSummary = RoutineSummary(),
    val isLoading: Boolean = false
)

@HiltViewModel
class RoutinePlannerViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val _selectedPreset = MutableStateFlow(RoutinePreset.WORKDAY)
    val selectedPreset = _selectedPreset.asStateFlow()

    val uiState: StateFlow<RoutinePlannerUiState> = combine(
        _selectedPreset,
        routineRepository.getAllRoutineItems(),
        taskRepository.getAllTasks()
    ) { preset, allItems, allTasks ->
        // Ensure default templates & seed items exist
        routineRepository.ensureDefaultTemplates()

        val templatesForPreset = routineRepository.getTemplatesForPreset(preset).first()
        val templateIdMap = templatesForPreset.associateBy { it.id }

        // Filter items that belong to the active preset templates
        val filteredItems = allItems.filter { templateIdMap.containsKey(it.templateId) }

        val itemsByPeriod = RoutinePeriod.values().associateWith { period ->
            val targetTemplate = templatesForPreset.find { it.period == period }
            if (targetTemplate != null) {
                filteredItems.filter { it.templateId == targetTemplate.id }
            } else {
                emptyList()
            }
        }

        val morningItems = itemsByPeriod[RoutinePeriod.MORNING] ?: emptyList()
        val afternoonItems = itemsByPeriod[RoutinePeriod.AFTERNOON] ?: emptyList()
        val nightItems = itemsByPeriod[RoutinePeriod.NIGHT] ?: emptyList()

        val morningDone = morningItems.count { it.doneToday }
        val afternoonDone = afternoonItems.count { it.doneToday }
        val nightDone = nightItems.count { it.doneToday }

        val tasksDone = allTasks.count { it.done }

        val totalRoutines = morningItems.size + afternoonItems.size + nightItems.size
        val totalRoutinesDone = morningDone + afternoonDone + nightDone

        val overallPercent = if (totalRoutines > 0) {
            ((totalRoutinesDone.toFloat() / totalRoutines.toFloat()) * 100).toInt()
        } else 0

        val summary = RoutineSummary(
            morningTotal = morningItems.size,
            morningDone = morningDone,
            afternoonTotal = afternoonItems.size,
            afternoonDone = afternoonDone,
            nightTotal = nightItems.size,
            nightDone = nightDone,
            tasksTotal = allTasks.size,
            tasksDone = tasksDone,
            overallPercent = overallPercent
        )

        RoutinePlannerUiState(
            selectedPreset = preset,
            templates = templatesForPreset,
            itemsByPeriod = itemsByPeriod,
            tasks = allTasks,
            summary = summary,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RoutinePlannerUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            routineRepository.ensureDefaultTemplates()
        }
    }

    fun selectPreset(preset: RoutinePreset) {
        _selectedPreset.value = preset
    }

    fun toggleRoutineItem(id: Long, done: Boolean) {
        viewModelScope.launch {
            routineRepository.setItemDoneToday(id, done)
        }
    }

    fun addRoutineItem(period: RoutinePeriod, title: String, durationMinutes: Int?) {
        viewModelScope.launch {
            val template = uiState.value.templates.find { it.period == period } ?: return@launch
            val currentItems = uiState.value.itemsByPeriod[period] ?: emptyList()
            val nextOrder = currentItems.size
            routineRepository.upsertRoutineItem(
                RoutineItemEntity(
                    templateId = template.id,
                    title = title,
                    orderIndex = nextOrder,
                    durationMinutes = durationMinutes
                )
            )
        }
    }

    fun deleteRoutineItem(item: RoutineItemEntity) {
        viewModelScope.launch {
            routineRepository.deleteRoutineItem(item)
        }
    }

    fun toggleTaskDone(id: Long, done: Boolean) {
        viewModelScope.launch {
            taskRepository.setTaskDone(id, done)
        }
    }

    fun addTask(title: String, priority: TaskPriority, dueDate: LocalDate?, recurring: Boolean, goalId: Long? = null) {
        viewModelScope.launch {
            taskRepository.upsertTask(
                TaskEntity(
                    title = title,
                    priority = priority,
                    dueDate = dueDate,
                    recurring = recurring,
                    goalId = goalId
                )
            )
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    fun resetDailyChecklist() {
        viewModelScope.launch {
            routineRepository.resetDoneToday()
        }
    }
}
