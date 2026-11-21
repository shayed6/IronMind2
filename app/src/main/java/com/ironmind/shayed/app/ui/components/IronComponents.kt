package com.ironmind.shayed.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.ui.theme.*

/**
 * AppBackground: The signature Finora light theme background and dark theme background.
 * In Light theme: Soft diagonal gradient (top-left #F5F9FF to light sky-blue #D9E6FA toward middle/bottom)
 * with faint ambient radial glows (#FFFFFF at 60% and #C9DBF8 at 50%) rendered using DrawScope canvas (zero blur, optimal performance).
 * In Dark theme: Deep glossy obsidian palette.
 */
@Composable
fun AppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight

    Box(modifier = modifier.fillMaxSize()) {
        if (isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        } else {
            // Light Theme: Diagonal gradient (#F5F9FF -> #D9E6FA) + subtle radial blue & white ambient glows
            Canvas(modifier = Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height

                // Base diagonal gradient
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(BgGradientStartLight, BgGradientEndLight),
                        start = androidx.compose.ui.geometry.Offset(0f, 0f),
                        end = androidx.compose.ui.geometry.Offset(width, height)
                    )
                )

                // Top-left faint white glow (#FFFFFF @ 60% alpha)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BgGlowWhite.copy(alpha = 0.60f),
                            BgGlowWhite.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.15f),
                        radius = width * 0.65f
                    )
                )

                // Center-right soft sky-blue glow (#C9DBF8 @ 50% alpha)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BgGlowBlue.copy(alpha = 0.50f),
                            BgGlowBlue.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = androidx.compose.ui.geometry.Offset(width * 0.85f, height * 0.55f),
                        radius = width * 0.70f
                    )
                )
            }
        }

        content()
    }
}

/**
 * GlassCardDefaults: Provides theme-aware tokens for GlassCard (fills, borders, shadows, glows).
 */
object GlassCardDefaults {
    @Composable
    @ReadOnlyComposable
    fun fillGradient(isDark: Boolean, isPressed: Boolean = false): Brush {
        return if (isDark) {
            if (isPressed) {
                Brush.verticalGradient(listOf(GlassDarkPressedFill, GlassDarkPressedFill))
            } else {
                Brush.verticalGradient(listOf(GlassDarkFillTop, GlassDarkFillBottom))
            }
        } else {
            if (isPressed) {
                Brush.verticalGradient(listOf(GlassLightPressedFill, GlassLightPressedFill))
            } else {
                Brush.verticalGradient(listOf(GlassLightFillTop, GlassLightFillBottom))
            }
        }
    }

    @Composable
    @ReadOnlyComposable
    fun borderBrush(isDark: Boolean, hasGoldGlow: Boolean = false): Brush {
        return if (hasGoldGlow) {
            Brush.linearGradient(
                colors = listOf(
                    PrimaryGold.copy(alpha = 0.85f),
                    PrimaryGold.copy(alpha = 0.40f),
                    PrimaryGold.copy(alpha = 0.20f)
                ),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else if (isDark) {
            Brush.linearGradient(
                colors = listOf(GlassDarkBorderStart, GlassDarkBorderEnd),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(GlassLightBorderStart, GlassLightBorderEnd),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    @Composable
    @ReadOnlyComposable
    fun shadowColor(isDark: Boolean, hasGoldGlow: Boolean = false, isPressed: Boolean = false): Color {
        return if (hasGoldGlow || (isPressed && !isDark)) {
            PrimaryGold.copy(alpha = if (isDark) 0.22f else 0.20f)
        } else if (isDark) {
            GlassDarkShadow
        } else {
            GlassLightShadow
        }
    }
}

/**
 * GlassCard: The core unified glass card composable for both Light and Dark themes.
 * In Light theme: soft vertical gradient (#FFFFFF @ 85% -> #E3EEFC @ 90%), 1dp gradient border
 * (#FFFFFF top-left -> #B9D0F2 bottom-right), soft blue-tinted shadow (#2B5BA8 @ 12%), top white sheen,
 * and gold glow on pressed.
 * In Dark theme: gradient (#1B1B1F -> #121214), 1dp gradient border (#3A3A40 -> #B99A62 @ 40%),
 * and gold glow on pressed.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    hasGoldGlow: Boolean = false,
    shape: Shape = RoundedCornerShape(20.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val primaryGold = MaterialTheme.colorScheme.primary

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_card_press_anim"
    )

    val fillGradient = GlassCardDefaults.fillGradient(isDark = isDark, isPressed = isPressed && onClick != null)
    val borderBrush = GlassCardDefaults.borderBrush(isDark = isDark, hasGoldGlow = hasGoldGlow)
    val shadowColor = GlassCardDefaults.shadowColor(isDark = isDark, hasGoldGlow = hasGoldGlow, isPressed = isPressed && onClick != null)
    val elevation = if (isDark) 4.dp else 5.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(pressScale)
            .shadow(elevation = elevation, shape = shape, spotColor = shadowColor, ambientColor = shadowColor)
            .clip(shape)
            .background(fillGradient)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(color = primaryGold.copy(alpha = 0.2f)),
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        // Soft top highlight line (glass sheen effect)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.95f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * 1. IronCard: Premium glossy card built on GlassCard.
 */
@Composable
fun IronCard(
    modifier: Modifier = Modifier,
    hasGoldGlow: Boolean = false,
    shape: Shape = RoundedCornerShape(20.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCard(
        modifier = modifier,
        hasGoldGlow = hasGoldGlow,
        shape = shape,
        onClick = onClick,
        contentPadding = contentPadding,
        content = content
    )
}



/**
 * 2. GoldButton: Primary glossy button with subtle gold gradient, glass highlight, and press feedback.
 */
@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val primaryGold = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_press_anim"
    )

    val buttonShape = RoundedCornerShape(18.dp)
    // Gold filled button: stays rich gold with dark text (#1A1A1A) in both themes
    val buttonBrush = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(
                PrimaryGold,
                if (isDark) PrimaryGold.copy(alpha = 0.88f) else Color(0xFFE5A800)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    val contentColor = if (enabled) {
        Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .scale(scale)
            .shadow(
                elevation = if (enabled) 4.dp else 0.dp,
                shape = buttonShape,
                spotColor = PrimaryGold.copy(alpha = 0.35f)
            )
            .clip(buttonShape)
            .background(buttonBrush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.45f else 0.1f),
                        Color.Transparent
                    )
                ),
                shape = buttonShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.3f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Top edge sheen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = contentColor
                )
            )
        }
    }
}

/**
 * 3. OutlinedGoldButton: Elegant bordered button with subtle gradient sheen.
 */
@Composable
fun OutlinedGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val primaryGold = MaterialTheme.colorScheme.primary
    val buttonShape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "outlined_press_anim"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .scale(scale)
            .clip(buttonShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        primaryGold.copy(alpha = if (enabled) 0.08f else 0.02f),
                        primaryGold.copy(alpha = if (enabled) 0.02f else 0f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryGold.copy(alpha = if (enabled) 0.85f else 0.2f),
                        primaryGold.copy(alpha = if (enabled) 0.4f else 0.1f)
                    )
                ),
                shape = buttonShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = primaryGold.copy(alpha = 0.2f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = if (enabled) primaryGold else MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

/**
 * 4. ProgressRing: Custom circular progress ring in gold with smooth animation and soft outer glow.
 */
@Composable
fun ProgressRing(
    progress: Float, // 0f to 1f
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    strokeWidth: Dp = 10.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    centerContent: @Composable () -> Unit = {}
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "progress_ring_anim"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()

            // Subtle glow backdrop
            drawCircle(
                color = progressColor.copy(alpha = 0.08f),
                radius = (this.size.minDimension / 2f) - (strokePx / 2f)
            )

            // Draw track
            drawCircle(
                color = trackColor,
                style = Stroke(width = strokePx)
            )

            // Draw progress arc with gradient feel
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        centerContent()
    }
}

/**
 * 5. SectionHeader: Clean header with title and optional action/subtitle.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            if (actionText != null && onActionClick != null) {
                TextButton(onClick = onActionClick) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

/**
 * 6. StatTile: Metric tile with icon, title, value, and optional unit.
 */
@Composable
fun StatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: ImageVector? = null,
    isHighlighted: Boolean = false
) {
    val primaryGold = MaterialTheme.colorScheme.primary

    IronCard(
        modifier = modifier,
        hasGoldGlow = isHighlighted,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isHighlighted) primaryGold else GoldSoft,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = if (isHighlighted) primaryGold else MaterialTheme.colorScheme.onBackground
                    )
                )
                if (unit != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * 7. TagChip: Rounded tag pill with glossy finish.
 */
@Composable
fun TagChip(
    text: String,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val primaryGold = MaterialTheme.colorScheme.primary
    val chipShape = RoundedCornerShape(16.dp)
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight

    val backgroundBrush = if (isSelected) {
        Brush.verticalGradient(
            colors = listOf(
                PrimaryGold,
                if (isDark) PrimaryGold.copy(alpha = 0.85f) else Color(0xFFE5A800)
            )
        )
    } else {
        if (isDark) {
            Brush.verticalGradient(listOf(GlassDarkFillTop, GlassDarkFillBottom))
        } else {
            Brush.verticalGradient(listOf(GlassLightFillTop, GlassLightFillBottom))
        }
    }

    val borderBrush = if (isSelected) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Transparent))
    } else {
        if (isDark) {
            Brush.linearGradient(
                listOf(GlassDarkBorderStart, GlassDarkBorderEnd),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                listOf(GlassLightBorderStart, GlassLightBorderEnd),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val chipShadow = if (isSelected) {
        PrimaryGold.copy(alpha = if (isDark) 0.25f else 0.20f)
    } else {
        if (isDark) GlassDarkShadow else GlassLightShadow
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isSelected) 3.dp else 1.5.dp,
                shape = chipShape,
                spotColor = chipShadow,
                ambientColor = chipShadow
            )
            .clip(chipShape)
            .background(backgroundBrush)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = chipShape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isSelected) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

/**
 * 8. EmptyState: Clean centered icon, title, and message for empty views.
 */
@Composable
fun EmptyState(
    title: String,
    message: String = "",
    description: String = message,
    icon: ImageVector = Icons.AutoMirrored.Filled.ArrowBack,
    modifier: Modifier = Modifier,
    actionButton: @Composable (() -> Unit)? = null
) {
    val displayMessage = if (message.isNotBlank()) message else description
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = displayMessage,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            ),
            textAlign = TextAlign.Center
        )

        if (actionButton != null) {
            Spacer(modifier = Modifier.height(6.dp))
            actionButton()
        }
    }
}

/**
 * 9. AppTopBar: Top app bar supporting adaptive back icon, title, and optional actions.
 * In Light theme: deep navy gradient #0B1F4B -> #10285E with white title & white icons.
 * In Dark theme: deep dark bar with gold/white accents.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight

    val barBackground = if (isDark) {
        Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    } else {
        Brush.horizontalGradient(listOf(NavyHeaderStart, NavyHeaderEnd))
    }

    val contentColor = if (isDark) MaterialTheme.colorScheme.onBackground else Color.White

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(barBackground)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                )
            },
            navigationIcon = {
                if (canNavigateBack) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = contentColor
                        )
                    }
                }
            },
            actions = actions,
            windowInsets = TopAppBarDefaults.windowInsets.union(
                WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
            ),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                navigationIconContentColor = contentColor,
                titleContentColor = contentColor,
                actionIconContentColor = contentColor
            )
        )
    }
}

/**
 * 10. WarningNoticeCard: Amber-tinted notice card.
 * In Light theme: soft amber tint #FFF6E0, 1dp border #F0C36A, dark text.
 * In Dark theme: dark amber container with gold border and bright text.
 */
@Composable
fun WarningNoticeCard(
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Shield,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight

    val containerBg = if (isDark) Color(0xFF1E1408) else WarningCardBgLight
    val borderColor = if (isDark) PrimaryGold.copy(alpha = 0.5f) else WarningCardBorderLight
    val iconTint = if (isDark) PrimaryGold else PrimaryGoldDark

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(borderColor),
            width = 1.dp
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                content = content
            )
        }
    }
}

/**
 * 11. DangerZoneCard: Soft red danger/reset card.
 * In Light theme: soft red tint #FDECEC, 1dp border #F2B8B5, dark red text #9B1C1C.
 * In Dark theme: dark red container #200E10, border #E74C3C, light red text.
 */
@Composable
fun DangerZoneCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight

    val containerBg = if (isDark) Color(0xFF200E10) else DangerCardBgLight
    val borderColor = if (isDark) Color(0xFFE74C3C).copy(alpha = 0.4f) else DangerCardBorderLight

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(borderColor),
            width = 1.dp
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

