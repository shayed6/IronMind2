package com.ironmind.shayed.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ironmind.shayed.app.data.local.entity.SelfControlCommitmentEntity
import com.ironmind.shayed.app.data.local.entity.SelfControlEventEntity
import com.ironmind.shayed.app.data.local.entity.SelfControlEventType
import com.ironmind.shayed.app.data.repository.SelfControlRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

data class SelfControlUiState(
    val commitment: SelfControlCommitmentEntity? = null,
    val daysClean: Long = 0,
    val hoursClean: Long = 0,
    val minutesClean: Long = 0,
    val targetDays: Int = 30,
    val nextMilestoneDays: Int = 7,
    val progressToMilestone: Float = 0f,
    val encouragingLine: String = "You're stronger than ever!",
    val benefits: List<String> = emptyList(),
    val trustedContactName: String = "",
    val trustedContactPhone: String = "",
    val recentEvents: List<SelfControlEventEntity> = emptyList(),
    val urgeTrendPast7Days: List<Int> = List(7) { 0 }, // Daily urge counts
    val isLoading: Boolean = true
)

@HiltViewModel
class SelfControlViewModel @Inject constructor(
    private val repository: SelfControlRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelfControlUiState())
    val uiState: StateFlow<SelfControlUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            repository.getActiveCommitment().collect { commitment ->
                if (commitment == null) {
                    _uiState.update {
                        SelfControlUiState(
                            commitment = null,
                            daysClean = 0,
                            hoursClean = 0,
                            minutesClean = 0,
                            targetDays = 30,
                            nextMilestoneDays = 7,
                            progressToMilestone = 0f,
                            encouragingLine = "Begin your path of self-command. Every journey starts with a commitment.",
                            benefits = emptyList(),
                            recentEvents = emptyList(),
                            urgeTrendPast7Days = List(7) { 0 },
                            isLoading = false
                        )
                    }
                    return@collect
                }

                val events = repository.getEvents(commitment.id).first()
                val now = LocalDateTime.now()
                val duration = Duration.between(commitment.startDate, now).coerceAtLeast(Duration.ZERO)
                val days = duration.toDays()
                val hours = duration.toHours() % 24
                val minutes = duration.toMinutes() % 60

                // Milestone milestones: 1, 3, 7, 14, 30, 60, 90, 180, 365
                val milestones = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)
                val nextMilestone = milestones.firstOrNull { it > days } ?: (days.toInt() + 30)
                val prevMilestone = milestones.lastOrNull { it <= days } ?: 0
                val progressToMilestone = if (nextMilestone > prevMilestone) {
                    ((days - prevMilestone).toFloat() / (nextMilestone - prevMilestone).toFloat()).coerceIn(0f, 1f)
                } else {
                    1f
                }

                val encouragingLine = when {
                    days >= 30 -> "Unwavering self-command. You have rewritten your neural pathways."
                    days >= 14 -> "Two solid weeks. Momentum and self-respect are firmly yours."
                    days >= 7 -> "7 days clean! You are stronger than any passing impulse."
                    days >= 3 -> "Great steady control. Breathe through urges as they rise and pass."
                    days >= 1 -> "One full day conquered. Every single victory counts."
                    else -> "The first steps take the most courage. Ground yourself in the present."
                }

                val benefitsList = commitment.userBenefits
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }

                // Past 7 days urge trend
                val today = LocalDate.now()
                val urgeCounts = (6 downTo 0).map { daysAgo ->
                    val date = today.minusDays(daysAgo.toLong())
                    events.count {
                        it.type == SelfControlEventType.URGE && it.dateTime.toLocalDate() == date
                    }
                }

                _uiState.update {
                    it.copy(
                        commitment = commitment,
                        daysClean = days,
                        hoursClean = hours,
                        minutesClean = minutes,
                        targetDays = commitment.targetDays,
                        nextMilestoneDays = nextMilestone,
                        progressToMilestone = progressToMilestone,
                        encouragingLine = encouragingLine,
                        benefits = benefitsList,
                        trustedContactName = commitment.trustedContactName,
                        trustedContactPhone = commitment.trustedContactPhone,
                        recentEvents = events,
                        urgeTrendPast7Days = urgeCounts,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun startNewCommitment(targetDays: Int = 30) {
        viewModelScope.launch {
            val newCommitment = SelfControlCommitmentEntity(
                title = "NoFap Tracker",
                startDate = LocalDateTime.now(),
                targetDays = targetDays
            )
            repository.saveCommitment(newCommitment)
        }
    }

    fun setTargetDays(days: Int) {
        val commitment = _uiState.value.commitment ?: return
        viewModelScope.launch {
            repository.updateTargetDays(commitment.id, days)
        }
    }

    fun addBenefit(benefit: String) {
        val commitment = _uiState.value.commitment ?: return
        val current = _uiState.value.benefits.toMutableList()
        current.add(benefit.trim())
        viewModelScope.launch {
            repository.updateBenefits(commitment.id, current.joinToString(","))
        }
    }

    fun removeBenefit(benefit: String) {
        val commitment = _uiState.value.commitment ?: return
        val current = _uiState.value.benefits.filter { it != benefit }
        viewModelScope.launch {
            repository.updateBenefits(commitment.id, current.joinToString(","))
        }
    }

    fun saveTrustedContact(name: String, phone: String) {
        val commitment = _uiState.value.commitment ?: return
        viewModelScope.launch {
            repository.updateTrustedContact(commitment.id, name.trim(), phone.trim())
        }
    }

    fun logUrge(intensity: Int, trigger: String, mood: String, note: String) {
        val commitment = _uiState.value.commitment ?: return
        viewModelScope.launch {
            repository.recordEvent(
                SelfControlEventEntity(
                    commitmentId = commitment.id,
                    type = SelfControlEventType.URGE,
                    intensity = intensity.coerceIn(1, 10),
                    trigger = trigger.ifBlank { null },
                    mood = mood.ifBlank { null },
                    note = note.ifBlank { null }
                )
            )
            loadData()
        }
    }

    fun recordSlip(whatHappened: String, whatHelpsNextTime: String) {
        val commitment = _uiState.value.commitment ?: return
        viewModelScope.launch {
            // Log the slip event with non-judgmental reflection
            repository.recordEvent(
                SelfControlEventEntity(
                    commitmentId = commitment.id,
                    type = SelfControlEventType.SLIP,
                    intensity = 10,
                    trigger = whatHappened.ifBlank { "Personal reflection" },
                    mood = "Reflective",
                    note = whatHappened.ifBlank { null },
                    whatHelpsNextTime = whatHelpsNextTime.ifBlank { null }
                )
            )
            // Reset start date to begin again with grace
            repository.resetCommitmentStartDate(commitment.id, LocalDateTime.now())
            loadData()
        }
    }

    fun logEmergencySurfResolved(note: String = "Urge weathered with calm awareness") {
        val commitment = _uiState.value.commitment ?: return
        viewModelScope.launch {
            repository.recordEvent(
                SelfControlEventEntity(
                    commitmentId = commitment.id,
                    type = SelfControlEventType.EMERGENCY_SURF,
                    intensity = 8,
                    trigger = "High intensity urge",
                    mood = "Calm & Grounded",
                    note = note
                )
            )
            loadData()
        }
    }
}
