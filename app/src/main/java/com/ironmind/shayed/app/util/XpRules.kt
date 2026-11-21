package com.ironmind.shayed.app.util

/**
 * Centralized, local-only XP and leveling rules for Iron Mind.
 *
 * Strictly XP (Experience Points), NEVER "coins".
 * XP and Badges are internal personal motivation mechanisms only;
 * they have zero connection to Central Loyalty / Coins (which is a future platform).
 */
object XpRules {
    // Standard local XP grants
    const val XP_HABIT_COMPLETION = 15
    const val XP_FOCUS_SESSION_PER_MINUTE = 1 // e.g. 25 min = 25 XP
    const val XP_JOURNAL_DAILY_LOG = 20
    const val XP_WEEKLY_REVIEW = 35
    const val XP_CHALLENGE_DAY_CHECKIN = 30
    const val XP_CHALLENGE_COMPLETION = 200
    const val XP_ROUTINE_COMPLETION = 25
    const val XP_GOAL_MILESTONE = 50
    const val XP_GOAL_COMPLETED = 150
    const val XP_SELF_CONTROL_CLEAN_DAY = 25
    const val XP_LESSON_COMPLETION = 25

    /**
     * Calculates the user's level based on total cumulative XP.
     * Level 1: 0 - 99 XP
     * Level 2: 100 - 249 XP (+150)
     * Level 3: 250 - 449 XP (+200)
     * Level N requires 100 + (N - 1) * 50 XP to advance.
     */
    fun calculateLevel(totalXp: Int): Int {
        if (totalXp <= 0) return 1
        var level = 1
        var threshold = 100
        var xpRemaining = totalXp
        while (xpRemaining >= threshold) {
            xpRemaining -= threshold
            level++
            threshold += 50
        }
        return level
    }

    /**
     * Returns a pair of:
     * - current XP earned inside the active level
     * - total XP required to complete the active level and level up
     */
    fun getLevelProgress(totalXp: Int): Pair<Int, Int> {
        if (totalXp <= 0) return Pair(0, 100)
        var threshold = 100
        var xpRemaining = totalXp
        while (xpRemaining >= threshold) {
            xpRemaining -= threshold
            threshold += 50
        }
        return Pair(xpRemaining, threshold)
    }

    /**
     * Formats the standardized string requested by product guidelines:
     * e.g., "Level 6 • 850 XP"
     */
    fun formatLevelXp(totalXp: Int): String {
        val level = calculateLevel(totalXp)
        return "Level $level • $totalXp XP"
    }

    /**
     * Calculates percentage progress towards the next level (0.0 to 1.0)
     */
    fun getProgressRatio(totalXp: Int): Float {
        val (current, max) = getLevelProgress(totalXp)
        return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }
}
