package com.ironmind.shayed.app.domain

import com.ironmind.shayed.app.data.local.entity.HabitEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogStatus
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HabitStreakCalculatorTest {

    private val baseHabit = HabitEntity(
        id = 1L,
        name = "Meditation",
        icon = "lotus",
        graceDaysAllowed = 0
    )

    @Test
    fun emptyLogsReturnsZeroStreak() {
        val result = HabitStreakCalculator.calculate(baseHabit, emptyList())
        assertEquals(0, result.currentStreak)
        assertEquals(0, result.bestStreak)
        assertEquals(0f, result.completionRate, 0.01f)
        assertFalse(result.isInGracePeriod)
    }

    @Test
    fun consecutiveDaysCalculatesStreakAccurately() {
        val today = LocalDate.of(2026, 3, 10)
        val logs = listOf(
            HabitLogEntity(habitId = 1L, date = today, status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(1), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(2), status = HabitLogStatus.DONE)
        )

        val result = HabitStreakCalculator.calculate(baseHabit, logs, referenceDate = today)
        assertEquals(3, result.currentStreak)
        assertEquals(3, result.bestStreak)
        assertFalse(result.isInGracePeriod)
    }

    @Test
    fun missedDayWithinGraceDaysProtectsStreak() {
        val today = LocalDate.of(2026, 3, 10)
        val habitWithGrace = baseHabit.copy(graceDaysAllowed = 1)

        // Completed 2 days ago, missed yesterday, not yet done today -> gap is 2 days, allowed grace = 1
        val logs = listOf(
            HabitLogEntity(habitId = 1L, date = today.minusDays(2), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(3), status = HabitLogStatus.DONE)
        )

        val result = HabitStreakCalculator.calculate(habitWithGrace, logs, referenceDate = today)
        assertEquals(2, result.currentStreak)
        assertTrue(result.isInGracePeriod)
    }

    @Test
    fun missedDayWithoutGraceResetsCurrentStreakCalmly() {
        val today = LocalDate.of(2026, 3, 10)
        val habitNoGrace = baseHabit.copy(graceDaysAllowed = 0)

        // Missed yesterday and today
        val logs = listOf(
            HabitLogEntity(habitId = 1L, date = today.minusDays(2), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(3), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(4), status = HabitLogStatus.DONE)
        )

        val result = HabitStreakCalculator.calculate(habitNoGrace, logs, referenceDate = today)
        assertEquals(0, result.currentStreak)
        assertEquals(3, result.bestStreak)
        assertFalse(result.isInGracePeriod)
        assertTrue(result.supportiveMessage.contains("pause is not a failure", ignoreCase = true))
    }
}
