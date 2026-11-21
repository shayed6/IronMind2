package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.FocusSessionDao
import com.ironmind.shayed.app.data.local.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

interface FocusRepository {
    fun getAllSessions(): Flow<List<FocusSessionEntity>>
    fun getRecentSessions(limit: Int = 10): Flow<List<FocusSessionEntity>>
    fun getTotalFocusMinutes(): Flow<Int>
    fun getTotalFocusHours(): Flow<Float>
    fun getWeeklyFocusMinutes(): Flow<Int>
    suspend fun saveSession(
        category: String,
        plannedMinutes: Int,
        actualMinutes: Int,
        selfRating: Int,
        completed: Boolean
    ): Long
    suspend fun deleteSession(id: Long)
}

@Singleton
class FocusRepositoryImpl @Inject constructor(
    private val focusSessionDao: FocusSessionDao
) : FocusRepository {

    override fun getAllSessions(): Flow<List<FocusSessionEntity>> {
        return focusSessionDao.getAllSessions()
    }

    override fun getRecentSessions(limit: Int): Flow<List<FocusSessionEntity>> {
        return focusSessionDao.getRecentSessions(limit)
    }

    override fun getTotalFocusMinutes(): Flow<Int> {
        return focusSessionDao.getTotalFocusMinutes()
    }

    override fun getTotalFocusHours(): Flow<Float> {
        return focusSessionDao.getTotalFocusMinutes().map { minutes ->
            minutes / 60f
        }
    }

    override fun getWeeklyFocusMinutes(): Flow<Int> {
        // Compute start of current week (Monday at 00:00:00)
        val now = LocalDate.now()
        val monday = now.with(DayOfWeek.MONDAY)
        val startOfWeekEpochMs = monday.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return focusSessionDao.getFocusMinutesSince(startOfWeekEpochMs)
    }

    override suspend fun saveSession(
        category: String,
        plannedMinutes: Int,
        actualMinutes: Int,
        selfRating: Int,
        completed: Boolean
    ): Long {
        val entity = FocusSessionEntity(
            category = category,
            plannedMinutes = plannedMinutes,
            actualMinutes = actualMinutes,
            selfRating = selfRating,
            completed = completed,
            createdAt = System.currentTimeMillis()
        )
        return focusSessionDao.insertSession(entity)
    }

    override suspend fun deleteSession(id: Long) {
        focusSessionDao.deleteSession(id)
    }
}
