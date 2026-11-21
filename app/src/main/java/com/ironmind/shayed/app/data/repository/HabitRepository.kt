package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.HabitDao
import com.ironmind.shayed.app.data.local.dao.HabitWithLogs
import com.ironmind.shayed.app.data.local.entity.HabitEntity
import com.ironmind.shayed.app.data.local.entity.HabitLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface HabitRepository {
    fun getActiveHabits(): Flow<List<HabitEntity>>
    fun getAllHabits(): Flow<List<HabitEntity>>
    fun getHabitById(id: Long): Flow<HabitEntity?>
    suspend fun createHabit(habit: HabitEntity): Long
    suspend fun updateHabit(habit: HabitEntity)
    suspend fun archiveHabit(id: Long, archived: Boolean = true)
    suspend fun deleteHabit(habit: HabitEntity)

    fun getLogsForDate(date: LocalDate): Flow<List<HabitLogEntity>>
    fun getLogsForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLogEntity>>
    fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>
    suspend fun logHabit(log: HabitLogEntity): Long
    fun getHabitWithLogs(habitId: Long): Flow<HabitWithLogs?>
}

@Singleton
class HabitRepositoryImpl @Inject constructor(
    private val habitDao: HabitDao
) : HabitRepository {

    override fun getActiveHabits(): Flow<List<HabitEntity>> = habitDao.getActiveHabitsFlow()

    override fun getAllHabits(): Flow<List<HabitEntity>> = habitDao.getAllHabitsFlow()

    override fun getHabitById(id: Long): Flow<HabitEntity?> = habitDao.getHabitById(id)

    override suspend fun createHabit(habit: HabitEntity): Long = habitDao.insertHabit(habit)

    override suspend fun updateHabit(habit: HabitEntity) = habitDao.updateHabit(habit)

    override suspend fun archiveHabit(id: Long, archived: Boolean) =
        habitDao.setHabitArchived(id, archived)

    override suspend fun deleteHabit(habit: HabitEntity) = habitDao.deleteHabit(habit)

    override fun getLogsForDate(date: LocalDate): Flow<List<HabitLogEntity>> =
        habitDao.getHabitLogsForDate(date)

    override fun getLogsForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLogEntity>> =
        habitDao.getLogsForDateRange(startDate, endDate)

    override fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> =
        habitDao.getLogsForHabit(habitId)

    override suspend fun logHabit(log: HabitLogEntity): Long = habitDao.upsertHabitLog(log)

    override fun getHabitWithLogs(habitId: Long): Flow<HabitWithLogs?> =
        habitDao.getHabitWithLogs(habitId)
}
