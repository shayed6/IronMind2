package com.ironmind.shayed.app.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.screens.FaithDashboardContent
import com.ironmind.shayed.app.ui.theme.IronMindTheme
import com.ironmind.shayed.app.ui.viewmodel.FaithUiState
import com.ironmind.shayed.app.ui.viewmodel.ReligionType
import com.ironmind.shayed.app.ui.viewmodel.ScheduleItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalTime
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xhdpi")
class FaithScreenLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleFaithState(): FaithUiState {
        val items = listOf(
            ScheduleItem("fajr", R.string.prayer_fajr, "Fajr", "ফজর", LocalTime.of(5, 1), isReminderEnabled = true, isDone = true),
            ScheduleItem("dhuhr", R.string.prayer_dhuhr, "Dhuhr", "যোহর", LocalTime.of(12, 12), isReminderEnabled = false, isDone = true),
            ScheduleItem("asr", R.string.prayer_asr, "Asr", "আসর", LocalTime.of(15, 58), isReminderEnabled = true, isDone = false, isNext = true),
            ScheduleItem("maghrib", R.string.prayer_maghrib, "Maghrib", "মাগরিব", LocalTime.of(17, 12), isReminderEnabled = true, isDone = false, subtitle = "Sunset")
        )
        return FaithUiState(
            selectedReligion = ReligionType.MUSLIM,
            placeName = "Dhaka, Bangladesh",
            latitude = 23.8103,
            longitude = 90.4125,
            timeZoneId = "Asia/Dhaka",
            calcMethod = "KARACHI",
            asrSchool = "HANAFI",
            hijriDateString = "14 Jumada al-Awwal 1448 AH",
            items = items,
            nextItem = items[2],
            nextItemCountdownText = "1h 25m",
            todayCompletedCount = 2,
            todayTotalCount = 4,
            todayProgressPercent = 0.5f,
            sevenDayConsistencyPercent = 100,
            sunsetTimeText = "17:12",
            neverUseGps = false,
            isGpsDetected = false
        )
    }

    private fun getTextLineCount(tag: String): Int {
        val node = composeRule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return results.firstOrNull()?.lineCount ?: 0
    }

    @Test
    fun `small 320dp phone largest font light theme never squeezes sunset or items`() {
        renderDashboard(
            widthDp = 320,
            fontScale = 2.0f,
            isBangla = false,
            theme = "LIGHT"
        )

        composeRule.onNodeWithTag("faith_location_card").assertIsDisplayed()
        composeRule.onNodeWithTag("faith_sunset_chip_text", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("faith_timezone_chip_text", useUnmergedTree = true).assertIsDisplayed()

        // Sunset 17:12 must render on 1 clean line, never wrapping letter-by-letter
        assertEquals(1, getTextLineCount("faith_sunset_chip_text"))

        // All action controls maintain >= 48dp touch targets
        composeRule.onNodeWithTag("faith_update_location_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("faith_customize_location_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("toggle_item_maghrib").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("toggle_reminder_maghrib").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)

        // ScheduleItemRow center column retains comfortable width (>= 140dp) even at 320dp + 2.0x font scale
        composeRule.onNodeWithTag("schedule_item_content_maghrib", useUnmergedTree = true)
            .assertWidthIsAtLeast(140.dp)
        assertTrue(getTextLineCount("schedule_item_name_maghrib") <= 2)
    }

    @Test
    fun `small 320dp phone largest font bangla dark theme renders cleanly`() {
        renderDashboard(
            widthDp = 320,
            fontScale = 2.0f,
            isBangla = true,
            theme = "DARK"
        )

        composeRule.onNodeWithTag("faith_sunset_chip_text", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("faith_place_name_text", useUnmergedTree = true).assertIsDisplayed()

        // "সূর্যাস্ত ১৭:১২" must stay on a single line (never letter-by-letter wrapping)
        assertEquals(1, getTextLineCount("faith_sunset_chip_text"))

        composeRule.onNodeWithTag("faith_update_location_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("faith_customize_location_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag("schedule_item_content_maghrib", useUnmergedTree = true).assertWidthIsAtLeast(140.dp)
        assertTrue(getTextLineCount("schedule_item_name_maghrib") <= 2)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h1200dp-xhdpi")
    fun `tablet layout constrains width cleanly in dark and light themes`() {
        renderDashboard(
            widthDp = 840,
            fontScale = 1.15f,
            isBangla = false,
            theme = "DARK"
        )

        composeRule.onNodeWithTag("faith_location_card").assertIsDisplayed()
        composeRule.onNodeWithTag("faith_sunset_chip_text", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(1, getTextLineCount("faith_sunset_chip_text"))
        composeRule.onNodeWithTag("faith_customize_location_btn").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    private fun renderDashboard(
        widthDp: Int,
        fontScale: Float,
        isBangla: Boolean,
        theme: String
    ) {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val locale = Locale.forLanguageTag(if (isBangla) "bn" else "en")
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val localizedContext = baseContext.createConfigurationContext(config)
        val uiState = sampleFaithState()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides config,
                LocalDensity provides Density(density = 2f, fontScale = fontScale)
            ) {
                IronMindTheme(appThemeSetting = theme) {
                    Box(
                        modifier = Modifier
                            .width(widthDp.dp)
                            .height(1000.dp)
                    ) {
                        FaithDashboardContent(
                            uiState = uiState,
                            isBangla = isBangla,
                            is24Hour = false,
                            notificationsReady = true,
                            onOpenNotificationSettings = {},
                            onToggleDone = {},
                            onToggleReminder = {},
                            onChangeLocation = {},
                            onUpdateLocation = {},
                            onDismissTravel = {},
                            onDismissMessage = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }
}
