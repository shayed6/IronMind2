package com.ironmind.shayed.app.ui

import com.ironmind.shayed.app.data.local.entity.FocusSessionEntity
import com.ironmind.shayed.app.data.local.entity.HabitEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogStatus
import com.ironmind.shayed.app.data.local.entity.SelfControlCommitmentEntity
import com.ironmind.shayed.app.ui.viewmodel.HomeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class HomeWeeklyConsistencyTest {

    private val today = LocalDate.of(2026, 5, 10)

    @Test
    fun `empty data returns 7 days with zero streak and zero average`() {
        val result = HomeViewModel.calculateSevenDayConsistency(
            today = today,
            habits = emptyList(),
            rollingHabitLogs = emptyList(),
            focusSessions = emptyList(),
            activeCommitment = null
        )

        assertEquals(7, result.points.size)
        assertEquals(today.minusDays(6), result.points.first().date)
        assertEquals(today, result.points.last().date)
        assertEquals(0, result.streakDays)
        assertEquals(0, result.averagePercent)
        assertTrue(result.points.all { it.completionRatio == 0f && !it.isGoalMet })
    }

    @Test
    fun `consecutive discipline days ending today calculate accurate streak and average`() {
        val habits = listOf(
            HabitEntity(id = 1L, name = "Read", icon = "book"),
            HabitEntity(id = 2L, name = "Train", icon = "fitness")
        )
        // Complete 2/2 habits on today, today-1, today-2 (3-day streak); 0 on today-3; 1/2 on today-4
        val logs = listOf(
            HabitLogEntity(habitId = 1L, date = today, status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 2L, date = today, status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(1), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 2L, date = today.minusDays(1), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(2), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 2L, date = today.minusDays(2), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(4), status = HabitLogStatus.DONE)
        )
        // Add a 60m focus session today and ignore an incomplete session
        val sessions = listOf(
            FocusSessionEntity(
                plannedMinutes = 60,
                actualMinutes = 60,
                startedAt = LocalDateTime.of(today, LocalTime.of(9, 0)),
                completed = true
            ),
            FocusSessionEntity(
                plannedMinutes = 45,
                actualMinutes = 45,
                startedAt = LocalDateTime.of(today.minusDays(3), LocalTime.of(10, 0)),
                completed = false
            )
        )

        val result = HomeViewModel.calculateSevenDayConsistency(
            today = today,
            habits = habits,
            rollingHabitLogs = logs,
            focusSessions = sessions,
            activeCommitment = null
        )

        assertEquals(3, result.streakDays)
        assertEquals(1f, result.points[6].completionRatio, 0.001f)
        assertEquals(60, result.points[6].focusMinutes)
        assertEquals(0, result.points[3].focusMinutes) // incomplete session excluded
        assertTrue(result.points[6].isGoalMet)
        assertFalse(result.points[3].isGoalMet)
        assertTrue(result.averagePercent in 40..60)
    }

    @Test
    fun `in-progress today preserves active streak ending yesterday`() {
        val habits = listOf(
            HabitEntity(id = 1L, name = "Meditate", icon = "self_improvement")
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, date = today.minusDays(1), status = HabitLogStatus.DONE),
            HabitLogEntity(habitId = 1L, date = today.minusDays(2), status = HabitLogStatus.DONE)
        )
        val commitment = SelfControlCommitmentEntity(
            id = 1L,
            startDate = LocalDateTime.of(today.minusDays(2), LocalTime.of(8, 0)),
            active = true
        )

        val result = HomeViewModel.calculateSevenDayConsistency(
            today = today,
            habits = habits,
            rollingHabitLogs = logs,
            focusSessions = emptyList(),
            activeCommitment = commitment
        )

        assertEquals(2, result.streakDays)
        assertTrue(result.points[4].isGoalMet)
        assertTrue(result.points[5].isGoalMet)
        assertFalse(result.points[6].isGoalMet)
        assertTrue(result.points[6].isSelfControlClean)
        assertFalse(result.points[3].isSelfControlClean)
    }
}
