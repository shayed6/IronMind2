package com.ironmind.shayed.app.ui.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.entity.JournalEntryEntity
import com.ironmind.shayed.app.data.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

enum class JournalTab {
    DAILY,
    PROMPTS,
    WEEKLY
}

enum class JournalMood(
    val storageKey: String,
    val rating: Int,
    @StringRes val labelRes: Int
) {
    STRUGGLING("Struggling", 1, R.string.journal_mood_struggling),
    HEAVY("Heavy", 2, R.string.journal_mood_heavy),
    STEADY("Steady", 3, R.string.journal_mood_steady),
    FOCUSED("Focused", 4, R.string.journal_mood_focused),
    UNSTOPPABLE("Unstoppable", 5, R.string.journal_mood_unstoppable);

    companion object {
        fun fromStored(mood: String, rating: Int): JournalMood {
            return entries.firstOrNull {
                it.storageKey.equals(mood.trim(), ignoreCase = true)
            } ?: entries.firstOrNull { it.rating == rating } ?: STEADY
        }
    }
}

data class JournalUiState(
    val selectedTab: JournalTab = JournalTab.DAILY,
    val selectedDate: LocalDate = LocalDate.now(),
    val mood: String = JournalMood.STEADY.storageKey,
    val moodRating: Int = JournalMood.STEADY.rating,
    val journalText: String = "",
    val gratitudeText: String = "",
    val affirmationText: String = "",
    val currentPromptIndex: Int = 0,
    val promptResIds: List<Int> = listOf(
        R.string.journal_prompt_q1,
        R.string.journal_prompt_q2,
        R.string.journal_prompt_q3,
        R.string.journal_prompt_q4
    ),
    val promptAnswer: String = "",
    val weeklyWentWell: String = "",
    val weeklyHard: String = "",
    val weeklyNextStep: String = "",
    val pastEntries: List<JournalEntryEntity> = emptyList(),
    val isSaving: Boolean = false,
    val isSavedSuccess: Boolean = false,
    @StringRes val statusMessageRes: Int? = null
) {
    val currentPromptQuestionRes: Int
        get() = promptResIds.getOrElse(currentPromptIndex) { promptResIds[0] }
}

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalUiState())
    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    private var hydratedDate: LocalDate? = null

    init {
        loadEntries()
    }

    private fun loadEntries() {
        viewModelScope.launch {
            journalRepository.getAllEntries().collect { entries ->
                _uiState.update { current ->
                    val targetDate = current.selectedDate
                    if (hydratedDate != targetDate) {
                        val entryForDate = entries.find { it.date == targetDate }
                        hydratedDate = targetDate
                        applyEntryToState(current.copy(pastEntries = entries), entryForDate, targetDate)
                    } else {
                        current.copy(pastEntries = entries)
                    }
                }
            }
        }
    }

    private fun applyEntryToState(
        base: JournalUiState,
        entry: JournalEntryEntity?,
        date: LocalDate
    ): JournalUiState {
        return base.copy(
            selectedDate = date,
            mood = entry?.mood ?: JournalMood.STEADY.storageKey,
            moodRating = entry?.moodRating ?: JournalMood.STEADY.rating,
            journalText = entry?.text.orEmpty(),
            gratitudeText = entry?.gratitude.orEmpty(),
            affirmationText = entry?.affirmation.orEmpty(),
            promptAnswer = entry?.guidedPromptAnswer.orEmpty(),
            weeklyWentWell = entry?.weeklyWentWell.orEmpty(),
            weeklyHard = entry?.weeklyHard.orEmpty(),
            weeklyNextStep = entry?.weeklyNextStep.orEmpty()
        )
    }

    fun selectDate(date: LocalDate) {
        val entries = _uiState.value.pastEntries
        val entryForDate = entries.find { it.date == date }
        hydratedDate = date
        _uiState.update { current ->
            applyEntryToState(current, entryForDate, date).copy(
                selectedTab = JournalTab.DAILY,
                isSavedSuccess = false,
                statusMessageRes = null
            )
        }
    }

    fun resetToToday() {
        selectDate(LocalDate.now())
    }

    fun selectTab(tab: JournalTab) {
        _uiState.update { it.copy(selectedTab = tab, isSavedSuccess = false) }
    }

    fun setMood(mood: JournalMood) {
        _uiState.update { it.copy(mood = mood.storageKey, moodRating = mood.rating) }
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
            val nextIdx = (current.currentPromptIndex + 1) % current.promptResIds.size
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

    fun saveDailyEntry(resolvedPromptQuestion: String = "") {
        val state = _uiState.value
        val hasDailyContent = state.journalText.isNotBlank() ||
            state.gratitudeText.isNotBlank() ||
            state.affirmationText.isNotBlank() ||
            state.promptAnswer.isNotBlank()

        if (!hasDailyContent && state.selectedTab == JournalTab.DAILY) {
            _uiState.update { it.copy(statusMessageRes = R.string.journal_empty_save_hint) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            journalRepository.saveDailyEntry(
                date = state.selectedDate,
                text = state.journalText,
                mood = state.mood,
                moodRating = state.moodRating,
                gratitude = state.gratitudeText,
                affirmation = state.affirmationText,
                guidedPromptQuestion = resolvedPromptQuestion,
                guidedPromptAnswer = state.promptAnswer
            )
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSavedSuccess = true,
                    statusMessageRes = R.string.journal_saved_snackbar
                )
            }
        }
    }

    fun saveWeeklyReview() {
        val state = _uiState.value
        if (state.weeklyWentWell.isBlank() && state.weeklyHard.isBlank() && state.weeklyNextStep.isBlank()) {
            _uiState.update { it.copy(statusMessageRes = R.string.journal_empty_save_hint) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            journalRepository.saveWeeklyReview(
                date = state.selectedDate,
                wentWell = state.weeklyWentWell,
                hard = state.weeklyHard,
                nextStep = state.weeklyNextStep
            )
            _uiState.update {
                it.copy(
                    isSaving = false,
                    isSavedSuccess = true,
                    statusMessageRes = R.string.journal_saved_snackbar
                )
            }
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            val deletedEntry = _uiState.value.pastEntries.find { it.id == id }
            journalRepository.deleteEntry(id)
            if (deletedEntry != null && deletedEntry.date == _uiState.value.selectedDate) {
                hydratedDate = null
            }
            _uiState.update { it.copy(statusMessageRes = R.string.journal_deleted_snackbar) }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessageRes = null, isSavedSuccess = false) }
    }
}
