package com.ironmind.shayed.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.ironmind.shayed.app.data.local.converters.DateTimeConverters
import com.ironmind.shayed.app.data.local.dao.*
import com.ironmind.shayed.app.data.local.entity.*

@Database(
    entities = [
        UserProfileEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        SelfControlCommitmentEntity::class,
        SelfControlEventEntity::class,
        RoutineTemplateEntity::class,
        RoutineItemEntity::class,
        TaskEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        FocusSessionEntity::class,
        JournalEntryEntity::class,
        ChallengeEntity::class,
        BadgeEntity::class,
        UserStatsEntity::class,
        LessonProgressEntity::class,
        FaithLogEntity::class,
        CustomFaithItemEntity::class,
        DailyAffirmationEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(DateTimeConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun habitDao(): HabitDao
    abstract fun selfControlDao(): SelfControlDao
    abstract fun routineDao(): RoutineDao
    abstract fun taskDao(): TaskDao
    abstract fun goalDao(): GoalDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun journalDao(): JournalDao
    abstract fun challengeBadgeDao(): ChallengeBadgeDao
    abstract fun userStatsDao(): UserStatsDao
    abstract fun lessonProgressDao(): LessonProgressDao
    abstract fun faithDao(): FaithDao
    abstract fun dailyAffirmationDao(): DailyAffirmationDao

    companion object {
        const val DATABASE_NAME = "iron_mind_room.db"
    }
}
