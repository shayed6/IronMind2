package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.JournalDao
import com.ironmind.shayed.app.data.local.dao.UserStatsDao
import com.ironmind.shayed.app.data.local.entity.JournalEntryEntity
import com.ironmind.shayed.app.util.XpRules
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
        val now = System.currentTimeMillis()
        val existing = journalDao.getEntryForDateOnce(date)
        val shouldAwardXp = existing == null || (
            existing.text.isBlank() &&
                existing.gratitude.isBlank() &&
                existing.affirmation.isBlank() &&
                existing.guidedPromptAnswer.isBlank()
            )

        val entry = (existing ?: JournalEntryEntity(date = date, createdAt = now)).copy(
            date = date,
            text = text.trimEnd(),
            mood = mood,
            moodRating = moodRating.coerceIn(1, 5),
            gratitude = gratitude.trimEnd(),
            affirmation = affirmation.trimEnd(),
            guidedPromptQuestion = guidedPromptQuestion,
            guidedPromptAnswer = guidedPromptAnswer.trimEnd(),
            updatedAt = now
        )
        val id = journalDao.upsertEntry(entry)
        if (shouldAwardXp) {
            userStatsDao.incrementXp(XpRules.XP_JOURNAL_DAILY_LOG)
        }
        return id
    }

    override suspend fun saveWeeklyReview(
        date: LocalDate,
        wentWell: String,
        hard: String,
        nextStep: String
    ): Long {
        val now = System.currentTimeMillis()
        val existing = journalDao.getEntryForDateOnce(date)
        val shouldAwardXp = existing == null || (
            existing.weeklyWentWell.isBlank() &&
                existing.weeklyHard.isBlank() &&
                existing.weeklyNextStep.isBlank()
            )

        val entry = (existing ?: JournalEntryEntity(date = date, createdAt = now)).copy(
            date = date,
            weeklyWentWell = wentWell.trimEnd(),
            weeklyHard = hard.trimEnd(),
            weeklyNextStep = nextStep.trimEnd(),
            updatedAt = now
        )
        val id = journalDao.upsertEntry(entry)
        if (shouldAwardXp) {
            userStatsDao.incrementXp(XpRules.XP_WEEKLY_REVIEW)
        }
        return id
    }

    override suspend fun deleteEntry(id: Long) {
        journalDao.deleteEntry(id)
    }
}
