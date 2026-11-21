package com.ironmind.shayed.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppStartupCrashTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `cold launch advances from splash to onboarding without crash`() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(2000)
        composeRule.waitForIdle()
        assertNotNull(composeRule.activity)
        assertEquals("com.ironmind.shayed.app", BuildConfig.APPLICATION_ID)
        assertEquals("com.ironmind.shayed.app", composeRule.activity.packageName)
    }

    @Test
    fun `returning user launch advances from splash to main dashboard without crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            UserPreferencesDataStore(context).setOnboardingCompleted(true)
        }

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.mainClock.advanceTimeBy(200)
            composeRule
                .onAllNodesWithTag("weekly_consistency_streak_card")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("weekly_consistency_streak_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("home_affirmation_card")
            .performScrollTo()
            .assertIsDisplayed()
        assertNotNull(composeRule.activity)
    }

    @Test
    fun `bangla language returning user launch advances to dashboard without crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            val store = UserPreferencesDataStore(context)
            store.setLanguage("bn")
            store.setOnboardingCompleted(true)
        }

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.mainClock.advanceTimeBy(200)
            composeRule
                .onAllNodesWithTag("weekly_consistency_streak_card")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("weekly_consistency_streak_card")
            .performScrollTo()
            .assertIsDisplayed()
        assertNotNull(composeRule.activity)
    }

    @Test
    fun `biometric locked launch renders lock screen cleanly without crash`() {
        composeRule.runOnUiThread {
            val manager = composeRule.activity.biometricSecurityManager
            manager.setAppLockEnabled(true)
            manager.lockAppNow()
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("biometric_lock_overlay").assertIsDisplayed()
        assertNotNull(composeRule.activity)
    }
}
