package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.repository.LearningRepository
import com.ironmind.shayed.app.data.repository.LessonWithProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LearningUiState(
    val allLessons: List<LessonWithProgress> = emptyList(),
    val filteredLessons: List<LessonWithProgress> = emptyList(),
    val selectedCategory: String = "ALL", // ALL, Discipline, Habit formation, Focus, Productivity, Mindset
    val selectedTab: Int = 0, // 0: All, 1: Bookmarks, 2: Completed
    val searchQuery: String = "",
    val selectedLesson: LessonWithProgress? = null,
    val completedCount: Int = 0,
    val totalCount: Int = 20,
    val bookmarkedCount: Int = 0,
    val completionPercentage: Int = 0,
    val justCompletedRewardXp: Int? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class LearningViewModel @Inject constructor(
    private val learningRepository: LearningRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LearningUiState())
    val uiState: StateFlow<LearningUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            learningRepository.getLessonsWithProgress().collect { lessons ->
                val completed = lessons.count { it.completed }
                val bookmarked = lessons.count { it.bookmarked }
                val total = lessons.size.coerceAtLeast(1)
                val percentage = (completed * 100) / total

                // If currently viewing a lesson detail, keep it updated
                val currentSelected = _uiState.value.selectedLesson?.let { sel ->
                    lessons.find { it.lesson.id == sel.lesson.id }
                }

                _uiState.update { current ->
                    val filtered = applyFilter(
                        lessons = lessons,
                        category = current.selectedCategory,
                        tab = current.selectedTab,
                        query = current.searchQuery
                    )
                    current.copy(
                        allLessons = lessons,
                        filteredLessons = filtered,
                        completedCount = completed,
                        totalCount = lessons.size,
                        bookmarkedCount = bookmarked,
                        completionPercentage = percentage,
                        selectedLesson = currentSelected ?: current.selectedLesson
                    )
                }
            }
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { current ->
            val filtered = applyFilter(
                lessons = current.allLessons,
                category = category,
                tab = current.selectedTab,
                query = current.searchQuery
            )
            current.copy(selectedCategory = category, filteredLessons = filtered)
        }
    }

    fun selectTab(tabIndex: Int) {
        _uiState.update { current ->
            val filtered = applyFilter(
                lessons = current.allLessons,
                category = current.selectedCategory,
                tab = tabIndex,
                query = current.searchQuery
            )
            current.copy(selectedTab = tabIndex, filteredLessons = filtered)
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { current ->
            val filtered = applyFilter(
                lessons = current.allLessons,
                category = current.selectedCategory,
                tab = current.selectedTab,
                query = query
            )
            current.copy(searchQuery = query, filteredLessons = filtered)
        }
    }

    fun openLesson(lesson: LessonWithProgress) {
        _uiState.update { it.copy(selectedLesson = lesson) }
    }

    fun closeLessonDetail() {
        _uiState.update { it.copy(selectedLesson = null, justCompletedRewardXp = null) }
    }

    fun toggleBookmark(lessonId: String) {
        viewModelScope.launch {
            learningRepository.toggleBookmark(lessonId)
        }
    }

    fun toggleCompleted(lessonId: String) {
        viewModelScope.launch {
            val newlyCompleted = learningRepository.toggleCompleted(lessonId)
            if (newlyCompleted) {
                _uiState.update { it.copy(justCompletedRewardXp = 25) }
            }
        }
    }

    fun dismissRewardXp() {
        _uiState.update { it.copy(justCompletedRewardXp = null) }
    }

    private fun applyFilter(
        lessons: List<LessonWithProgress>,
        category: String,
        tab: Int,
        query: String
    ): List<LessonWithProgress> {
        return lessons.filter { item ->
            val matchesCategory = if (category == "ALL") true else item.lesson.category.equals(category, ignoreCase = true)
            val matchesTab = when (tab) {
                1 -> item.bookmarked
                2 -> item.completed
                else -> true
            }
            val matchesQuery = if (query.isBlank()) {
                true
            } else {
                val q = query.trim().lowercase()
                item.lesson.titleEn.lowercase().contains(q) ||
                item.lesson.titleBn.lowercase().contains(q) ||
                item.lesson.bodyEn.lowercase().contains(q) ||
                item.lesson.category.lowercase().contains(q)
            }
            matchesCategory && matchesTab && matchesQuery
        }
    }
}
