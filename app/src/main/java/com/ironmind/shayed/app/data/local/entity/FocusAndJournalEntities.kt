package com.ironmind.shayed.app.data.local.entity

import androidx.room.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "focus_sessions",
    indices = [
        Index(value = ["startedAt"]),
        Index(value = ["category"])
    ]
)
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String = "Deep Work",
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val startedAt: LocalDateTime = LocalDateTime.now(),
    val selfRating: Int = 5, // 1 to 5
    val completed: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "journal_entries",
    indices = [
        Index(value = ["date"], unique = true)
    ]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val text: String = "",
    val mood: String = "Steady", // e.g. "Struggling", "Heavy", "Steady", "Focused", "Unstoppable"
    val moodRating: Int = 3, // 1 to 5
    val gratitude: String = "",
    val affirmation: String = "",
    val guidedPromptQuestion: String = "",
    val guidedPromptAnswer: String = "",
    val weeklyWentWell: String = "",
    val weeklyHard: String = "",
    val weeklyNextStep: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "challenges",
    indices = [
        Index(value = ["status"])
    ]
)
data class ChallengeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val days: Int,
    val progressDays: Int = 0,
    val startDate: LocalDate = LocalDate.now(),
    val lastCheckinDate: LocalDate? = null,
    val status: String = "IN_PROGRESS", // NOT_STARTED, IN_PROGRESS, COMPLETED, FAILED
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "badges",
    indices = [
        Index(value = ["code"], unique = true)
    ]
)
data class BadgeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val code: String, // e.g. "IRON_WILL_1", "SEVEN_DAY_STREAK"
    val title: String,
    val description: String,
    val unlockedAt: Long? = null,
    val requiredLevel: Int = 1
)

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey
    val id: String = "guest_stats",
    val xp: Int = 0,
    val level: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "lesson_progress",
    indices = [
        Index(value = ["lessonId"], unique = true)
    ]
)
data class LessonProgressEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val lessonId: String,
    val completed: Boolean = false,
    val bookmarked: Boolean = false,
    val lastReadAt: Long = System.currentTimeMillis()
)
