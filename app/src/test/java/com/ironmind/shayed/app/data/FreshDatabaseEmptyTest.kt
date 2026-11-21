package com.ironmind.shayed.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FreshDatabaseEmptyTest {

    private lateinit var database: AppDatabase
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun freshDatabaseHasZeroHabitsLogsJournalAndFocusSessions() = runBlocking {
        // 1. Verify Habits & Habit Logs start completely empty
        val habits = database.habitDao().getAllHabitsFlow().first()
        assertTrue("Fresh database must contain 0 habits", habits.isEmpty())

        val logs = database.habitDao().getLogsForDateRange(
            LocalDate.of(2000, 1, 1),
            LocalDate.of(2100, 1, 1)
        ).first()
        assertTrue("Fresh database must contain 0 habit logs", logs.isEmpty())

        // 2. Verify Focus Sessions start completely empty
        val sessions = database.focusSessionDao().getAllSessions().first()
        assertTrue("Fresh database must contain 0 focus sessions", sessions.isEmpty())

        val focusMinutes = database.focusSessionDao().getTotalFocusMinutes().first()
        assertEquals("Fresh database must report 0 total focus minutes", 0, focusMinutes)

        // 3. Verify Journal Entries start completely empty
        val journalEntries = database.journalDao().getAllEntries().first()
        assertTrue("Fresh database must contain 0 journal entries", journalEntries.isEmpty())

        // 4. Verify Tasks & Goals start completely empty
        val tasks = database.taskDao().getAllTasks().first()
        assertTrue("Fresh database must contain 0 tasks", tasks.isEmpty())

        val goals = database.goalDao().getAllGoals().first()
        assertTrue("Fresh database must contain 0 goals", goals.isEmpty())

        // 5. Verify Self Control commitments start completely empty
        val commitments = database.selfControlDao().getAllCommitments().first()
        assertTrue("Fresh database must contain 0 active commitments", commitments.isEmpty())

        // 6. Verify User Stats (XP starts at 0, Level 1)
        val stats = database.userStatsDao().getUserStats().first()
        val totalXp = stats?.xp ?: 0
        val level = stats?.level ?: 1
        assertEquals("Fresh user stats must have 0 XP", 0, totalXp)
        assertEquals("Fresh user stats must start at Level 1", 1, level)

        // 7. Verify Badges (all locked, 0 unlocked badges)
        val unlockedCount = database.challengeBadgeDao().getUnlockedBadgesCount().first()
        assertEquals("Fresh database must have 0 unlocked badges", 0, unlockedCount)

        // 8. Verify Daily Affirmations start completely empty
        val affirmations = database.dailyAffirmationDao().getAllAffirmations().first()
        assertTrue("Fresh database must contain 0 daily affirmations", affirmations.isEmpty())
    }
}
