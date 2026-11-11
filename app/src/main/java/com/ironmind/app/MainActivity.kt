package com.ironmind.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ironmind.app.data.local.datastore.UserPreferencesDataStore
import com.ironmind.app.navigation.Screen
import com.ironmind.app.ui.components.GoldButton
import com.ironmind.app.ui.components.IronCard
import com.ironmind.app.ui.screens.MainContainerScreen
import com.ironmind.app.ui.screens.OnboardingScreen
import com.ironmind.app.ui.screens.SplashScreen
import com.ironmind.app.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var userPreferencesDataStore: UserPreferencesDataStore

    @Inject
    lateinit var languagePreferenceManager: com.ironmind.app.data.local.datastore.LanguagePreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 16 & 15 enforced edge-to-edge
        enableEdgeToEdge()

        // Sync and restore per-app language from DataStore
        lifecycleScope.launch {
            languagePreferenceManager.currentLanguageCode.collectLatest { code ->
                val currentLocales = AppCompatDelegate.getApplicationLocales()
                if (currentLocales.isEmpty || currentLocales[0]?.language != code) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
                }
            }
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

        // Privacy-first Google AdMob UMP Consent & SDK Initialization
        com.ironmind.app.util.IronAdManager.requestConsentAndInit(this)

        setContent {
            val appTheme by userPreferencesDataStore.appTheme.collectAsState(initial = "DARK")
            val languageCode by languagePreferenceManager.currentLanguageCode.collectAsState(initial = "en")

            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val context = androidx.compose.ui.platform.LocalContext.current

            val localizedContext = remember(languageCode) {
                val locale = java.util.Locale(languageCode)
                java.util.Locale.setDefault(locale)
                val config = android.content.res.Configuration(configuration).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
                context.createConfigurationContext(config)
            }
            val localizedConfig = remember(languageCode) {
                android.content.res.Configuration(configuration).apply {
                    val locale = java.util.Locale(languageCode)
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
            }

            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalConfiguration provides localizedConfig,
                androidx.compose.ui.platform.LocalContext provides localizedContext
            ) {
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

                    // Runtime Notification Permission on Android 13+ (API 33+) with safe fallback on Android 8-12
                    val notificationPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { /* permission outcome handled */ }

                    LaunchedEffect(Unit) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    // Biometric App Lock Check
                    val prefs = remember { getSharedPreferences("iron_mind_profile_prefs", MODE_PRIVATE) }
                    val isBiometricEnabled by remember {
                        mutableStateOf(prefs.getBoolean("pref_biometric_lock", false))
                    }
                    var isAppUnlocked by remember {
                        mutableStateOf(!isBiometricEnabled)
                    }

                    fun launchBiometricPrompt() {
                        promptBiometricAuthentication(
                            onSuccess = { isAppUnlocked = true }
                        )
                    }

                    LaunchedEffect(isBiometricEnabled) {
                        if (isBiometricEnabled && !isAppUnlocked) {
                            launchBiometricPrompt()
                        }
                    }

                    if (!isAppUnlocked) {
                        // Biometric Lock Screen Overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BackgroundDark)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IronCard(hasGoldGlow = true) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceVariantDark)
                                            .border(1.5.dp, PrimaryGold, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = "Biometric Lock",
                                            tint = PrimaryGold,
                                            modifier = Modifier.size(42.dp)
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.settings_app_lock),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            color = PrimaryGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )

                                    Text(
                                        text = stringResource(R.string.settings_app_lock_desc),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = TextMuted,
                                            lineHeight = 20.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    GoldButton(
                                        text = "Unlock with Biometrics / PIN",
                                        onClick = { launchBiometricPrompt() },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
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
                                    onReplayOnboarding = {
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

    private fun promptBiometricAuthentication(onSuccess: () -> Unit) {
        val biometricManager = BiometricManager.from(this)
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }

        val canAuth = biometricManager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            // Hardware fallback for devices with no enrolled biometric/PIN
            onSuccess()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // Leaves state locked with button to retry
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.settings_app_lock))
            .setSubtitle(getString(R.string.settings_app_lock_desc))
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }
}
