package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.SelfControlDao
import com.ironmind.shayed.app.data.local.entity.SelfControlCommitmentEntity
import com.ironmind.shayed.app.data.local.entity.SelfControlEventEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

interface SelfControlRepository {
    fun getActiveCommitment(): Flow<SelfControlCommitmentEntity?>
    fun getAllCommitments(): Flow<List<SelfControlCommitmentEntity>>
    suspend fun saveCommitment(commitment: SelfControlCommitmentEntity): Long
    suspend fun updateTargetDays(id: Long, targetDays: Int)
    suspend fun updateBenefits(id: Long, benefits: String)
    suspend fun updateTrustedContact(id: Long, name: String, phone: String)
    suspend fun resetCommitmentStartDate(id: Long, newStartDate: LocalDateTime)

    fun getEvents(commitmentId: Long): Flow<List<SelfControlEventEntity>>
    fun getUrgeEvents(commitmentId: Long): Flow<List<SelfControlEventEntity>>
    suspend fun recordEvent(event: SelfControlEventEntity): Long
}

@Singleton
class SelfControlRepositoryImpl @Inject constructor(
    private val selfControlDao: SelfControlDao
) : SelfControlRepository {

    override fun getActiveCommitment(): Flow<SelfControlCommitmentEntity?> =
        selfControlDao.getActiveCommitment()

    override fun getAllCommitments(): Flow<List<SelfControlCommitmentEntity>> =
        selfControlDao.getAllCommitments()

    override suspend fun saveCommitment(commitment: SelfControlCommitmentEntity): Long =
        selfControlDao.insertCommitment(commitment)

    override suspend fun updateTargetDays(id: Long, targetDays: Int) =
        selfControlDao.updateTargetDays(id, targetDays)

    override suspend fun updateBenefits(id: Long, benefits: String) =
        selfControlDao.updateBenefits(id, benefits)

    override suspend fun updateTrustedContact(id: Long, name: String, phone: String) =
        selfControlDao.updateTrustedContact(id, name, phone)

    override suspend fun resetCommitmentStartDate(id: Long, newStartDate: LocalDateTime) =
        selfControlDao.resetCommitmentStartDate(id, newStartDate)

    override fun getEvents(commitmentId: Long): Flow<List<SelfControlEventEntity>> =
        selfControlDao.getEventsForCommitment(commitmentId)

    override fun getUrgeEvents(commitmentId: Long): Flow<List<SelfControlEventEntity>> =
        selfControlDao.getUrgeEvents(commitmentId)

    override suspend fun recordEvent(event: SelfControlEventEntity): Long =
        selfControlDao.insertEvent(event)
}
