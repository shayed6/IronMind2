package com.ironmind.shayed.app.util.locale

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import android.os.Looper
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.AppLanguage
import com.ironmind.shayed.app.data.local.datastore.LanguagePreferenceManager
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GlobalLocaleManagementTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var dataStore: UserPreferencesDataStore
    private lateinit var languageManager: LanguagePreferenceManager

    private fun clearSystemLocales() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                LocaleList.getEmptyLocaleList()
        }
    }

    private fun readSystemLanguage(): String? {
        val compat = AppCompatDelegate.getApplicationLocales()
        if (!compat.isEmpty) return compat[0]?.language
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val fw = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (fw != null && !fw.isEmpty) return fw[0]?.language
        }
        return null
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dataStore = UserPreferencesDataStore(context)
        runBlocking {
            dataStore.clearPreferences()
        }
        context.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        clearSystemLocales()
        Locale.setDefault(Locale.US)
        shadowOf(Looper.getMainLooper()).idle()
        languageManager = LanguagePreferenceManager(context, dataStore)
    }

    @After
    fun tearDown() {
        clearSystemLocales()
        Locale.setDefault(Locale.US)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun setLanguage_persistsToDataStoreSharedPrefsAndSystemLocale() = runBlocking {
        languageManager.setLanguage(AppLanguage.BANGLA)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("bn", languageManager.currentLanguageCode.first())
        assertEquals(AppLanguage.BANGLA, languageManager.currentLanguage.first())
        assertEquals(AppLanguage.BANGLA, languageManager.activeLanguage.value)
        assertEquals("bn", Locale.getDefault().language)
        assertEquals("bn", readSystemLanguage())
        assertEquals(
            "bn",
            context.getSharedPreferences("iron_mind_profile_prefs", Context.MODE_PRIVATE)
                .getString("pref_app_language", null)
        )

        languageManager.toggleLanguage("bn")
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("en", languageManager.currentLanguageCode.first())
        assertEquals(AppLanguage.ENGLISH, languageManager.activeLanguage.value)
        assertEquals("en", Locale.getDefault().language)
        assertEquals("en", readSystemLanguage())
    }

    @Test
    fun unknownLanguageCode_fallsBackSafelyToEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.BANGLA, AppLanguage.fromCode("bn-BD"))
        assertEquals("en", AppLanguage.normalizeCode(null))
        assertEquals("bn", AppLanguage.normalizeCode("bangla"))
    }

    @Test
    fun syncWithSystemLocale_honorsSystemPerAppSelection() = runBlocking {
        context.getSystemService(LocaleManager::class.java)?.applicationLocales =
            LocaleList.forLanguageTags("bn")
        shadowOf(Looper.getMainLooper()).idle()

        languageManager.syncWithSystemLocale(fromResume = false)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("bn", dataStore.languageCode.first())
        assertEquals(AppLanguage.BANGLA, languageManager.activeLanguage.value)
        assertEquals("bn", Locale.getDefault().language)
    }

    @Test
    fun provideAppLocale_switchesResourcesAndReactiveAppLanguageBetweenEnglishAndBangla() {
        var activeCode by mutableStateOf("en")

        composeRule.setContent {
            ProvideAppLocale(languageCode = activeCode) {
                val appLang = currentAppLanguage()
                Text(
                    text = stringResource(R.string.settings_screen_title),
                    modifier = Modifier.testTag("localized_title")
                )
                Text(
                    text = stringResource(R.string.settings_danger_title),
                    modifier = Modifier.testTag("localized_danger")
                )
                Text(
                    text = appLang.code,
                    modifier = Modifier.testTag("localized_code")
                )
            }
        }

        composeRule.onNodeWithTag("localized_title").assertTextEquals("Settings")
        composeRule.onNodeWithTag("localized_danger").assertTextEquals("Data Sovereignty & Reset")
        composeRule.onNodeWithTag("localized_code").assertTextEquals("en")

        activeCode = "bn"
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("localized_title").assertTextEquals("সেটিংস")
        composeRule.onNodeWithTag("localized_danger").assertTextEquals("ডেটার মালিকানা ও রিসেট")
        composeRule.onNodeWithTag("localized_code").assertTextEquals("bn")

        activeCode = "en"
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("localized_title").assertTextEquals("Settings")
    }
}
