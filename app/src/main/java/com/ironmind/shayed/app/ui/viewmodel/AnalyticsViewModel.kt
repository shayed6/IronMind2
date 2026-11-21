package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.repository.AnalyticsRange
import com.ironmind.shayed.app.data.repository.AnalyticsRepository
import com.ironmind.shayed.app.data.repository.AnalyticsSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class AnalyticsUiState(
    val selectedRange: AnalyticsRange = AnalyticsRange.SEVEN_DAYS,
    val summary: AnalyticsSummary? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository
) : ViewModel() {

    private val _selectedRange = MutableStateFlow(AnalyticsRange.SEVEN_DAYS)
    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _selectedRange.flatMapLatest { range ->
                _uiState.update { it.copy(selectedRange = range, isLoading = true) }
                analyticsRepository.getAnalytics(range)
            }.collect { summary ->
                _uiState.update {
                    it.copy(
                        summary = summary,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun setRange(range: AnalyticsRange) {
        _selectedRange.value = range
    }
}
