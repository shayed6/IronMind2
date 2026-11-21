package com.ironmind.shayed.app.service.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BiometricSecurityManagerTest {

    private lateinit var context: Context
    private var nowMs: Long = 10_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(BiometricSecurityManager.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        nowMs = 10_000L
    }

    @Test
    fun `enabling app lock persists and requires unlock on cold launch`() {
        val manager = BiometricSecurityManager(context) { nowMs }
        assertFalse(manager.state.value.isAppLockEnabled)
        assertTrue(manager.state.value.isAppUnlocked)

        manager.setAppLockEnabled(true)
        assertTrue(manager.state.value.isAppLockEnabled)
        assertTrue(manager.state.value.isAppUnlocked)

        // Simulate fresh app cold launch reading persisted prefs
        val relaunched = BiometricSecurityManager(context) { nowMs }
        assertTrue(relaunched.state.value.isAppLockEnabled)
        assertFalse(relaunched.state.value.isAppUnlocked)

        relaunched.unlockApp()
        assertTrue(relaunched.state.value.isAppUnlocked)
    }

    @Test
    fun `sensitive section lock gates main and child routes and relocks on route exit`() {
        val manager = BiometricSecurityManager(context) { nowMs }
        manager.setSectionLocked(SensitiveSection.SELF_CONTROL, true)
        manager.setSectionLocked(SensitiveSection.JOURNAL, true)

        assertEquals(SensitiveSection.SELF_CONTROL, manager.state.value.lockedSectionForRoute("nofap_tracker"))
        assertEquals(SensitiveSection.SELF_CONTROL, manager.state.value.lockedSectionForRoute("emergency_urge"))
        assertEquals(SensitiveSection.JOURNAL, manager.state.value.lockedSectionForRoute("journal"))
        assertNull(manager.state.value.lockedSectionForRoute("habits"))

        // Unlock Self Control tracker and navigate to its child route emergency_urge -> stays unlocked
        manager.unlockSection(SensitiveSection.SELF_CONTROL)
        manager.onRouteChanged("nofap_tracker")
        assertNull(manager.state.value.lockedSectionForRoute("nofap_tracker"))
        manager.onRouteChanged("emergency_urge")
        assertNull(manager.state.value.lockedSectionForRoute("emergency_urge"))

        // Leaving Self Control section back to Home automatically relocks it
        manager.onRouteChanged("home")
        assertEquals(SensitiveSection.SELF_CONTROL, manager.state.value.lockedSectionForRoute("nofap_tracker"))
    }

    @Test
    fun `auto-lock timeout locks app and sections only after configured elapsed duration`() {
        val manager = BiometricSecurityManager(context) { nowMs }
        manager.setAppLockEnabled(true)
        manager.setSectionLocked(SensitiveSection.FAITH, true)
        manager.setAutoLockTimeout(AutoLockTimeout.ONE_MINUTE)

        manager.unlockApp()
        manager.unlockSection(SensitiveSection.FAITH)

        // Background for 30 seconds (< 1 min) -> stays unlocked
        manager.onAppMovedToBackground()
        nowMs += 30_000L
        manager.onAppReturnedToForeground()
        assertTrue(manager.state.value.isAppUnlocked)
        assertNull(manager.state.value.lockedSectionForRoute("faith"))

        // Background for 65 seconds (>= 1 min) -> locks app & clears unlocked sections
        manager.onAppMovedToBackground()
        nowMs += 65_000L
        manager.onAppReturnedToForeground()
        assertFalse(manager.state.value.isAppUnlocked)
        assertEquals(SensitiveSection.FAITH, manager.state.value.lockedSectionForRoute("faith"))
    }

    @Test
    fun `active biometric prompt prevents background auto-lock false trigger`() {
        val manager = BiometricSecurityManager(context) { nowMs }
        manager.setAppLockEnabled(true)
        manager.setAutoLockTimeout(AutoLockTimeout.IMMEDIATE)
        manager.unlockApp()

        manager.setBiometricPromptActive(true)
        manager.onAppMovedToBackground()
        nowMs += 5_000L
        manager.onAppReturnedToForeground()
        assertTrue(manager.state.value.isAppUnlocked)
    }
}
