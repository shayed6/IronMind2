package com.ironmind.shayed.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.ironmind.shayed.app.service.security.findFragmentActivity

// Strict design palette: Dark-first premium (Black + Gold + Silver)
private val IronMindDarkColorScheme = darkColorScheme(
    primary = PrimaryGold,
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFF1F2024),
    onPrimaryContainer = PrimaryGold,
    secondary = GoldSoft,
    onSecondary = Color(0xFF0A0A0A),
    tertiary = Silver,
    onTertiary = Color(0xFF0A0A0A),
    background = Color(0xFF0A0A0A),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF141417),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF1F2024),
    onSurfaceVariant = Color(0xFFA8A8A8),
    outline = CardStrokeGold,
    outlineVariant = Color(0xFF1F2024),
    error = ErrorSubtle,
    onError = Color.White
)

// Light premium palette: Soft sky-blue background + Deep Navy Header + Crisp White Cards
private val IronMindLightColorScheme = lightColorScheme(
    primary = PrimaryGoldDark,
    onPrimary = Color.Black,
    primaryContainer = SurfaceInfoLight,
    onPrimaryContainer = PrimaryGoldDark,
    secondary = PrimaryGoldDark,
    onSecondary = Color.Black,
    tertiary = SilverDark,
    onTertiary = Color.White,
    background = BgGradientStartLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceInfoLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = CardBorderLight,
    outlineVariant = CardBorderLight,
    error = ErrorSubtle,
    onError = Color.White
)

@Composable
fun IronMindTheme(
    appThemeSetting: String = "DARK", // "DARK", "LIGHT", "SYSTEM"
    content: @Composable () -> Unit
) {
    val darkTheme = when (appThemeSetting) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }

    val colorScheme: ColorScheme = if (darkTheme) IronMindDarkColorScheme else IronMindLightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findFragmentActivity()?.window
            if (window != null) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = if (darkTheme) PaletteBlack.toArgb() else NavyHeaderStart.toArgb()
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = if (darkTheme) PaletteSurfaceDark.toArgb() else SurfaceCardLight.toArgb()
                }
                val insetsController = WindowCompat.getInsetsController(window, view)
                // Both dark theme and deep navy light header require light status bar icons (white)
                insetsController.isAppearanceLightStatusBars = false
                // Navigation bar is light in light mode (so dark navigation buttons)
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

