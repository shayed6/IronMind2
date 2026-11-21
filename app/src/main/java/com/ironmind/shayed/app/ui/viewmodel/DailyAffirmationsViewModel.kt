package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.entity.DailyAffirmationEntity
import com.ironmind.shayed.app.data.repository.DailyAffirmationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AffirmationFilter(val key: String) {
    ALL("ALL"),
    FAVORITES("FAVORITES"),
    DISCIPLINE(DailyAffirmationEntity.CATEGORY_DISCIPLINE),
    MINDSET(DailyAffirmationEntity.CATEGORY_MINDSET),
    RESILIENCE(DailyAffirmationEntity.CATEGORY_RESILIENCE),
    FOCUS(DailyAffirmationEntity.CATEGORY_FOCUS),
    CUSTOM(DailyAffirmationEntity.CATEGORY_CUSTOM)
}

data class DailyAffirmationsUiState(
    val affirmations: List<DailyAffirmationEntity> = emptyList(),
    val filteredAffirmations: List<DailyAffirmationEntity> = emptyList(),
    val featuredQuote: DailyAffirmationEntity? = null,
    val selectedFilter: AffirmationFilter = AffirmationFilter.ALL,
    val totalCount: Int = 0
)

@HiltViewModel
class DailyAffirmationsViewModel @Inject constructor(
    private val repository: DailyAffirmationRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(AffirmationFilter.ALL)
    private val _spotlightOffset = MutableStateFlow(0)

    private val _uiState = MutableStateFlow(DailyAffirmationsUiState())
    val uiState: StateFlow<DailyAffirmationsUiState> = _uiState.asStateFlow()

    init {
        observeAffirmations()
    }

    private fun observeAffirmations() {
        viewModelScope.launch {
            combine(
                repository.getAllAffirmations(),
                repository.getDailyFeaturedAffirmation(),
                _selectedFilter,
                _spotlightOffset
            ) { allQuotes, dailyFeatured, filter, offset ->
                val filtered = when (filter) {
                    AffirmationFilter.ALL -> allQuotes
                    AffirmationFilter.FAVORITES -> allQuotes.filter { it.isFavorite }
                    else -> allQuotes.filter { it.category == filter.key }
                }
                val featured = if (allQuotes.isEmpty()) {
                    null
                } else if (offset == 0 && dailyFeatured != null) {
                    dailyFeatured
                } else {
                    allQuotes[Math.floorMod(offset, allQuotes.size)]
                }
                DailyAffirmationsUiState(
                    affirmations = allQuotes,
                    filteredAffirmations = filtered,
                    featuredQuote = featured,
                    selectedFilter = filter,
                    totalCount = allQuotes.size
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun selectFilter(filter: AffirmationFilter) {
        _selectedFilter.value = filter
    }

    fun cycleFeaturedQuote() {
        _spotlightOffset.update { it + 1 }
    }

    fun saveAffirmation(
        quote: String,
        author: String,
        category: String,
        isFavorite: Boolean,
        editingId: Long = 0L
    ) {
        if (quote.isBlank()) return
        viewModelScope.launch {
            repository.saveAffirmation(
                quote = quote,
                author = author,
                category = category,
                isFavorite = isFavorite,
                id = editingId,
                isUserCreated = true
            )
        }
    }

    fun toggleFavorite(affirmation: DailyAffirmationEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(
                id = affirmation.id,
                isFavorite = !affirmation.isFavorite
            )
        }
    }

    fun deleteAffirmation(id: Long) {
        viewModelScope.launch {
            repository.deleteAffirmation(id)
        }
    }

    fun seedStarterQuotes(starterQuotes: List<Pair<String, String>>) {
        if (starterQuotes.isEmpty()) return
        viewModelScope.launch {
            val categories = listOf(
                DailyAffirmationEntity.CATEGORY_DISCIPLINE,
                DailyAffirmationEntity.CATEGORY_MINDSET,
                DailyAffirmationEntity.CATEGORY_RESILIENCE,
                DailyAffirmationEntity.CATEGORY_FOCUS
            )
            val now = System.currentTimeMillis()
            val entities = starterQuotes.mapIndexed { index, (quote, author) ->
                DailyAffirmationEntity(
                    quote = quote,
                    author = author,
                    category = categories[index % categories.size],
                    isFavorite = index == 0,
                    isUserCreated = false,
                    createdAt = now - index * 1000L,
                    updatedAt = now
                )
            }
            repository.seedDefaultAffirmationsIfEmpty(entities)
        }
    }
}
