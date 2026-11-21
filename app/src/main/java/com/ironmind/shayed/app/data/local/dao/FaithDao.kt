package com.ironmind.shayed.app.data.local.dao

import androidx.room.*
import com.ironmind.shayed.app.data.local.entity.CustomFaithItemEntity
import com.ironmind.shayed.app.data.local.entity.FaithLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface FaithDao {

    @Query("SELECT * FROM faith_logs WHERE date = :date")
    fun getLogsForDate(date: LocalDate): Flow<List<FaithLogEntity>>

    @Query("SELECT * FROM faith_logs WHERE date BETWEEN :startDate AND :endDate")
    fun getLogsForDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<FaithLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: FaithLogEntity): Long

    @Query("DELETE FROM faith_logs WHERE date = :date AND itemId = :itemId")
    suspend fun deleteLog(date: LocalDate, itemId: String)

    @Query("SELECT * FROM custom_faith_items ORDER BY createdAt ASC")
    fun getAllCustomItems(): Flow<List<CustomFaithItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomItem(item: CustomFaithItemEntity)

    @Delete
    suspend fun deleteCustomItem(item: CustomFaithItemEntity)

    @Query("DELETE FROM faith_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM custom_faith_items")
    suspend fun clearAllCustomItems()
}
