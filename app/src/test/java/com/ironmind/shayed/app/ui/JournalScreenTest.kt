package com.ironmind.shayed.app.ui

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.data.local.AppDatabase
import com.ironmind.shayed.app.data.repository.JournalRepositoryImpl
import com.ironmind.shayed.app.ui.screens.JournalScreen
import com.ironmind.shayed.app.ui.theme.IronMindTheme
import com.ironmind.shayed.app.ui.viewmodel.JournalViewModel
import com.ironmind.shayed.app.util.locale.ProvideAppLocale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JournalScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: JournalRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val executor = Executors.newSingleThreadExecutor()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(executor)
            .setTransactionExecutor(executor)
            .build()
        repository = JournalRepositoryImpl(
            journalDao = database.journalDao(),
            userStatsDao = database.userStatsDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun repository_savesBanglaAndEnglishThoughtsInRoomWithoutOverwritingWeeklyFields() = runBlocking {
        val today = LocalDate.now()
        val banglaThought = "আজ সকাল থেকেই মন শান্ত ছিল। Morning deep work 90 minutes সম্পূর্ণ করেছি।"
        val gratitude = "সুস্থতা ও মনোযোগ • Supportive family"
        val affirmation = "আমি শৃঙ্খলাবদ্ধ ও স্থির।"

        repository.saveDailyEntry(
            date = today,
            text = banglaThought,
            mood = "Focused",
            moodRating = 4,
            gratitude = gratitude,
            affirmation = affirmation,
            guidedPromptQuestion = "",
            guidedPromptAnswer = ""
        )

        repository.saveWeeklyReview(
            date = today,
            wentWell = "নিয়মিত ফজর ও স্টাডি সেশন",
            hard = "Evening distraction",
            nextStep = "রাত ১০টার পর ফোন বন্ধ রাখা"
        )

        val stored = repository.getEntryForDate(today).first()
        assertEquals(banglaThought, stored?.text)
        assertEquals(gratitude, stored?.gratitude)
        assertEquals(affirmation, stored?.affirmation)
        assertEquals("নিয়মিত ফজর ও স্টাডি সেশন", stored?.weeklyWentWell)
        assertEquals("Evening distraction", stored?.weeklyHard)
        assertEquals("রাত ১০টার পর ফোন বন্ধ রাখা", stored?.weeklyNextStep)
    }

    @Test
    fun journalScreen_acceptsBanglaAndEnglishText_savesToRoom_andDisplaysEntry() {
        val viewModel = JournalViewModel(repository)

        composeRule.setContent {
            ProvideAppLocale(languageCode = "bn") {
                IronMindTheme(appThemeSetting = "DARK") {
                    JournalScreen(
                        viewModel = viewModel,
                        onNavigateBack = {}
                    )
                }
            }
        }

        val mixedThought = "Daily reflection: আজকের প্রতিটি কাজ মনোযোগ দিয়ে সম্পন্ন করেছি।"
        val banglaGratitude = "পরিবার ও সুস্বাস্থ্য"
        val mixedAffirmation = "Discipline & ধৈর্য আমার শক্তি"

        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_thought_input"))
        composeRule.onNodeWithTag("journal_thought_input")
            .performTextReplacement(mixedThought)

        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_gratitude_input"))
        composeRule.onNodeWithTag("journal_gratitude_input")
            .performTextReplacement(banglaGratitude)

        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_affirmation_input"))
        composeRule.onNodeWithTag("journal_affirmation_input")
            .performTextReplacement(mixedAffirmation)

        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_thought_input"))
        composeRule.onNodeWithTag("journal_thought_input")
            .assertTextContains(mixedThought)

        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_save_button"))
        composeRule.onNodeWithTag("journal_save_button")
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.pastEntries.isNotEmpty()
        }
        composeRule.waitForIdle()

        val savedEntries = runBlocking { repository.getAllEntries().first() }
        assertEquals(1, savedEntries.size)
        val saved = savedEntries.first()
        assertEquals(mixedThought, saved.text)
        assertEquals(banglaGratitude, saved.gratitude)
        assertEquals(mixedAffirmation, saved.affirmation)

        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_entry_card_${saved.id}"))
        composeRule.onNodeWithTag("journal_entry_card_${saved.id}")
            .assertIsDisplayed()
        composeRule.onNodeWithText(mixedThought)
            .assertIsDisplayed()

        // Delete entry from Room via UI button
        composeRule.onNodeWithTag("journal_list")
            .performScrollToNode(hasTestTag("journal_delete_entry_${saved.id}"))
        composeRule.onNodeWithTag("journal_delete_entry_${saved.id}")
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            shadowOf(Looper.getMainLooper()).idle()
            viewModel.uiState.value.pastEntries.isEmpty()
        }
        composeRule.waitForIdle()
        val afterDelete = runBlocking { repository.getAllEntries().first() }
        assertTrue(afterDelete.isEmpty())
    }
}
