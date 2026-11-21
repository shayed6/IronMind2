package com.ironmind.shayed.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.data.local.AppDatabase
import com.ironmind.shayed.app.data.local.entity.CustomFaithItemEntity
import com.ironmind.shayed.app.data.local.entity.FaithLogEntity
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
class FaithDatabaseTest {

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
    fun faithLogsStartsEmptyAndRecordsCompletions() = runBlocking {
        val today = LocalDate.of(2026, 3, 10)
        val faithDao = database.faithDao()

        // Verify initial state is empty
        val initialLogs = faithDao.getLogsForDate(today).first()
        assertTrue("Faith logs should start empty", initialLogs.isEmpty())

        // Insert log
        faithDao.insertLog(FaithLogEntity(date = today, itemId = "fajr"))
        faithDao.insertLog(FaithLogEntity(date = today, itemId = "dhuhr"))

        val updatedLogs = faithDao.getLogsForDate(today).first()
        assertEquals(2, updatedLogs.size)
        assertTrue(updatedLogs.any { it.itemId == "fajr" })
        assertTrue(updatedLogs.any { it.itemId == "dhuhr" })

        // Delete log
        faithDao.deleteLog(today, "fajr")
        val afterDelete = faithDao.getLogsForDate(today).first()
        assertEquals(1, afterDelete.size)
        assertEquals("dhuhr", afterDelete.first().itemId)
    }

    @Test
    fun customFaithItemsCanBeInsertedAndRetrieved() = runBlocking {
        val faithDao = database.faithDao()

        val item = CustomFaithItemEntity(
            id = "custom_1",
            nameEn = "Morning Gratitude",
            nameBn = "প্রভাতী কৃতজ্ঞতা",
            timeType = "FIXED",
            fixedTime = "07:30",
            offsetMinutes = 0,
            reminderEnabled = true
        )

        faithDao.insertCustomItem(item)

        val items = faithDao.getAllCustomItems().first()
        assertEquals(1, items.size)
        assertEquals("Morning Gratitude", items.first().nameEn)
        assertEquals("07:30", items.first().fixedTime)
    }

    @Test
    fun clearAllTablesWipesFaithLogsCleanly() = runBlocking {
        val today = LocalDate.of(2026, 3, 10)
        val faithDao = database.faithDao()

        faithDao.insertLog(FaithLogEntity(date = today, itemId = "asr"))
        assertEquals(1, faithDao.getLogsForDate(today).first().size)

        // Simulate "Delete ALL local data"
        database.clearAllTables()

        val wipedLogs = faithDao.getLogsForDate(today).first()
        assertTrue("Wiping tables must clear faith logs", wipedLogs.isEmpty())
    }
}
