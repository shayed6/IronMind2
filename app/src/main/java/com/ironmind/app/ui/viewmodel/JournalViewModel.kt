package com.ironmind.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.app.data.local.entity.JournalEntryEntity
import com.ironmind.app.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class JournalTab {
    DAILY,
    PROMPTS,
    WEEKLY
}

data class JournalUiState(
    val selectedTab: JournalTab = JournalTab.DAILY,
    val selectedDate: LocalDate = LocalDate.now(),
    val mood: String = "Steady",
    val moodRating: Int = 3,
    val journalText: String = "",
    val gratitudeText: String = "",
    val affirmationText: String = "I am disciplined, resilient, and in full command of my mind.",
    val currentPromptIndex: Int = 0,
    val promptQuestions: List<String> = listOf(
        "What was your single most disciplined choice today?",
        "Where did you feel internal resistance, and how did you conquer it?",
        "What uncomfortable truth did you face with honesty today?",
        "How did your actions today serve the person you aim to become?"
    ),
    val promptAnswer: String = "",
    val weeklyWentWell: String = "",
    val weeklyHard: String = "",
    val weeklyNextStep: String = "",
    val pastEntries: List<JournalEntryEntity> = emptyList(),
    val isSavedSuccess: Boolean = false
) {
    val currentPromptQuestion: String
        get() = promptQuestions.getOrElse(currentPromptIndex) { promptQuestions[0] }
}

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalUiState())
    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    init {
        loadEntries()
    }

    private fun loadEntries() {
        viewModelScope.launch {
            journalRepository.getAllEntries().collect { entries ->
                val today = LocalDate.now()
                val todayEntry = entries.find { it.date == today }
                _uiState.update { current ->
                    current.copy(
                        pastEntries = entries,
                        journalText = todayEntry?.text ?: current.journalText,
                        mood = todayEntry?.mood ?: current.mood,
                        moodRating = todayEntry?.moodRating ?: current.moodRating,
                        gratitudeText = todayEntry?.gratitude ?: current.gratitudeText,
                        affirmationText = if (!todayEntry?.affirmation.isNullOrBlank()) todayEntry!!.affirmation else current.affirmationText,
                        promptAnswer = todayEntry?.guidedPromptAnswer ?: current.promptAnswer,
                        weeklyWentWell = todayEntry?.weeklyWentWell ?: current.weeklyWentWell,
                        weeklyHard = todayEntry?.weeklyHard ?: current.weeklyHard,
                        weeklyNextStep = todayEntry?.weeklyNextStep ?: current.weeklyNextStep
                    )
                }
            }
        }
    }

    fun selectTab(tab: JournalTab) {
        _uiState.update { it.copy(selectedTab = tab, isSavedSuccess = false) }
    }

    fun setMood(mood: String, rating: Int) {
        _uiState.update { it.copy(mood = mood, moodRating = rating) }
    }

    fun updateJournalText(text: String) {
        _uiState.update { it.copy(journalText = text) }
    }

    fun updateGratitudeText(text: String) {
        _uiState.update { it.copy(gratitudeText = text) }
    }

    fun updateAffirmationText(text: String) {
        _uiState.update { it.copy(affirmationText = text) }
    }

    fun nextPrompt() {
        _uiState.update { current ->
            val nextIdx = (current.currentPromptIndex + 1) % current.promptQuestions.size
            current.copy(currentPromptIndex = nextIdx)
        }
    }

    fun updatePromptAnswer(answer: String) {
        _uiState.update { it.copy(promptAnswer = answer) }
    }

    fun updateWeeklyWentWell(text: String) {
        _uiState.update { it.copy(weeklyWentWell = text) }
    }

    fun updateWeeklyHard(text: String) {
        _uiState.update { it.copy(weeklyHard = text) }
    }

    fun updateWeeklyNextStep(text: String) {
        _uiState.update { it.copy(weeklyNextStep = text) }
    }

    fun saveDailyEntry() {
        val state = _uiState.value
        viewModelScope.launch {
            journalRepository.saveDailyEntry(
                date = state.selectedDate,
                text = state.journalText,
                mood = state.mood,
                moodRating = state.moodRating,
                gratitude = state.gratitudeText,
                affirmation = state.affirmationText,
                guidedPromptQuestion = state.currentPromptQuestion,
                guidedPromptAnswer = state.promptAnswer
            )
            _uiState.update { it.copy(isSavedSuccess = true) }
        }
    }

    fun saveWeeklyReview() {
        val state = _uiState.value
        viewModelScope.launch {
            journalRepository.saveWeeklyReview(
                date = state.selectedDate,
                wentWell = state.weeklyWentWell,
                hard = state.weeklyHard,
                nextStep = state.weeklyNextStep
            )
            _uiState.update { it.copy(isSavedSuccess = true) }
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            journalRepository.deleteEntry(id)
        }
    }
}
