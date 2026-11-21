package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.ChallengeBadgeDao
import com.ironmind.shayed.app.data.local.dao.UserStatsDao
import com.ironmind.shayed.app.data.local.entity.BadgeEntity
import com.ironmind.shayed.app.data.local.entity.ChallengeEntity
import com.ironmind.shayed.app.data.local.entity.UserStatsEntity
import com.ironmind.shayed.app.util.XpRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface ChallengeRepository {
    fun getAllChallenges(): Flow<List<ChallengeEntity>>
    fun getActiveChallenges(): Flow<List<ChallengeEntity>>
    fun getCompletedChallengesCount(): Flow<Int>
    fun getAllBadges(): Flow<List<BadgeEntity>>
    fun getUnlockedBadgesCount(): Flow<Int>
    fun getUserStats(): Flow<UserStatsEntity?>

    suspend fun createChallenge(title: String, days: Int): Long
    suspend fun checkinToday(challengeId: Long): Boolean
    suspend fun deleteChallenge(id: Long)
    suspend fun seedInitialBadgesIfEmpty()
    suspend fun checkAndUnlockBadges(currentXp: Int, currentLevel: Int)
}

@Singleton
class ChallengeRepositoryImpl @Inject constructor(
    private val challengeBadgeDao: ChallengeBadgeDao,
    private val userStatsDao: UserStatsDao
) : ChallengeRepository {

    override fun getAllChallenges(): Flow<List<ChallengeEntity>> =
        challengeBadgeDao.getAllChallenges()

    override fun getActiveChallenges(): Flow<List<ChallengeEntity>> =
        challengeBadgeDao.getActiveChallenges()

    override fun getCompletedChallengesCount(): Flow<Int> =
        challengeBadgeDao.getCompletedChallengesCount()

    override fun getAllBadges(): Flow<List<BadgeEntity>> =
        challengeBadgeDao.getAllBadges()

    override fun getUnlockedBadgesCount(): Flow<Int> =
        challengeBadgeDao.getUnlockedBadgesCount()

    override fun getUserStats(): Flow<UserStatsEntity?> =
        userStatsDao.getUserStats()

    override suspend fun createChallenge(title: String, days: Int): Long {
        val challenge = ChallengeEntity(
            title = title,
            days = days,
            progressDays = 0,
            startDate = LocalDate.now(),
            status = "IN_PROGRESS"
        )
        return challengeBadgeDao.upsertChallenge(challenge)
    }

    override suspend fun checkinToday(challengeId: Long): Boolean {
        val challenges = challengeBadgeDao.getAllChallenges().firstOrNull() ?: return false
        val target = challenges.find { it.id == challengeId } ?: return false

        val today = LocalDate.now()
        // Prevent double check-in on the same day
        if (target.lastCheckinDate == today) {
            return false
        }

        val newProgress = target.progressDays + 1
        val isCompleted = newProgress >= target.days
        val newStatus = if (isCompleted) "COMPLETED" else "IN_PROGRESS"

        challengeBadgeDao.updateChallengeProgress(
            id = challengeId,
            progressDays = newProgress,
            checkinDate = today,
            status = newStatus,
            updatedAt = System.currentTimeMillis()
        )

        // Award XP
        var xpEarned = XpRules.XP_CHALLENGE_DAY_CHECKIN
        if (isCompleted) {
            xpEarned += XpRules.XP_CHALLENGE_COMPLETION
        }

        userStatsDao.incrementXp(xpEarned)

        // Check new stats & level
        val currentStats = userStatsDao.getUserStats().firstOrNull()
        val totalXp = (currentStats?.xp ?: 0) + xpEarned
        val newLevel = XpRules.calculateLevel(totalXp)
        userStatsDao.updateLevel(newLevel)

        // Check badge unlocks
        checkAndUnlockBadges(totalXp, newLevel)

        return true
    }

    override suspend fun deleteChallenge(id: Long) {
        challengeBadgeDao.deleteChallenge(id)
    }

    override suspend fun seedInitialBadgesIfEmpty() {
        val existing = challengeBadgeDao.getAllBadges().firstOrNull()
        if (existing.isNullOrEmpty()) {
            val initialBadges = listOf(
                BadgeEntity(
                    code = "FIRST_STEP",
                    title = "First Step",
                    description = "Commenced the discipline journey with your first log.",
                    unlockedAt = null,
                    requiredLevel = 1
                ),
                BadgeEntity(
                    code = "SEVEN_DAY_IRON",
                    title = "7-Day Iron Will",
                    description = "Completed 7 days of unbroken discipline commitment.",
                    unlockedAt = null,
                    requiredLevel = 2
                ),
                BadgeEntity(
                    code = "HABIT_ARCHITECT",
                    title = "Habit Architect",
                    description = "Reached 21 consecutive days of positive habits.",
                    unlockedAt = null,
                    requiredLevel = 3
                ),
                BadgeEntity(
                    code = "MONK_MODE",
                    title = "Monk Mode 30",
                    description = "Conquered a 30-day strict focus or self-control sprint.",
                    unlockedAt = null,
                    requiredLevel = 4
                ),
                BadgeEntity(
                    code = "IRON_MIND_75",
                    title = "75 Hard Mindset",
                    description = "Conquered the gruelling 75-day iron protocol.",
                    unlockedAt = null,
                    requiredLevel = 5
                ),
                BadgeEntity(
                    code = "CENTURY_LEGEND",
                    title = "Century Titan",
                    description = "Achieved 100 days of logged stoic self-mastery.",
                    unlockedAt = null,
                    requiredLevel = 6
                )
            )
            challengeBadgeDao.insertBadges(initialBadges)

            // Ensure stats entity exists
            val stats = userStatsDao.getUserStats().firstOrNull()
            if (stats == null) {
                userStatsDao.upsertUserStats(UserStatsEntity(id = "guest_stats", xp = 0, level = 1))
            }
        }
    }

    override suspend fun checkAndUnlockBadges(currentXp: Int, currentLevel: Int) {
        if (currentLevel >= 2) challengeBadgeDao.unlockBadge("SEVEN_DAY_IRON")
        if (currentLevel >= 3) challengeBadgeDao.unlockBadge("HABIT_ARCHITECT")
        if (currentLevel >= 4) challengeBadgeDao.unlockBadge("MONK_MODE")
        if (currentLevel >= 5) challengeBadgeDao.unlockBadge("IRON_MIND_75")
        if (currentLevel >= 6) challengeBadgeDao.unlockBadge("CENTURY_LEGEND")
    }
}
