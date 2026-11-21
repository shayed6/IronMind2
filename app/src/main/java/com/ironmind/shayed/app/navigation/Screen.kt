package com.ironmind.shayed.app.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.ironmind.shayed.app.R

sealed class Screen(
    val route: String,
    @StringRes val titleRes: Int = 0,
    val icon: ImageVector? = null
) {
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Main : Screen("main")

    // Bottom Navigation destinations
    object Home : Screen("home", R.string.nav_home, Icons.Default.Home)
    object Analytics : Screen("analytics", R.string.nav_analytics, Icons.Default.BarChart)
    object Rewards : Screen("rewards", R.string.nav_rewards, Icons.Default.CardGiftcard)
    object Profile : Screen("profile", R.string.nav_profile, Icons.Default.Person)

    companion object {
        val bottomNavItems = listOf(Home, Analytics, Profile)
    }
}
