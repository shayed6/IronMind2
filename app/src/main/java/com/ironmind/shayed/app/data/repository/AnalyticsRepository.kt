package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.*
import com.ironmind.shayed.app.data.local.entity.HabitLogStatus
import com.ironmind.shayed.app.data.local.entity.GoalEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogEntity
import com.ironmind.shayed.app.data.local.entity.JournalEntryEntity
import com.ironmind.shayed.app.data.local.entity.UserStatsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

enum class AnalyticsRange(val days: Int, val label: String) {
    SEVEN_DAYS(7, "7D"),
    THIRTY_DAYS(30, "30D"),
    NINETY_DAYS(90, "90D"),
    ONE_YEAR(365, "1Y")
}

data class AnalyticsSummary(
    val range: AnalyticsRange,
    val habitConsistencyRate: Float, // 0.0 to 1.0 (e.g. 0.82 = 82%)
    val totalFocusMinutes: Int,
    val totalFocusHours: Float,
    val goalCompletionRate: Float, // 0.0 to 1.0
    val totalXpEarned: Int,
    val currentStreakDays: Int,
    val challengesCompletedCount: Int,
    val dailyConsistencyScores: List<Pair<LocalDate, Float>>, // for the gold bar chart
    val heatmapDays: List<Pair<LocalDate, Int>> // (date, intensity 0..4) for calendar heatmap
)

interface AnalyticsRepository {
    fun getAnalytics(range: AnalyticsRange): Flow<AnalyticsSummary>
}

@Singleton
class AnalyticsRepositoryImpl @Inject constructor(
    private val habitDao: HabitDao,
    private val focusSessionDao: FocusSessionDao,
    private val goalDao: GoalDao,
    private val userStatsDao: UserStatsDao,
    private val challengeBadgeDao: ChallengeBadgeDao,
    private val journalDao: JournalDao
) : AnalyticsRepository {

    override fun getAnalytics(range: AnalyticsRange): Flow<AnalyticsSummary> {
        val today = LocalDate.now()
        val startDate = today.minusDays(range.days.toLong() - 1)
        val startEpochMs = startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        return combine(
            habitDao.getLogsForDateRange(startDate, today),
            focusSessionDao.getFocusMinutesSince(startEpochMs),
            goalDao.getAllGoals(),
            userStatsDao.getUserStats(),
            challengeBadgeDao.getCompletedChallengesCount(),
            journalDao.getAllEntries()
        ) { args: Array<Any?> ->
            @Suppress("UNCHECKED_CAST")
            val logs = args[0] as List<HabitLogEntity>
            val focusMinutes = args[1] as Int
            @Suppress("UNCHECKED_CAST")
            val goals = args[2] as List<GoalEntity>
            val stats = args[3] as UserStatsEntity?
            val completedChallenges = args[4] as Int
            @Suppress("UNCHECKED_CAST")
            val journals = args[5] as List<JournalEntryEntity>

            // Habit consistency - strictly from real logs (0f when no logs exist)
            val totalLogs = logs.size
            val doneLogs = logs.count { it.status == HabitLogStatus.DONE }
            val habitConsistency = if (totalLogs > 0) doneLogs.toFloat() / totalLogs.toFloat() else 0f

            // Goal completion - strictly from real goals (0f when no goals exist)
            val totalGoals = goals.size
            val completedGoals = goals.count { it.completed }
            val goalRate = if (totalGoals > 0) completedGoals.toFloat() / totalGoals.toFloat() else 0f

            // Daily consistency for bar chart (strictly 0f if no logs for that day)
            val chartDayCount = if (range.days <= 14) range.days else 14
            val barData = (0 until chartDayCount).map { i ->
                val date = today.minusDays((chartDayCount - 1 - i).toLong())
                val dayLogs = logs.filter { it.date == date }
                val dayDone = dayLogs.count { it.status == HabitLogStatus.DONE }
                val score = if (dayLogs.isNotEmpty()) {
                    dayDone.toFloat() / dayLogs.size.toFloat()
                } else {
                    0f
                }
                Pair(date, score)
            }

            // Calendar heatmap (strictly based on real habit and journal logs)
            val heatmap = (0 until 28).map { i ->
                val date = today.minusDays((27 - i).toLong())
                val hasHabitDone = logs.any { it.date == date && it.status == HabitLogStatus.DONE }
                val hasJournal = journals.any { it.date == date }
                val intensity = when {
                    hasHabitDone && hasJournal -> 4
                    hasHabitDone -> 3
                    hasJournal -> 2
                    else -> 0
                }
                Pair(date, intensity)
            }

            val totalXp = stats?.xp ?: 0
            val focusMins = focusMinutes

            // Calculate current streak from consecutive days with habit completions up to today
            var streak = 0
            var checkDate = today
            while (true) {
                val hasDone = logs.any { it.date == checkDate && it.status == HabitLogStatus.DONE }
                if (hasDone) {
                    streak++
                    checkDate = checkDate.minusDays(1)
                } else {
                    break
                }
            }

            AnalyticsSummary(
                range = range,
                habitConsistencyRate = habitConsistency,
                totalFocusMinutes = focusMins,
                totalFocusHours = focusMins / 60f,
                goalCompletionRate = goalRate,
                totalXpEarned = totalXp,
                currentStreakDays = streak,
                challengesCompletedCount = completedChallenges,
                dailyConsistencyScores = barData,
                heatmapDays = heatmap
            )
        }
    }
}
