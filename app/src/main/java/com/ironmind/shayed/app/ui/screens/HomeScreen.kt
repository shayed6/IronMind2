package com.ironmind.shayed.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.os.Build
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.ironmind.shayed.app.service.security.findFragmentActivity
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.AppLanguage
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.DaySummary
import com.ironmind.shayed.app.ui.viewmodel.HomeViewModel
import com.ironmind.shayed.app.util.LevelBadgeArtwork
import com.ironmind.shayed.app.util.LevelBadgeRules
import com.ironmind.shayed.app.util.locale.currentAppLanguage
import com.ironmind.shayed.app.util.locale.currentAppLocale
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class QuickActionItem(
    val id: String,
    val titleRes: Int,
    val icon: ImageVector,
    val isHighlighted: Boolean = false
)

@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    onNavigateTo: (route: String) -> Unit
) {
    val uiState by homeViewModel.uiState.collectAsState()
    val activeActionIds by homeViewModel.homeQuickActions.collectAsState()

    val allQuickActions = remember {
        listOf(
            QuickActionItem("habits", R.string.action_habits, Icons.Default.CheckCircle, isHighlighted = true),
            QuickActionItem("focus_timer", R.string.action_focus_timer, Icons.Default.Timer),
            QuickActionItem("nofap_tracker", R.string.self_control_tracker_title, Icons.Default.Shield, isHighlighted = true),
            QuickActionItem("faith", R.string.faith_feature_title, Icons.Default.SelfImprovement, isHighlighted = true),
            QuickActionItem("challenges", R.string.action_challenges, Icons.Default.EmojiEvents),
            QuickActionItem("routine", R.string.action_routine, Icons.Default.FormatListBulleted),
            QuickActionItem("goals", R.string.action_goals, Icons.Default.Flag),
            QuickActionItem("journal", R.string.action_journal, Icons.Default.EditNote),
            QuickActionItem("learning", R.string.action_learning, Icons.Default.MenuBook),
            QuickActionItem("affirmations", R.string.action_affirmations, Icons.Default.FormatQuote)
        )
    }

    val displayedActions = remember(activeActionIds) {
        activeActionIds.mapNotNull { id -> allQuickActions.find { it.id == id } }
    }

    val currentTier = LevelBadgeRules.getTierForLevel(uiState.currentLevel)
    val appLocale = currentAppLocale()
    val isBangla = currentAppLanguage() == AppLanguage.BANGLA

    // Time-based greeting ("Good morning / afternoon / evening, Comrade")
    val greetingRes = remember {
        val hour = LocalTime.now().hour
        when (hour) {
            in 5..11 -> R.string.home_greeting_morning
            in 12..16 -> R.string.home_greeting_afternoon
            else -> R.string.home_greeting_evening
        }
    }

    // Locale-aware date string (e.g., "Sat, Nov 7" or Bangla equivalent)
    val todayDateString = remember(uiState.selectedDate, appLocale) {
        val formatter = DateTimeFormatter.ofPattern("EEE, MMM d", appLocale)
        uiState.selectedDate.format(formatter)
    }

    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val primaryGold = MaterialTheme.colorScheme.primary
    var selectedStreakDayIndex by remember { mutableIntStateOf(6) }
    val view = LocalView.current

    if (!view.isInEditMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        DisposableEffect(isDark) {
            val window = view.context.findFragmentActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = !isDark
            onDispose {
                controller?.isAppearanceLightStatusBars = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ==========================================
        // 1. TOP HEADER WITH TIME-BASED GREETING & TODAY TITLE
        // ==========================================
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(greetingRes),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = primaryGold,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (uiState.selectedDate == LocalDate.now()) {
                            stringResource(R.string.home_title_today)
                        } else {
                            todayDateString
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground,
                            letterSpacing = 0.5.sp
                        )
                    )
                    Text(
                        text = todayDateString,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                // Level Badge Pill (Glass)
                val badgeBg = if (isDark) {
                    Brush.verticalGradient(listOf(GlassDarkFillTop, GlassDarkFillBottom))
                } else {
                    Brush.verticalGradient(listOf(GlassLightFillTop, GlassLightFillBottom))
                }
                val badgeBorder = if (isDark) {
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
                val badgeShadow = if (isDark) GlassDarkShadow else GlassLightShadow

                Box(
                    modifier = Modifier
                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = badgeShadow, ambientColor = badgeShadow)
                        .clip(RoundedCornerShape(20.dp))
                        .background(badgeBg)
                        .border(1.dp, badgeBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LevelBadgeArtwork(tier = currentTier, size = 18.dp, showGlow = false)
                        Text(
                            text = "${stringResource(R.string.challenges_level_label)} ${uiState.currentLevel} • ${if (isBangla) currentTier.nameBn else currentTier.nameEn}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = currentTier.primaryColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }
        }

        // ==========================================
        // 2. HORIZONTAL WEEK STRIP (Sun to Sat) WITH SWIPE SUPPORT
        // ==========================================
        var totalDrag by remember { mutableFloatStateOf(0f) }
        val draggableState = rememberDraggableState { delta ->
            totalDrag += delta
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (totalDrag > 80f) {
                            homeViewModel.previousWeek()
                        } else if (totalDrag < -80f) {
                            homeViewModel.nextWeek()
                        }
                        totalDrag = 0f
                    }
                )
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { homeViewModel.previousWeek() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous Week",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Week range label (e.g., Nov 1 - Nov 7)
                    val weekRangeText = remember(uiState.weekStartDate, appLocale) {
                        val fmt = DateTimeFormatter.ofPattern("MMM d", appLocale)
                        "${uiState.weekStartDate.format(fmt)} – ${uiState.weekStartDate.plusDays(6).format(fmt)}"
                    }
                    Text(
                        text = weekRangeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    IconButton(
                        onClick = { homeViewModel.nextWeek() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next Week",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 7 Days: Sun to Sat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.weekDays.forEach { daySummary ->
                        val isSelected = daySummary.date == uiState.selectedDate
                        WeekDayChip(
                            daySummary = daySummary,
                            isSelected = isSelected,
                            locale = appLocale,
                            onClick = { homeViewModel.selectDate(daySummary.date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Future day view-only hint
        if (uiState.selectedDate.isAfter(LocalDate.now())) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.home_future_day_hint),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        // ==========================================
        // 3. PROGRESS CARD FOR SELECTED DAY
        // ==========================================
        IronCard(hasGoldGlow = true) {
            Text(
                text = stringResource(R.string.home_todays_progress).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = primaryGold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Ring Percentage with Glow
                ProgressRing(
                    progress = uiState.todayProgressPercent / 100f,
                    size = 120.dp,
                    strokeWidth = 9.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${uiState.todayProgressPercent.toInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Text(
                            text = if (uiState.selectedDate == LocalDate.now()) "Daily" else todayDateString,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = GoldSoft,
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Checklist Items
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Item 1: Daily Habits
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (uiState.habitsCompleted > 0) SuccessGreen else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.habitsCompleted > 0) {
                                Icon(Icons.Default.Check, null, tint = BackgroundDark, modifier = Modifier.size(12.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_item_daily_habits),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Text(
                                text = stringResource(R.string.home_item_habits_done, uiState.habitsCompleted, uiState.habitsTotal.coerceAtLeast(1)),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    // Item 2: Focus Time
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(primaryGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Check, null, tint = BackgroundDark, modifier = Modifier.size(12.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_item_focus_time),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Text(
                                text = stringResource(R.string.home_item_focus_done, uiState.focusMinutesDone, uiState.focusMinutesTarget),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    // Item 3: Self-Control Check
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (uiState.isSelfControlCleanToday) SuccessGreen else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.isSelfControlCleanToday) {
                                Icon(Icons.Default.Check, null, tint = BackgroundDark, modifier = Modifier.size(12.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_item_self_control),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            Text(
                                text = stringResource(R.string.home_item_clean_today),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }
                }
            }
        }

        // ==========================================
        // 4. SELECTED DAY'S HABITS LIST (Interactive or View-Only)
        // ==========================================
        if (uiState.selectedDateHabits.isNotEmpty()) {
            IronCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_selected_day_habits, todayDateString),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )

                    Text(
                        text = "${uiState.habitsCompleted}/${uiState.habitsTotal}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = primaryGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val isFuture = uiState.selectedDate.isAfter(LocalDate.now())
                val rowBg = if (isDark) {
                    Brush.verticalGradient(listOf(GlassDarkFillTop.copy(alpha = 0.5f), GlassDarkFillBottom.copy(alpha = 0.5f)))
                } else {
                    Brush.verticalGradient(listOf(GlassLightFillTop.copy(alpha = 0.6f), GlassLightFillBottom.copy(alpha = 0.6f)))
                }
                val rowBorder = if (isDark) GlassDarkBorderStart.copy(alpha = 0.4f) else GlassLightBorderEnd.copy(alpha = 0.6f)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.selectedDateHabits.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(rowBg)
                                .border(1.dp, rowBorder, RoundedCornerShape(14.dp))
                                .then(
                                    if (!isFuture) {
                                        Modifier.clickable { homeViewModel.toggleHabitOnSelectedDate(item.habit.id) }
                                    } else Modifier
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.habit.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )

                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.isDone) SuccessGreen else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        1.dp,
                                        if (item.isDone) SuccessGreen else MaterialTheme.colorScheme.outlineVariant,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.isDone) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = BackgroundDark,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================================
        // 5. DYNAMIC QUICK ACTION GRID (Glossy Cards)
        // ==========================================
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.actions_quick_header),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                val customizeBorder = if (isDark) GlassDarkBorderStart else GlassLightBorderEnd
                val customizeBg = if (isDark) GlassDarkFillTop.copy(alpha = 0.6f) else GlassLightFillBottom
                val customizeTint = if (isDark) PrimaryGold else PrimaryGoldDark

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(customizeBg)
                        .border(1.dp, customizeBorder, RoundedCornerShape(12.dp))
                        .clickable { onNavigateTo("actions") }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = customizeTint,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.actions_customize_btn),
                            color = customizeTint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (displayedActions.isEmpty()) {
                IronCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = GoldSoft,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.home_actions_empty_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )

                        Text(
                            text = stringResource(R.string.home_actions_empty_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        GoldButton(
                            text = stringResource(R.string.home_btn_customize_actions),
                            onClick = { onNavigateTo("actions") }
                        )
                    }
                }
            } else {
                val rows = displayedActions.chunked(2)
                rows.forEach { rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowActions.forEach { action ->
                            val title = stringResource(action.titleRes)
                            val iconCircleBg = if (isDark) GlassDarkIconBg else GlassLightIconBg
                            val iconCircleBorder = if (isDark) GlassDarkIconBorder else GlassLightIconBorder
                            val iconTint = if (isDark) PrimaryGold else PrimaryGoldDark

                            GlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(76.dp),
                                hasGoldGlow = false, // One consistent glass style for all tiles
                                shape = RoundedCornerShape(20.dp),
                                onClick = { onNavigateTo(action.id) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(iconCircleBg)
                                            .border(1.dp, iconCircleBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = title,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (rowActions.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // ==========================================
        // 5B. WEEKLY CONSISTENCY STREAK (Last 7 Days)
        // ==========================================
        if (uiState.lastSevenDaysConsistency.isNotEmpty()) {
            WeeklyConsistencyStreakCard(
                points = uiState.lastSevenDaysConsistency,
                streakDays = uiState.weeklyConsistencyStreakDays,
                averagePercent = uiState.weeklyAveragePercent,
                selectedIndex = selectedStreakDayIndex,
                onSelectDay = { index -> selectedStreakDayIndex = index },
                appLocale = appLocale
            )
        }

        // ==========================================
        // 6. MOTIVATIONAL CARD (Daily Affirmation)
        // ==========================================
        val featuredQuote = uiState.featuredAffirmation
        IronCard(
            hasGoldGlow = featuredQuote?.isFavorite == true,
            onClick = { onNavigateTo("affirmations") },
            modifier = Modifier.testTag("home_affirmation_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(primaryGold.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = null,
                        tint = primaryGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (featuredQuote != null) "“${featuredQuote.quote}”" else stringResource(R.string.home_quote),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        )
                    )
                    if (featuredQuote != null && featuredQuote.author.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "— ${featuredQuote.author}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = primaryGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    } else {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.affirmations_manage_hint),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = stringResource(R.string.affirmations_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * WeekDayChip: Rounded day chip (Sun to Sat) with day name and date number.
 * Highlighted in gold for Today or selected day.
 * Shows a filled ring or check when all habits for that day are done.
 */
@Composable
fun WeekDayChip(
    daySummary: DaySummary,
    isSelected: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryGold = MaterialTheme.colorScheme.primary
    val chipShape = RoundedCornerShape(18.dp)
    val isToday = daySummary.isToday

    // Day letter/name (e.g., S, M, T, W, T, F, S or Sun, Mon)
    val dayName = remember(daySummary.date, locale) {
        val fmt = DateTimeFormatter.ofPattern("EEE", locale)
        daySummary.date.format(fmt).take(3)
    }

    val dateNumber = remember(daySummary.date) {
        daySummary.date.dayOfMonth.toString()
    }

    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight

    val backgroundBrush = when {
        isSelected -> Brush.verticalGradient(
            colors = listOf(
                PrimaryGold,
                if (isDark) PrimaryGold.copy(alpha = 0.85f) else Color(0xFFE5A800)
            )
        )
        isToday -> Brush.verticalGradient(
            colors = listOf(
                if (isDark) PrimaryGold.copy(alpha = 0.22f) else WarningCardBgLight,
                if (isDark) PrimaryGold.copy(alpha = 0.10f) else WarningCardBgLight
            )
        )
        else -> if (isDark) {
            Brush.verticalGradient(listOf(GlassDarkFillTop, GlassDarkFillBottom))
        } else {
            Brush.verticalGradient(listOf(GlassLightFillTop, GlassLightFillBottom))
        }
    }

    val borderBrush = when {
        isSelected -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.6f), Color.Transparent))
        isToday -> Brush.verticalGradient(listOf(PrimaryGold, if (isDark) PrimaryGold.copy(alpha = 0.4f) else WarningCardBorderLight))
        else -> if (isDark) {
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

    val textColor = when {
        isSelected -> Color(0xFF1A1A1A)
        isToday -> if (isDark) PrimaryGold else PrimaryGoldDark
        else -> MaterialTheme.colorScheme.onSurface
    }

    val subTextColor = when {
        isSelected -> Color(0xFF1A1A1A).copy(alpha = 0.8f)
        isToday -> if (isDark) PrimaryGold else PrimaryGoldDark
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val chipShadow = when {
        isSelected || isToday -> PrimaryGold.copy(alpha = if (isDark) 0.25f else 0.20f)
        isDark -> GlassDarkShadow
        else -> GlassLightShadow
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isSelected || isToday) 3.dp else 2.dp,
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
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = dayName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = subTextColor
                )
            )

            Text(
                text = dateNumber,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = textColor
                )
            )

            // Status indicator: checkmark or filled dot when habits are done
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            daySummary.isCompleted -> SuccessGreen
                            daySummary.completedCount > 0 -> primaryGold
                            else -> Color.Transparent
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (daySummary.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = BackgroundDark,
                        modifier = Modifier.size(8.dp)
                    )
                }
            }
        }
    }
}
