package com.ironmind.shayed.app.ads

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.MainActivity
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdPlacementVerificationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetLanguageAndAds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            UserPreferencesDataStore(context).setLanguage("en")
        }
        composeRule.runOnUiThread {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))
        }
        AdMobManager.resetForTesting()
    }

    @After
    fun tearDown() {
        AdMobManager.resetForTesting()
    }

    private fun navigateBackFromSubScreen() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    private fun assertBannerPresentWithTestId(screenName: String) {
        val nodes = composeRule.onAllNodesWithTag("adaptive_banner_slot").fetchSemanticsNodes()
        assertEquals("Expected 1 adaptive banner on $screenName", 1, nodes.size)
        val node = nodes.first()
        val unitId = node.config[BannerAdUnitIdKey]
        val heightDp = node.config[BannerAdHeightDpKey]
        assertEquals("Expected debug TEST_BANNER_ID on $screenName", AdConfig.TEST_BANNER_ID, unitId)
        assertTrue(
            "Expected anchored adaptive banner height in 50..65dp on $screenName, got ${heightDp}dp",
            heightDp in 50..65
        )
        // Before an ad finishes loading (or on failure), slot collapses to 0 px height.
        assertEquals(
            "Expected collapsed 0px height before ad fills on $screenName",
            0f,
            node.boundsInRoot.height
        )
    }

    private fun assertNoBannerPresent(screenName: String) {
        val nodes = composeRule.onAllNodesWithTag("adaptive_banner_slot").fetchSemanticsNodes()
        assertEquals("Expected 0 banners on $screenName", 0, nodes.size)
    }

    private fun clickTextScrollable(label: String) {
        val node = composeRule.onAllNodesWithText(label, substring = false, useUnmergedTree = true).onFirst()
        try {
            node.performScrollTo()
        } catch (_: Throwable) {
            // Already visible or in a non-scrollable container
        }
        node.performClick()
        composeRule.waitForIdle()
    }

    private fun waitForScreenTitle(title: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(title, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `onboarding renders zero banner slots even when consent flag is enabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            UserPreferencesDataStore(context).setOnboardingCompleted(false)
        }
        AdMobManager.setCanRequestAdsForTesting(true)
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.mainClock.advanceTimeBy(200)
            composeRule.onAllNodesWithText(context.getString(R.string.onboarding_1_title))
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertNoBannerPresent("Onboarding")
    }

    @Test
    fun `banner does not render on Home when consent disallows ads`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            UserPreferencesDataStore(context).setOnboardingCompleted(true)
        }
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.mainClock.advanceTimeBy(200)
            composeRule.onAllNodesWithTag("home_affirmation_card").fetchSemanticsNodes().isNotEmpty()
        }

        // Simulate pending / revoked UMP consent before ad request fires
        AdMobManager.setCanRequestAdsForTesting(false)
        composeRule.waitForIdle()
        assertNoBannerPresent("Home when UMP consent is not ready")

        // When consent completes, banner mounts with TEST_BANNER_ID
        AdMobManager.setCanRequestAdsForTesting(true)
        composeRule.waitForIdle()
        assertBannerPresentWithTestId("Home after UMP consent")

        // Weekly consistency card & bottom affirmation card scroll cleanly above bottom bar
        composeRule.onNodeWithTag("weekly_consistency_streak_card")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("home_affirmation_card")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `test banner appears on exactly the 7 allowed screens and never on excluded screens`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            UserPreferencesDataStore(context).setOnboardingCompleted(true)
        }
        composeRule.activityRule.scenario.recreate()

        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.mainClock.advanceTimeBy(200)
            composeRule.onAllNodesWithTag("home_affirmation_card").fetchSemanticsNodes().isNotEmpty()
        }
        AdMobManager.setCanRequestAdsForTesting(true)
        composeRule.waitForIdle()

        // 1. HOME (Allowed)
        assertBannerPresentWithTestId("Home")

        // Open Customize Actions (Excluded) -> verify NO banner, and launch all tools from ActionsScreen
        clickTextScrollable(context.getString(R.string.actions_customize_btn))
        waitForScreenTitle(context.getString(R.string.actions_title))
        assertNoBannerPresent("Actions")

        // 2. HABITS (Allowed)
        clickTextScrollable(context.getString(R.string.action_habits))
        waitForScreenTitle(context.getString(R.string.habits_screen_title))
        assertBannerPresentWithTestId("Habits")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))
        assertNoBannerPresent("Actions after Habits")

        // 3. ROUTINE (Allowed)
        clickTextScrollable(context.getString(R.string.action_routine))
        waitForScreenTitle(context.getString(R.string.routine_planner_title))
        assertBannerPresentWithTestId("Routine")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // 4. GOALS (Allowed)
        clickTextScrollable(context.getString(R.string.action_goals))
        waitForScreenTitle(context.getString(R.string.goals_screen_title))
        assertBannerPresentWithTestId("Goals")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // 5. CHALLENGES (Allowed)
        clickTextScrollable(context.getString(R.string.action_challenges))
        waitForScreenTitle(context.getString(R.string.challenges_screen_title))
        assertBannerPresentWithTestId("Challenges")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // 6. LEARNING (Allowed)
        clickTextScrollable(context.getString(R.string.action_learning))
        waitForScreenTitle(context.getString(R.string.learning_screen_title))
        assertBannerPresentWithTestId("Learning")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // Excluded tools accessible from ActionsScreen
        // Focus Timer (Excluded)
        clickTextScrollable(context.getString(R.string.action_focus_timer))
        waitForScreenTitle(context.getString(R.string.focus_timer_title))
        assertNoBannerPresent("Focus Timer")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // Self-Control / NoFap Tracker (Excluded)
        clickTextScrollable(context.getString(R.string.self_control_tracker_title))
        waitForScreenTitle(context.getString(R.string.self_control_tracker_title))
        assertNoBannerPresent("Self-Control Tracker")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // Faith / Track Your Religion (Excluded)
        clickTextScrollable(context.getString(R.string.faith_feature_title))
        assertNoBannerPresent("Track Your Religion")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // Journal (Excluded)
        clickTextScrollable(context.getString(R.string.action_journal))
        waitForScreenTitle(context.getString(R.string.journal_screen_title))
        assertNoBannerPresent("Journal")
        navigateBackFromSubScreen()
        waitForScreenTitle(context.getString(R.string.actions_title))

        // Affirmations (Excluded)
        clickTextScrollable(context.getString(R.string.action_affirmations))
        waitForScreenTitle(context.getString(R.string.affirmations_title))
        assertNoBannerPresent("Daily Affirmations")
        navigateBackFromSubScreen()

        // Back to Home -> navigate to Bottom Nav tabs
        navigateBackFromSubScreen()
        assertBannerPresentWithTestId("Home")

        // 7. ANALYTICS (Allowed)
        composeRule.onNodeWithText(context.getString(R.string.nav_analytics)).performClick()
        composeRule.waitForIdle()
        waitForScreenTitle(context.getString(R.string.analytics_screen_title))
        assertBannerPresentWithTestId("Analytics")

        // PROFILE (Excluded)
        composeRule.onNodeWithText(context.getString(R.string.nav_profile)).performClick()
        composeRule.waitForIdle()
        assertNoBannerPresent("Profile")

        // Rewards (Excluded)
        clickTextScrollable(context.getString(R.string.profile_menu_rewards))
        waitForScreenTitle(context.getString(R.string.rewards_title))
        assertNoBannerPresent("Rewards")
        navigateBackFromSubScreen()

        // Settings (Excluded)
        clickTextScrollable(context.getString(R.string.profile_menu_settings))
        waitForScreenTitle(context.getString(R.string.settings_screen_title))
        assertNoBannerPresent("Settings")
        navigateBackFromSubScreen()

        // Privacy Policy (Excluded + verify Advertisements card)
        clickTextScrollable(context.getString(R.string.profile_menu_privacy))
        waitForScreenTitle(context.getString(R.string.privacy_title))
        assertNoBannerPresent("Privacy Policy")
        composeRule.onNodeWithText(context.getString(R.string.privacy_ads_title))
            .performScrollTo()
            .assertIsDisplayed()
        navigateBackFromSubScreen()

        // Terms (Excluded + verify Advertisements card)
        clickTextScrollable(context.getString(R.string.profile_menu_terms))
        waitForScreenTitle(context.getString(R.string.terms_title))
        assertNoBannerPresent("Terms")
        composeRule.onNodeWithText(context.getString(R.string.terms_ads_title))
            .performScrollTo()
            .assertIsDisplayed()
        navigateBackFromSubScreen()
    }
}
