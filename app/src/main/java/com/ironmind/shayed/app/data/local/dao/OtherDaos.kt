package com.ironmind.shayed.app.data.local.dao

import androidx.room.*
import com.ironmind.shayed.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_templates WHERE preset = :preset AND active = 1 ORDER BY period ASC")
    fun getTemplatesForPreset(preset: RoutinePreset): Flow<List<RoutineTemplateEntity>>

    @Query("SELECT * FROM routine_templates WHERE active = 1 ORDER BY preset ASC, period ASC")
    fun getAllTemplates(): Flow<List<RoutineTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: RoutineTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(templates: List<RoutineTemplateEntity>)

    @Query("SELECT * FROM routine_items WHERE templateId = :templateId ORDER BY orderIndex ASC")
    fun getItemsForTemplate(templateId: Long): Flow<List<RoutineItemEntity>>

    @Query("SELECT * FROM routine_items ORDER BY orderIndex ASC")
    fun getAllRoutineItems(): Flow<List<RoutineItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineItem(item: RoutineItemEntity): Long

    @Delete
    suspend fun deleteRoutineItem(item: RoutineItemEntity)

    @Query("UPDATE routine_items SET doneToday = :done WHERE id = :id")
    suspend fun setItemDoneToday(id: Long, done: Boolean)

    @Query("UPDATE routine_items SET doneToday = 0")
    suspend fun resetDoneToday()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE done = 0 ORDER BY priority DESC, dueDate ASC")
    fun getPendingTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY done ASC, createdAt DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE goalId = :goalId ORDER BY done ASC, priority DESC")
    fun getTasksForGoal(goalId: Long): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Query("UPDATE tasks SET done = :done, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setTaskDone(id: Long, done: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteTask(task: TaskEntity)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY completed ASC, targetDate ASC")
    fun getAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE completed = 0 ORDER BY targetDate ASC")
    fun getActiveGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE completed = 1 ORDER BY completedAt DESC")
    fun getArchivedGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM milestones WHERE goalId = :goalId ORDER BY orderIndex ASC")
    fun getMilestonesForGoal(goalId: Long): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones ORDER BY orderIndex ASC")
    fun getAllMilestones(): Flow<List<MilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity): Long

    @Query("UPDATE goals SET progress = :progress, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateGoalProgress(id: Long, progress: Float, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE goals SET completed = 1, progress = 100, lessonLearned = :lesson, completedAt = :completedAt, updatedAt = :completedAt WHERE id = :id")
    suspend fun completeGoalWithLesson(id: Long, lesson: String, completedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: MilestoneEntity): Long

    @Query("UPDATE milestones SET done = :done WHERE id = :id")
    suspend fun setMilestoneDone(id: Long, done: Boolean)

    @Delete
    suspend fun deleteMilestone(milestone: MilestoneEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun getAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC LIMIT :limit")
    fun getRecentSessions(limit: Int): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(actualMinutes), 0) FROM focus_sessions WHERE completed = 1")
    fun getTotalFocusMinutes(): Flow<Int>

    @Query("SELECT COALESCE(SUM(actualMinutes), 0) FROM focus_sessions WHERE completed = 1 AND createdAt >= :sinceEpochMs")
    fun getFocusMinutesSince(sinceEpochMs: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE date = :date LIMIT 1")
    fun getEntryForDate(date: LocalDate): Flow<JournalEntryEntity?>

    @Query("SELECT * FROM journal_entries WHERE date = :date LIMIT 1")
    suspend fun getEntryForDateOnce(date: LocalDate): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("SELECT COUNT(*) FROM journal_entries")
    fun getEntryCount(): Flow<Int>
}

@Dao
interface ChallengeBadgeDao {
    @Query("SELECT * FROM challenges ORDER BY createdAt DESC")
    fun getAllChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges WHERE status = 'IN_PROGRESS' ORDER BY createdAt DESC")
    fun getActiveChallenges(): Flow<List<ChallengeEntity>>

    @Query("SELECT COUNT(*) FROM challenges WHERE status = 'COMPLETED'")
    fun getCompletedChallengesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChallenge(challenge: ChallengeEntity): Long

    @Query("UPDATE challenges SET progressDays = :progressDays, lastCheckinDate = :checkinDate, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateChallengeProgress(
        id: Long,
        progressDays: Int,
        checkinDate: LocalDate,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM challenges WHERE id = :id")
    suspend fun deleteChallenge(id: Long)

    @Query("SELECT * FROM badges ORDER BY requiredLevel ASC")
    fun getAllBadges(): Flow<List<BadgeEntity>>

    @Query("SELECT COUNT(*) FROM badges WHERE unlockedAt IS NOT NULL")
    fun getUnlockedBadgesCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBadges(badges: List<BadgeEntity>)

    @Query("UPDATE badges SET unlockedAt = :unlockedAt WHERE code = :code")
    suspend fun unlockBadge(code: String, unlockedAt: Long = System.currentTimeMillis())
}

@Dao
interface UserStatsDao {
    @Query("SELECT * FROM user_stats WHERE id = 'guest_stats' LIMIT 1")
    fun getUserStats(): Flow<UserStatsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserStats(stats: UserStatsEntity)

    @Query("UPDATE user_stats SET xp = xp + :xpDelta, updatedAt = :updatedAt WHERE id = 'guest_stats'")
    suspend fun incrementXp(xpDelta: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE user_stats SET level = :level, updatedAt = :updatedAt WHERE id = 'guest_stats'")
    suspend fun updateLevel(level: Int, updatedAt: Long = System.currentTimeMillis())
}

@Dao
interface LessonProgressDao {
    @Query("SELECT * FROM lesson_progress")
    fun getAllProgress(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId LIMIT 1")
    fun getLessonProgress(lessonId: String): Flow<LessonProgressEntity?>

    @Query("SELECT * FROM lesson_progress WHERE completed = 1")
    fun getCompletedLessons(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE bookmarked = 1")
    fun getBookmarkedLessons(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LessonProgressEntity): Long

    @Query("UPDATE lesson_progress SET bookmarked = :bookmarked, lastReadAt = :timestamp WHERE lessonId = :lessonId")
    suspend fun updateBookmark(lessonId: String, bookmarked: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE lesson_progress SET completed = :completed, lastReadAt = :timestamp WHERE lessonId = :lessonId")
    suspend fun updateCompletion(lessonId: String, completed: Boolean, timestamp: Long = System.currentTimeMillis())
}
