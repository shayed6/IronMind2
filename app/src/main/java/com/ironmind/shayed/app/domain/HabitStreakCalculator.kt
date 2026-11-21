package com.ironmind.shayed.app.domain

import com.ironmind.shayed.app.data.local.entity.HabitEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class StreakResult(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletions: Int,
    val completionRate: Float, // 0f to 100f
    val isInGracePeriod: Boolean,
    val supportiveMessage: String
)

/**
 * Domain streak calculation logic.
 * Respects grace-days allowed without shame or harsh punishment.
 */
object HabitStreakCalculator {

    fun calculate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        referenceDate: LocalDate = LocalDate.now()
    ): StreakResult {
        if (logs.isEmpty()) {
            return StreakResult(
                currentStreak = 0,
                bestStreak = 0,
                totalCompletions = 0,
                completionRate = 0f,
                isInGracePeriod = false,
                supportiveMessage = "Every master begins with a single step. Start today."
            )
        }

        // Map done dates sorted descending
        val doneDates = logs
            .filter { it.status == HabitLogStatus.DONE }
            .map { it.date }
            .distinct()
            .sortedDescending()

        val totalCompletions = doneDates.size

        if (doneDates.isEmpty()) {
            return StreakResult(
                currentStreak = 0,
                bestStreak = 0,
                totalCompletions = 0,
                completionRate = 0f,
                isInGracePeriod = false,
                supportiveMessage = "Start fresh today. Steady patience builds iron willpower."
            )
        }

        var currentStreak = 0
        var bestStreak = 0
        var tempStreak = 0

        val maxGraceDays = habit.graceDaysAllowed.coerceAtLeast(0)
        var isInGracePeriod = false

        // Check if done today or yesterday
        val latestDone = doneDates.first()
        val daysSinceLatest = ChronoUnit.DAYS.between(latestDone, referenceDate).toInt()

        if (daysSinceLatest == 0) {
            // Completed today
            currentStreak = 1
        } else if (daysSinceLatest <= 1 + maxGraceDays) {
            // Within grace period or done yesterday
            currentStreak = 1
            if (daysSinceLatest > 1) {
                isInGracePeriod = true
            }
        } else {
            // Streak broken beyond allowed grace period
            currentStreak = 0
        }

        // Calculate consecutive streak going back from latest done date
        if (currentStreak > 0) {
            var checkDate = latestDone
            for (i in 1 until doneDates.size) {
                val prevDone = doneDates[i]
                val gap = ChronoUnit.DAYS.between(prevDone, checkDate).toInt()

                if (gap == 1) {
                    currentStreak++
                    checkDate = prevDone
                } else if (gap - 1 <= maxGraceDays) {
                    // Protected by grace days
                    currentStreak++
                    checkDate = prevDone
                } else {
                    break
                }
            }
        }

        // Calculate best streak historically
        if (doneDates.isNotEmpty()) {
            tempStreak = 1
            bestStreak = 1
            val sortedAsc = doneDates.sorted()
            for (i in 1 until sortedAsc.size) {
                val gap = ChronoUnit.DAYS.between(sortedAsc[i - 1], sortedAsc[i]).toInt()
                if (gap == 1 || (gap - 1 <= maxGraceDays)) {
                    tempStreak++
                } else {
                    tempStreak = 1
                }
                if (tempStreak > bestStreak) {
                    bestStreak = tempStreak
                }
            }
        }
        bestStreak = maxOf(bestStreak, currentStreak)

        // Calculate completion rate based on habit lifetime or past 30 days
        val firstDate = doneDates.last()
        val totalDays = (ChronoUnit.DAYS.between(firstDate, referenceDate) + 1).coerceAtLeast(1)
        val completionRate = ((totalCompletions.toFloat() / totalDays.toFloat()) * 100f).coerceIn(0f, 100f)

        val supportiveMessage = when {
            isInGracePeriod -> "Grace period active: take a breath and check in today to protect your momentum."
            currentStreak >= 14 -> "Formidable consistency. Your habits are forging an unshakeable identity."
            currentStreak >= 7 -> "7 solid days. Momentum is firmly on your side."
            currentStreak >= 3 -> "Great steady progress. Keep this deliberate rhythm going."
            currentStreak == 1 -> "Off to a strong start. Focus on winning today."
            else -> "A minor pause is not a failure. Pick up right where you left off."
        }

        return StreakResult(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalCompletions = totalCompletions,
            completionRate = completionRate,
            isInGracePeriod = isInGracePeriod,
            supportiveMessage = supportiveMessage
        )
    }
}
