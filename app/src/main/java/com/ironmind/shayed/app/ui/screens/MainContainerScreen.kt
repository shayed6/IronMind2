package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ads.AdBannerBar
import com.ironmind.shayed.app.navigation.Screen
import com.ironmind.shayed.app.service.security.BiometricAvailability
import com.ironmind.shayed.app.service.security.BiometricPromptHelper
import com.ironmind.shayed.app.service.security.SensitiveSection
import com.ironmind.shayed.app.service.security.findFragmentActivity
import com.ironmind.shayed.app.ui.components.BiometricLockScreen
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.HabitViewModel
import com.ironmind.shayed.app.ui.viewmodel.HomeViewModel
import com.ironmind.shayed.app.ui.viewmodel.SelfControlViewModel
import com.ironmind.shayed.app.ui.viewmodel.RoutinePlannerViewModel
import com.ironmind.shayed.app.ui.viewmodel.GoalsViewModel
import com.ironmind.shayed.app.ui.viewmodel.FocusViewModel
import com.ironmind.shayed.app.ui.viewmodel.JournalViewModel
import com.ironmind.shayed.app.ui.viewmodel.ChallengesViewModel
import com.ironmind.shayed.app.ui.viewmodel.LearningViewModel
import com.ironmind.shayed.app.ui.viewmodel.ProfileViewModel
import com.ironmind.shayed.app.ui.viewmodel.ActionsViewModel
import com.ironmind.shayed.app.ui.viewmodel.DailyAffirmationsViewModel
import com.ironmind.shayed.app.ui.viewmodel.FaithViewModel

@Composable
fun MainContainerScreen(
    onDataWiped: () -> Unit,
    homeViewModel: HomeViewModel = hiltViewModel(),
    habitViewModel: HabitViewModel = hiltViewModel(),
    selfControlViewModel: SelfControlViewModel = hiltViewModel(),
    routineViewModel: RoutinePlannerViewModel = hiltViewModel(),
    goalsViewModel: GoalsViewModel = hiltViewModel(),
    focusViewModel: FocusViewModel = hiltViewModel(),
    journalViewModel: JournalViewModel = hiltViewModel(),
    challengesViewModel: ChallengesViewModel = hiltViewModel(),
    learningViewModel: LearningViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
    actionsViewModel: ActionsViewModel = hiltViewModel(),
    faithViewModel: FaithViewModel = hiltViewModel(),
    dailyAffirmationsViewModel: DailyAffirmationsViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current

    val securityState by profileViewModel.securityState.collectAsStateWithLifecycle()
    val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(currentRoute) {
        profileViewModel.onNavigationRouteChanged(currentRoute)
    }

    val lockedSection = securityState.lockedSectionForRoute(currentRoute)
    var sectionAuthError by remember(lockedSection) { mutableStateOf<String?>(null) }

    fun promptSectionUnlock(section: SensitiveSection) {
        val activity = context.findFragmentActivity() ?: return
        val sectionTitle = context.getString(section.titleRes)
        sectionAuthError = null
        BiometricPromptHelper.launchBiometricPrompt(
            activity = activity,
            title = context.getString(R.string.biometric_prompt_title),
            subtitle = context.getString(R.string.biometric_prompt_section_subtitle, sectionTitle),
            onPromptVisibilityChanged = { active ->
                profileViewModel.setBiometricPromptActive(active)
            },
            onSuccess = {
                sectionAuthError = null
                profileViewModel.unlockSection(section)
            },
            onError = { message, _ ->
                sectionAuthError = message
                profileViewModel.refreshBiometricAvailability()
            }
        )
    }

    LaunchedEffect(lockedSection) {
        if (lockedSection != null) {
            profileViewModel.refreshBiometricAvailability()
            if (BiometricPromptHelper.checkBiometricAvailability(context) == BiometricAvailability.READY) {
                promptSectionUnlock(lockedSection)
            }
        }
    }

    // Hide bottom bar when inside a sub-screen like habits or quick action detail
    val isBottomBarVisible = currentRoute in Screen.bottomNavItems.map { it.route }

    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val primaryGold = MaterialTheme.colorScheme.primary

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isBottomBarVisible) {
                val navBarBg = if (isDark) {
                    androidx.compose.ui.graphics.Brush.verticalGradient(listOf(GlassDarkFillTop, GlassDarkFillBottom))
                } else {
                    androidx.compose.ui.graphics.Brush.verticalGradient(listOf(GlassLightFillTop, GlassLightFillBottom))
                }
                val navBarBorder = if (isDark) {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(GlassDarkBorderStart, GlassDarkBorderEnd),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f)
                    )
                } else {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(GlassLightBorderStart, GlassLightBorderEnd),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f)
                    )
                }
                val navBarShadow = if (isDark) GlassDarkShadow else GlassLightShadow

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (currentRoute == Screen.Home.route || currentRoute == Screen.Analytics.route) {
                        AdBannerBar(applySystemBottomInset = false)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 8.dp,
                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                spotColor = navBarShadow,
                                ambientColor = navBarShadow
                            )
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(navBarBg)
                            .border(
                                width = 1.dp,
                                brush = navBarBorder,
                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                            )
                    ) {
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            windowInsets = NavigationBarDefaults.windowInsets
                        ) {
                            Screen.bottomNavItems.forEach { screen ->
                                val isSelected = currentRoute == screen.route
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        if (currentRoute != screen.route) {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        if (screen.icon != null) {
                                            Icon(
                                                imageVector = screen.icon,
                                                contentDescription = stringResource(screen.titleRes)
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(screen.titleRes),
                                            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF1A1A1A),
                                        selectedTextColor = if (isDark) primaryGold else PrimaryGoldDark,
                                        indicatorColor = PrimaryGold,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        com.ironmind.shayed.app.ui.components.AppBackground {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            ) {
            // Core Bottom Navigation Tabs
            composable(Screen.Home.route) {
                HomeScreen(
                    homeViewModel = homeViewModel,
                    onNavigateTo = { actionId ->
                        navController.navigate(actionId)
                    }
                )
            }
            composable(Screen.Analytics.route) {
                AnalyticsScreen()
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    viewModel = profileViewModel,
                    onNavigateToActions = { navController.navigate("actions") },
                    onNavigateToFaith = { navController.navigate("faith") },
                    onNavigateToRewards = { navController.navigate("rewards") },
                    onNavigateToGoals = { navController.navigate("goals") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToReminders = { navController.navigate("focus_timer") },
                    onNavigateToLearning = { navController.navigate("learning") },
                    onNavigateToAffirmations = { navController.navigate("affirmations") },
                    onNavigateToPrivacy = { navController.navigate("privacy") },
                    onNavigateToTerms = { navController.navigate("terms") }
                )
            }
            composable("rewards") {
                RewardsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("actions") {
                ActionsScreen(
                    viewModel = actionsViewModel,
                    onNavigateToTool = { route -> navController.navigate(route) },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Quick Action Destinations
            composable("faith") {
                FaithScreen(
                    viewModel = faithViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("habits") {
                HabitTrackerScreen(
                    viewModel = habitViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("focus_timer") {
                FocusTimerScreen(
                    viewModel = focusViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("nofap_tracker") {
                SelfControlTrackerScreen(
                    viewModel = selfControlViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenEmergencyFlow = { navController.navigate("emergency_urge") }
                )
            }
            composable("emergency_urge") {
                val selfControlState by selfControlViewModel.uiState.collectAsState()
                EmergencyUrgeScreen(
                    trustedContactName = selfControlState.trustedContactName,
                    trustedContactPhone = selfControlState.trustedContactPhone,
                    onCompleteFlow = {
                        selfControlViewModel.logEmergencySurfResolved()
                        navController.popBackStack()
                    },
                    onCancelFlow = { navController.popBackStack() }
                )
            }
            composable("challenges") {
                ChallengesScreen(
                    viewModel = challengesViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("routine") {
                RoutinePlannerScreen(
                    viewModel = routineViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("goals") {
                GoalsScreen(
                    viewModel = goalsViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("journal") {
                JournalScreen(
                    viewModel = journalViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("learning") {
                LearningScreen(
                    viewModel = learningViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("affirmations") {
                DailyAffirmationsScreen(
                    viewModel = dailyAffirmationsViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("settings") {
                SettingsScreen(
                    viewModel = profileViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onDataWiped = onDataWiped
                )
            }
            composable("terms") {
                TermsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("privacy") {
                PrivacyPolicyScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

            if (lockedSection != null) {
                val sectionName = stringResource(lockedSection.titleRes)
                BiometricLockScreen(
                    title = stringResource(R.string.biometric_section_locked_title, sectionName),
                    subtitle = stringResource(R.string.biometric_section_locked_desc),
                    availability = profileUiState.biometricAvailability,
                    statusMessage = sectionAuthError,
                    onUnlockClick = { promptSectionUnlock(lockedSection) },
                    onOpenSecuritySettings = {
                        profileViewModel.setBiometricPromptActive(true)
                        BiometricPromptHelper.openBiometricEnrollSettings(context)
                    },
                    onGoBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                )
            }
        }
    }
}

