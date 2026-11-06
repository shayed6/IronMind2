package com.ironmind.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ironmind.app.R
import com.ironmind.app.navigation.Screen
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.HabitViewModel
import com.ironmind.app.ui.viewmodel.HomeViewModel
import com.ironmind.app.ui.viewmodel.SelfControlViewModel
import com.ironmind.app.ui.viewmodel.RoutinePlannerViewModel
import com.ironmind.app.ui.viewmodel.GoalsViewModel
import com.ironmind.app.ui.viewmodel.FocusViewModel
import com.ironmind.app.ui.viewmodel.JournalViewModel
import com.ironmind.app.ui.viewmodel.ChallengesViewModel
import com.ironmind.app.ui.viewmodel.LearningViewModel
import com.ironmind.app.ui.viewmodel.ProfileViewModel
import com.ironmind.app.ui.viewmodel.ActionsViewModel

@Composable
fun MainContainerScreen(
    onReplayOnboarding: () -> Unit,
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
    actionsViewModel: ActionsViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Hide bottom bar when inside a sub-screen like habits or quick action detail
    val isBottomBarVisible = currentRoute in Screen.bottomNavItems.map { it.route }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isBottomBarVisible) {
                NavigationBar(
                    containerColor = SurfaceDark,
                    tonalElevation = 8.dp,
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
                                Text(text = stringResource(screen.titleRes))
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BackgroundDark,
                                selectedTextColor = PrimaryGold,
                                indicatorColor = PrimaryGold,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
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
                    onNavigateToRewards = { navController.navigate("rewards") },
                    onNavigateToGoals = { navController.navigate("goals") },
                    onNavigateToSettings = { navController.navigate("settings") },
                    onNavigateToReminders = { navController.navigate("focus_timer") },
                    onNavigateToLearning = { navController.navigate("learning") },
                    onNavigateToPrivacy = { navController.navigate("privacy") },
                    onNavigateToTerms = { navController.navigate("terms") },
                    onReplayOnboarding = onReplayOnboarding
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
            composable("settings") {
                SettingsScreen(
                    viewModel = profileViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onDataWiped = onReplayOnboarding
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
    }
}
