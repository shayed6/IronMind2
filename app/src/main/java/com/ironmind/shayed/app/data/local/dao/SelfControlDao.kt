package com.ironmind.shayed.app.data.local.dao

import androidx.room.*
import com.ironmind.shayed.app.data.local.entity.SelfControlCommitmentEntity
import com.ironmind.shayed.app.data.local.entity.SelfControlEventEntity
import com.ironmind.shayed.app.data.local.entity.SelfControlEventType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface SelfControlDao {

    @Query("SELECT * FROM self_control_commitments WHERE active = 1 ORDER BY startDate DESC LIMIT 1")
    fun getActiveCommitment(): Flow<SelfControlCommitmentEntity?>

    @Query("SELECT * FROM self_control_commitments ORDER BY startDate DESC")
    fun getAllCommitments(): Flow<List<SelfControlCommitmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommitment(commitment: SelfControlCommitmentEntity): Long

    @Update
    suspend fun updateCommitment(commitment: SelfControlCommitmentEntity)

    @Query("UPDATE self_control_commitments SET targetDays = :targetDays, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTargetDays(id: Long, targetDays: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE self_control_commitments SET userBenefits = :benefits, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateBenefits(id: Long, benefits: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE self_control_commitments SET trustedContactName = :name, trustedContactPhone = :phone, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateTrustedContact(id: Long, name: String, phone: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE self_control_commitments SET startDate = :newStartDate, updatedAt = :updatedAt WHERE id = :id")
    suspend fun resetCommitmentStartDate(id: Long, newStartDate: LocalDateTime, updatedAt: Long = System.currentTimeMillis())

    // Events (Urge, Slip, Checkin, Emergency Surf)
    @Query("SELECT * FROM self_control_events WHERE commitmentId = :commitmentId ORDER BY dateTime DESC")
    fun getEventsForCommitment(commitmentId: Long): Flow<List<SelfControlEventEntity>>

    @Query("SELECT * FROM self_control_events WHERE commitmentId = :commitmentId AND type = 'URGE' ORDER BY dateTime DESC")
    fun getUrgeEvents(commitmentId: Long): Flow<List<SelfControlEventEntity>>

    @Query("SELECT * FROM self_control_events WHERE commitmentId = :commitmentId AND type = 'SLIP' ORDER BY dateTime DESC")
    fun getSlipEvents(commitmentId: Long): Flow<List<SelfControlEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: SelfControlEventEntity): Long

    @Delete
    suspend fun deleteEvent(event: SelfControlEventEntity)
}
