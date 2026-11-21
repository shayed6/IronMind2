package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.entity.BadgeEntity
import com.ironmind.shayed.app.data.local.entity.ChallengeEntity
import com.ironmind.shayed.app.data.local.entity.UserStatsEntity
import com.ironmind.shayed.app.data.repository.ChallengeRepository
import com.ironmind.shayed.app.util.XpRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ChallengeTemplate(
    val title: String,
    val days: Int,
    val description: String
)

data class ChallengesUiState(
    val activeChallenges: List<ChallengeEntity> = emptyList(),
    val badges: List<BadgeEntity> = emptyList(),
    val userStats: UserStatsEntity = UserStatsEntity(id = "guest_stats", xp = 0, level = 1),
    val totalXp: Int = 0,
    val currentLevel: Int = 1,
    val xpText: String = "Level 1 • 0 XP",
    val levelProgressRatio: Float = 0f,
    val xpForNextLevel: Int = 100,
    val showCreateDialog: Boolean = false,
    val templates: List<ChallengeTemplate> = listOf(
        ChallengeTemplate("7-Day Iron Kickstart", 7, "Establish foundation. Zero excuses."),
        ChallengeTemplate("21-Day Habit Master", 21, "Rewire neural pathways through unrelenting consistency."),
        ChallengeTemplate("30-Day Discipline Sprint", 30, "Monk mode focus on singular priority."),
        ChallengeTemplate("75-Day Iron Mind", 75, "Ultimate mental fortitude endurance trial."),
        ChallengeTemplate("90-Day Total Transformation", 90, "Complete rebirth of identity and discipline.")
    )
)

@HiltViewModel
class ChallengesViewModel @Inject constructor(
    private val challengeRepository: ChallengeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChallengesUiState())
    val uiState: StateFlow<ChallengesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            challengeRepository.seedInitialBadgesIfEmpty()
        }

        viewModelScope.launch {
            combine(
                challengeRepository.getActiveChallenges(),
                challengeRepository.getAllBadges(),
                challengeRepository.getUserStats()
            ) { challenges, badges, stats ->
                val xp = stats?.xp ?: 0
                val level = XpRules.calculateLevel(xp)
                val progressRatio = XpRules.getProgressRatio(xp)
                val (currentInLevel, neededInLevel) = XpRules.getLevelProgress(xp)
                val remaining = neededInLevel - currentInLevel

                _uiState.update { current ->
                    current.copy(
                        activeChallenges = challenges,
                        badges = badges,
                        userStats = stats ?: UserStatsEntity(id = "guest_stats", xp = xp, level = level),
                        totalXp = xp,
                        currentLevel = level,
                        xpText = XpRules.formatLevelXp(xp),
                        levelProgressRatio = progressRatio,
                        xpForNextLevel = remaining
                    )
                }
            }.collect()
        }
    }

    fun openCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = true) }
    }

    fun dismissCreateDialog() {
        _uiState.update { it.copy(showCreateDialog = false) }
    }

    fun startTemplate(template: ChallengeTemplate) {
        viewModelScope.launch {
            challengeRepository.createChallenge(template.title, template.days)
        }
    }

    fun createCustomChallenge(title: String, days: Int) {
        if (title.isBlank() || days <= 0) return
        viewModelScope.launch {
            challengeRepository.createChallenge(title.trim(), days)
            dismissCreateDialog()
        }
    }

    fun checkinToday(challengeId: Long) {
        viewModelScope.launch {
            challengeRepository.checkinToday(challengeId)
        }
    }

    fun deleteChallenge(challengeId: Long) {
        viewModelScope.launch {
            challengeRepository.deleteChallenge(challengeId)
        }
    }

    fun isCheckedInToday(challenge: ChallengeEntity): Boolean {
        return challenge.lastCheckinDate == LocalDate.now()
    }
}
