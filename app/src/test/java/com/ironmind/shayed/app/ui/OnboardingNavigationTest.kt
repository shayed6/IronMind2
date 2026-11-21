package com.ironmind.shayed.app.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.shayed.app.navigation.Screen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnboardingNavigationTest {

    private lateinit var context: Context
    private lateinit var dataStore: UserPreferencesDataStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dataStore = UserPreferencesDataStore(context)
        runBlocking {
            dataStore.clearPreferences()
        }
    }

    @Test
    fun defaultOnboardingStateIsFalse_destinationIsOnboarding() = runBlocking {
        val completed = dataStore.isOnboardingCompleted.first()
        assertFalse("Default state before completing onboarding must be false", completed)

        val targetScreen = if (completed) Screen.Main.route else Screen.Onboarding.route
        assertEquals(Screen.Onboarding.route, targetScreen)
    }

    @Test
    fun setOnboardingCompleted_persistsAcrossDataStoreRecreation_startScreenIsHome() = runBlocking {
        // Complete onboarding
        dataStore.setOnboardingCompleted(true)
        dataStore.saveSelectedFocusAreas(setOf("focus_timer", "habits"))

        // Recreate DataStore instance (simulating app relaunch / new process reading the preferences file)
        val recreatedDataStore = UserPreferencesDataStore(context)
        val completed = recreatedDataStore.isOnboardingCompleted.first()

        assertTrue("Onboarding completed state must persist across app recreation", completed)

        // Evaluate destination based on persisted state
        val targetScreen = if (completed) Screen.Main.route else Screen.Onboarding.route
        assertEquals("Start screen after completing onboarding must be Main/Home", Screen.Main.route, targetScreen)
    }
}
