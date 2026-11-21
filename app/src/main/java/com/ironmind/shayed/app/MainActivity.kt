package com.ironmind.shayed.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ironmind.shayed.app.ads.AdMobManager
import com.ironmind.shayed.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.shayed.app.navigation.Screen
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import com.ironmind.shayed.app.service.security.BiometricAvailability
import com.ironmind.shayed.app.service.security.BiometricPromptHelper
import com.ironmind.shayed.app.service.security.BiometricSecurityManager
import com.ironmind.shayed.app.ui.components.BiometricLockScreen
import com.ironmind.shayed.app.ui.screens.MainContainerScreen
import com.ironmind.shayed.app.ui.screens.OnboardingScreen
import com.ironmind.shayed.app.ui.screens.SplashScreen
import com.ironmind.shayed.app.ui.theme.IronMindTheme
import com.ironmind.shayed.app.util.locale.ProvideAppLocale
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var userPreferencesDataStore: UserPreferencesDataStore

    @Inject
    lateinit var languagePreferenceManager: com.ironmind.shayed.app.data.local.datastore.LanguagePreferenceManager

    @Inject
    lateinit var biometricSecurityManager: BiometricSecurityManager

    override fun onStart() {
        super.onStart()
        biometricSecurityManager.onAppReturnedToForeground()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            biometricSecurityManager.onAppMovedToBackground()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 16 & 15 enforced edge-to-edge
        enableEdgeToEdge()

        // UMP consent (where required by region) & MobileAds initialization before any ad request
        AdMobManager.requestConsentAndInitialize(this)

        // Reconcile persisted language with Android per-app language settings without clobbering system choice
        lifecycleScope.launch {
            languagePreferenceManager.syncWithSystemLocale(fromResume = false)
        }

        // Privacy Hook: FLAG_SECURE hides screen content from recent apps switcher and blocks screenshots
        lifecycleScope.launch {
            userPreferencesDataStore.hideFromRecentApps.collectLatest { hideFromRecents ->
                if (hideFromRecents) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        setContent {
            val appTheme by userPreferencesDataStore.appTheme.collectAsState(initial = "DARK")
            val languageCode by languagePreferenceManager.currentLanguageCode.collectAsState(
                initial = languagePreferenceManager.initialLanguageCode
            )

            LaunchedEffect(languageCode) {
                NotificationHelper.ensureChannelsCreated(this@MainActivity, languageCode)
            }

            ProvideAppLocale(languageCode = languageCode) {
                val localizedContext = androidx.compose.ui.platform.LocalContext.current
                IronMindTheme(appThemeSetting = appTheme) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val rootNavController = rememberNavController()
                        val isOnboardingCompleted by userPreferencesDataStore.isOnboardingCompleted
                            .collectAsState(initial = null)
                        val coroutineScope = rememberCoroutineScope()
                        val lifecycleOwner = LocalLifecycleOwner.current

                        val securityState by biometricSecurityManager.state.collectAsStateWithLifecycle()
                        var biometricAvailability by remember {
                            mutableStateOf(BiometricPromptHelper.checkBiometricAvailability(this@MainActivity))
                        }
                        var lockErrorMessage by remember { mutableStateOf<String?>(null) }

                        DisposableEffect(lifecycleOwner) {
                            val observer = LifecycleEventObserver { _, event ->
                                if (event == Lifecycle.Event.ON_RESUME) {
                                    biometricAvailability = BiometricPromptHelper.checkBiometricAvailability(this@MainActivity)
                                    lifecycleScope.launch {
                                        languagePreferenceManager.syncWithSystemLocale(fromResume = true)
                                    }
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        fun triggerAppUnlockPrompt() {
                            lockErrorMessage = null
                            BiometricPromptHelper.launchBiometricPrompt(
                                activity = this@MainActivity,
                                title = localizedContext.getString(R.string.biometric_prompt_title),
                                subtitle = localizedContext.getString(R.string.biometric_prompt_app_subtitle),
                                onPromptVisibilityChanged = { active ->
                                    biometricSecurityManager.setBiometricPromptActive(active)
                                },
                                onSuccess = {
                                    lockErrorMessage = null
                                    biometricSecurityManager.unlockApp()
                                },
                                onError = { message, _ ->
                                    lockErrorMessage = message
                                    biometricAvailability = BiometricPromptHelper.checkBiometricAvailability(this@MainActivity)
                                }
                            )
                        }

                        LaunchedEffect(securityState.isAppUnlocked, securityState.isAppLockEnabled, biometricAvailability) {
                            if (!securityState.isAppUnlocked && securityState.isAppLockEnabled) {
                                lockErrorMessage = null
                                if (biometricAvailability == BiometricAvailability.READY) {
                                    triggerAppUnlockPrompt()
                                }
                            }
                        }

                        if (!securityState.isAppUnlocked && securityState.isAppLockEnabled) {
                            BiometricLockScreen(
                                title = localizedContext.getString(R.string.settings_app_lock),
                                subtitle = localizedContext.getString(R.string.settings_app_lock_desc),
                                availability = biometricAvailability,
                                statusMessage = lockErrorMessage,
                                onUnlockClick = { triggerAppUnlockPrompt() },
                                onOpenSecuritySettings = {
                                    biometricSecurityManager.setBiometricPromptActive(true)
                                    BiometricPromptHelper.openBiometricEnrollSettings(this@MainActivity)
                                }
                            )
                        } else {
                            // Unlocked App Navigation
                            NavHost(
                                navController = rootNavController,
                                startDestination = Screen.Splash.route
                            ) {
                                // 1. Splash Screen
                                composable(Screen.Splash.route) {
                                    SplashScreen(
                                        isOnboardingCompleted = isOnboardingCompleted,
                                        onNavigateNext = { destination ->
                                            rootNavController.navigate(destination) {
                                                popUpTo(Screen.Splash.route) { inclusive = true }
                                            }
                                        }
                                    )
                                }

                                // 2. Onboarding Screen (3 Pages + Mandatory Local Storage Checkbox)
                                composable(Screen.Onboarding.route) {
                                    OnboardingScreen(
                                        currentLanguageCode = languageCode,
                                        onToggleLanguage = {
                                            coroutineScope.launch {
                                                languagePreferenceManager.toggleLanguage(languageCode)
                                            }
                                        },
                                        onCompleteOnboarding = { selectedGoals ->
                                            coroutineScope.launch {
                                                userPreferencesDataStore.saveSelectedFocusAreas(selectedGoals)
                                                userPreferencesDataStore.setOnboardingCompleted(true)
                                                rootNavController.navigate(Screen.Main.route) {
                                                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                                                }
                                            }
                                        }
                                    )
                                }

                                // 3. Main Container (Home | Analytics | Rewards | Profile)
                                composable(Screen.Main.route) {
                                    MainContainerScreen(
                                        onDataWiped = {
                                            coroutineScope.launch {
                                                userPreferencesDataStore.setOnboardingCompleted(false)
                                                rootNavController.navigate(Screen.Onboarding.route) {
                                                    popUpTo(Screen.Main.route) { inclusive = true }
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

