package com.ironmind.shayed.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Static Palette Base Values (Hardware/Raw)
val PaletteBlack = Color(0xFF0A0A0A)
val PaletteSurfaceDark = Color(0xFF141417)
val PaletteSurfaceVariantDark = Color(0xFF1F2024)

// Finora-inspired Light Palette: Soft sky-blue gradient + Deep Navy Header + Crisp White Cards
val BgGradientStartLight = Color(0xFFF5F9FF)   // Top-left almost white
val BgGradientEndLight = Color(0xFFD9E6FA)     // Light sky-blue toward middle/bottom
val BgGlowWhite = Color(0xFFFFFFFF)            // Faint radial glow at 60%
val BgGlowBlue = Color(0xFFC9DBF8)             // Faint radial blue glow at 50%

val NavyHeaderStart = Color(0xFF0B1F4B)        // Deep navy top app bar start
val NavyHeaderEnd = Color(0xFF10285E)          // Deep navy top app bar end

val SurfaceCardLight = Color(0xFFFFFFFF)       // Crisp white cards
val SurfaceInfoLight = Color(0xFFF0F5FD)       // Softly tinted notice cards
val CardBorderLight = Color(0xFFE3EAF6)        // Subtle card border
val CardShadowLight = Color(0x180B1F4B)        // Layered blue-grey soft shadow

// Glass Styling Tokens (Separate Light and Dark Values)
// Light Theme Glass
val GlassLightFillTop = Color(0xD9FFFFFF)      // #FFFFFF at ~85% opacity
val GlassLightFillBottom = Color(0xE6E3EEFC)   // #E3EEFC at ~90% opacity
val GlassLightBorderStart = Color(0xFFFFFFFF)  // Top-left border #FFFFFF
val GlassLightBorderEnd = Color(0xFFB9D0F2)    // Bottom-right border #B9D0F2
val GlassLightShadow = Color(0x1F2B5BA8)       // Soft blue-tinted shadow (#2B5BA8 at ~12% alpha)
val GlassLightPressedFill = Color(0xFFD6E6FB)  // Pressed state slightly darker tint
val GlassLightIconBg = Color(0xFFEAF2FF)       // Light blue-white circle (#EAF2FF)
val GlassLightIconBorder = Color(0xFFCFE0F7)   // Thin border (#CFE0F7)

// Dark Theme Glass
val GlassDarkFillTop = Color(0xFF1B1B1F)       // Dark glass top gradient
val GlassDarkFillBottom = Color(0xFF121214)    // Dark glass bottom gradient
val GlassDarkBorderStart = Color(0xFF3A3A40)   // Dark glass border top-left
val GlassDarkBorderEnd = Color(0x66B99A62)     // #B99A62 at 40% alpha bottom-right
val GlassDarkShadow = Color(0x73000000)        // Deep dark shadow
val GlassDarkPressedFill = Color(0xFF24242A)   // Dark pressed state
val GlassDarkIconBg = Color(0xFF222328)        // Dark icon container circle
val GlassDarkIconBorder = Color(0x33B99A62)    // Dark icon container border

// Warning and Danger Cards in Light theme
val WarningCardBgLight = Color(0xFFFFF6E0)
val WarningCardBorderLight = Color(0xFFF0C36A)
val WarningCardTextLight = Color(0xFF4A3400)

val DangerCardBgLight = Color(0xFFFDECEC)
val DangerCardBorderLight = Color(0xFFF2B8B5)
val DangerCardTextLight = Color(0xFF9B1C1C)

// Gold Accents
val PrimaryGold = Color(0xFFF5B800)            // Bright gold for dark surfaces & highlights
val PrimaryGoldDark = Color(0xFFB7791F)        // Deep amber for text and thin accents on white
val GoldSoft = Color(0xFFB99A62)
val Silver = Color(0xFFD9D9D9)
val SilverDark = Color(0xFF5B6B8C)

// Text Colors (Static definitions)
val TextPrimaryDark = Color(0xFFF2F2F2)
val TextSecondaryDark = Color(0xFFA8A8A8)
val TextPrimaryLight = Color(0xFF0F1E3D)       // Primary dark navy on light surfaces
val TextSecondaryLight = Color(0xFF5B6B8C)     // Secondary muted slate-blue on light surfaces
val TextHintLight = Color(0xFF8A97B3)          // Subtle hint text on light surfaces

// Status colors
val SuccessGreen = Color(0xFF2ECC71)
val ErrorSubtle = Color(0xFFE5484D)
val ErrorRed = Color(0xFFE5484D)
val AccentAmber = Color(0xFFF5B800)
val AccentGreen = Color(0xFF2ECC71)
val AccentRed = Color(0xFFE5484D)

// Accent borders and gradients
val CardStrokeGold = Color(0x33F5B800)
val CardStrokeNeutral = Color(0x1AD9D9D9)
val SurfaceBorder = Color(0x33F5B800)
val SurfaceOverlay = Color(0x8016161A)
val BorderGoldMuted = Color(0x33F5B800)

// Theme-aware tokens: automatically resolve dynamically according to active MaterialTheme.colorScheme!
val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val TextWhite: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface

val TextMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

val BackgroundDark: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background

val SurfaceDark: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surface

val SurfaceVariantDark: Color
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.surfaceVariant

