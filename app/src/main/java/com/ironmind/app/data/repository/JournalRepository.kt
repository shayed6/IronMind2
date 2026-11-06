package com.ironmind.app.data.repository

import com.ironmind.app.data.local.dao.JournalDao
import com.ironmind.app.data.local.dao.UserStatsDao
import com.ironmind.app.data.local.entity.JournalEntryEntity
import com.ironmind.app.util.XpRules
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface JournalRepository {
    fun getAllEntries(): Flow<List<JournalEntryEntity>>
    fun getEntryForDate(date: LocalDate): Flow<JournalEntryEntity?>
    fun getEntryCount(): Flow<Int>
    suspend fun saveDailyEntry(
        date: LocalDate,
        text: String,
        mood: String,
        moodRating: Int,
        gratitude: String,
        affirmation: String,
        guidedPromptQuestion: String,
        guidedPromptAnswer: String
    ): Long
    suspend fun saveWeeklyReview(
        date: LocalDate,
        wentWell: String,
        hard: String,
        nextStep: String
    ): Long
    suspend fun deleteEntry(id: Long)
}

@Singleton
class JournalRepositoryImpl @Inject constructor(
    private val journalDao: JournalDao,
    private val userStatsDao: UserStatsDao
) : JournalRepository {

    override fun getAllEntries(): Flow<List<JournalEntryEntity>> = journalDao.getAllEntries()

    override fun getEntryForDate(date: LocalDate): Flow<JournalEntryEntity?> =
        journalDao.getEntryForDate(date)

    override fun getEntryCount(): Flow<Int> = journalDao.getEntryCount()

    override suspend fun saveDailyEntry(
        date: LocalDate,
        text: String,
        mood: String,
        moodRating: Int,
        gratitude: String,
        affirmation: String,
        guidedPromptQuestion: String,
        guidedPromptAnswer: String
    ): Long {
        val entry = JournalEntryEntity(
            date = date,
            text = text,
            mood = mood,
            moodRating = moodRating,
            gratitude = gratitude,
            affirmation = affirmation,
            guidedPromptQuestion = guidedPromptQuestion,
            guidedPromptAnswer = guidedPromptAnswer,
            updatedAt = System.currentTimeMillis()
        )
        val id = journalDao.upsertEntry(entry)
        // Award local XP for daily self-reflection
        userStatsDao.incrementXp(XpRules.XP_JOURNAL_DAILY_LOG)
        return id
    }

    override suspend fun saveWeeklyReview(
        date: LocalDate,
        wentWell: String,
        hard: String,
        nextStep: String
    ): Long {
        val entry = JournalEntryEntity(
            date = date,
            weeklyWentWell = wentWell,
            weeklyHard = hard,
            weeklyNextStep = nextStep,
            updatedAt = System.currentTimeMillis()
        )
        val id = journalDao.upsertEntry(entry)
        // Award local XP for completing weekly review
        userStatsDao.incrementXp(XpRules.XP_WEEKLY_REVIEW)
        return id
    }

    override suspend fun deleteEntry(id: Long) {
        journalDao.deleteEntry(id)
    }
}
