package com.ironmind.shayed.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.service.FocusTimerService
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.FocusPreset
import com.ironmind.shayed.app.ui.viewmodel.FocusViewModel
import com.ironmind.shayed.app.util.locale.currentAppLocale
import java.time.format.DateTimeFormatter

@Composable
fun FocusTimerScreen(
    viewModel: FocusViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.focus_timer_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { viewModel.toggleReminderSettings(true) }) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.focus_reminder_settings_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                // Inspiring Quote Card (Only when timer is idle or paused)
                if (!uiState.isRunning) {
                    item {
                        IronCard(
                            modifier = Modifier.fillMaxWidth(),
                            hasGoldGlow = true
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "“${uiState.quote}”",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 20.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "— WARRIOR CODE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Preset Selector (Pomodoro 25/5, 50/10, Custom)
                if (!uiState.isRunning && !uiState.isPaused) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FocusPreset.values().forEach { preset ->
                                val isSelected = uiState.selectedPreset == preset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { viewModel.selectPreset(preset) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Category Selector Pills
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(uiState.availableCategories) { category ->
                                val isSelected = uiState.selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable { viewModel.selectCategory(category) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Big Circular Ring Timer
                item {
                    val progress = if (uiState.totalSeconds > 0) {
                        (uiState.remainingSeconds.toFloat() / uiState.totalSeconds.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    val animatedProgress by animateFloatAsState(
                        targetValue = progress,
                        animationSpec = tween(durationMillis = 500, easing = LinearEasing),
                        label = "timerProgress"
                    )

                    Box(
                        modifier = Modifier
                            .size(270.dp)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Canvas Circular Arc
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            // Background Track
                            drawCircle(
                                color = SurfaceBorder,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                            // Progress Arc
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(PrimaryGold, AccentAmber, PrimaryGold)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Center Digits & Category
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Mode / Category Badge
                            val modeLabel = if (uiState.timerMode == FocusTimerService.TimerMode.BREAK) {
                                stringResource(R.string.focus_break_mode)
                            } else {
                                uiState.selectedCategory.uppercase()
                            }

                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PrimaryGold,
                                    letterSpacing = 1.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Formatted MM:SS
                            val minutes = uiState.remainingSeconds / 60
                            val seconds = uiState.remainingSeconds % 60
                            val timeStr = String.format("%02d:%02d", minutes, seconds)

                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    letterSpacing = 2.sp
                                )
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Status subtitle
                            val statusText = when {
                                uiState.isRunning -> stringResource(R.string.focus_status_running)
                                uiState.isPaused -> stringResource(R.string.focus_status_paused)
                                else -> stringResource(R.string.focus_status_ready)
                            }

                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (uiState.isRunning) AccentGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                // Controls (Play / Pause / Stop)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.isRunning) {
                            // Pause Button
                            Button(
                                onClick = { viewModel.pauseTimer() },
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow, // Toggle icon
                                    contentDescription = stringResource(R.string.focus_btn_pause),
                                    tint = Color.Black,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(20.dp))
                            // Stop Button
                            IconButton(
                                onClick = { viewModel.stopTimer() },
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.focus_btn_stop),
                                    tint = AccentRed
                                )
                            }
                        } else if (uiState.isPaused) {
                            // Resume Button
                            Button(
                                onClick = { viewModel.resumeTimer() },
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.focus_btn_resume),
                                    tint = Color.Black,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(20.dp))
                            // Reset Button
                            IconButton(
                                onClick = { viewModel.stopTimer() },
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.focus_btn_reset),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            // Start Button (Big prominent gold button)
                            GoldButton(
                                text = stringResource(R.string.focus_btn_start),
                                onClick = { viewModel.startTimer() },
                                modifier = Modifier.fillMaxWidth(0.8f)
                            )
                        }
                    }
                }

                // Weekly Progress & Total Stats Tile
                item {
                    IronCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.focus_weekly_target_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${uiState.weeklyMinutes} / ${uiState.weeklyTargetMinutes} min",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Weekly Target Progress Bar
                            val weeklyProgress = (uiState.weeklyMinutes.toFloat() / uiState.weeklyTargetMinutes.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { weeklyProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outlineVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // 2-column Stat Grid: Total Hours & Total Sessions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.focus_stat_total_hours),
                                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = String.format("%.1f hrs", uiState.totalFocusHours),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.focus_stat_recent_sessions),
                                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${uiState.recentSessions.size} logged",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Sessions History List
                if (uiState.recentSessions.isNotEmpty()) {
                    item {
                        SectionHeader(title = stringResource(R.string.focus_history_title))
                    }

                    items(uiState.recentSessions.take(5)) { session ->
                        IronCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(PrimaryGold.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = PrimaryGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = session.category,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = session.startedAt.format(DateTimeFormatter.ofPattern("MMM dd, HH:mm", currentAppLocale())),
                                            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted)
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${session.actualMinutes} min",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryGold
                                        )
                                    )
                                    Text(
                                        text = "★".repeat(session.selfRating),
                                        style = MaterialTheme.typography.labelSmall.copy(color = AccentAmber)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }

            // Post-Session 1-5 Rating Dialog
            if (uiState.showRatingDialog && uiState.completedSummary != null) {
                FocusRatingDialog(
                    summary = uiState.completedSummary!!,
                    onSaveRating = { rating ->
                        viewModel.saveCompletedSession(rating)
                    }
                )
            }

            // Post-Session Summary Dialog
            if (uiState.completedSummary != null && !uiState.showRatingDialog) {
                FocusSessionSummaryDialog(
                    summary = uiState.completedSummary!!,
                    weeklyMinutes = uiState.weeklyMinutes,
                    weeklyTarget = uiState.weeklyTargetMinutes,
                    onDismiss = { viewModel.dismissSummary() },
                    onStartBreak = {
                        viewModel.dismissSummary()
                        viewModel.startBreak()
                    }
                )
            }

            // Reminders Settings Dialog
            if (uiState.showReminderSettings) {
                ReminderSettingsDialog(
                    viewModel = viewModel,
                    onDismiss = { viewModel.toggleReminderSettings(false) }
                )
            }
        }
    }
}

@Composable
fun FocusRatingDialog(
    summary: com.ironmind.shayed.app.ui.viewmodel.CompletedSessionSummary,
    onSaveRating: (Int) -> Unit
) {
    var selectedRating by remember { mutableStateOf(5) }

    AlertDialog(
        onDismissRequest = { /* Require rating submission */ },
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        title = {
            Text(
                text = stringResource(R.string.focus_rating_dialog_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.focus_rating_dialog_desc),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 1 to 5 Star Rating Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { selectedRating = star },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = if (star <= selectedRating) Icons.Default.Star else Icons.Default.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= selectedRating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.focus_btn_save_rating),
                onClick = { onSaveRating(selectedRating) }
            )
        }
    )
}

@Composable
fun FocusSessionSummaryDialog(
    summary: com.ironmind.shayed.app.ui.viewmodel.CompletedSessionSummary,
    weeklyMinutes: Int,
    weeklyTarget: Int,
    onDismiss: () -> Unit,
    onStartBreak: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.focus_summary_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Session metrics
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.focus_summary_duration_label),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = "${summary.actualMinutes} Minutes",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.focus_summary_category_label),
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                text = summary.category,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }

                // Motivational note
                Text(
                    text = "“Deep deliberate attention is the foundational currency of self-mastery.”",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedGoldButton(
                    text = stringResource(R.string.focus_btn_take_break),
                    onClick = onStartBreak,
                    modifier = Modifier.weight(1f)
                )
                GoldButton(
                    text = stringResource(R.string.focus_btn_done),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    )
}

@Composable
fun ReminderSettingsDialog(
    viewModel: FocusViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { viewModel.getReminderPreferences() }

    var quietHoursEnabled by remember { mutableStateOf(prefs.isQuietHoursEnabled) }
    var habitsEnabled by remember { mutableStateOf(prefs.isHabitsReminderEnabled) }
    var routineEnabled by remember { mutableStateOf(prefs.isRoutineReminderEnabled) }
    var focusEnabled by remember { mutableStateOf(prefs.isFocusReminderEnabled) }
    var goalsEnabled by remember { mutableStateOf(prefs.isGoalsReminderEnabled) }
    var reflectionEnabled by remember { mutableStateOf(prefs.isReflectionReminderEnabled) }

    var hasPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var channelsEnabled by remember { mutableStateOf(NotificationHelper.areReminderChannelsEnabled(context)) }
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }

    val refreshNotificationStatus = {
        hasPermission = NotificationHelper.hasNotificationPermission(context)
        channelsEnabled = NotificationHelper.areReminderChannelsEnabled(context)
        if (hasPermission && channelsEnabled) {
            permissionDeniedExplicitly = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshNotificationStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        refreshNotificationStatus()
        permissionDeniedExplicitly = !isGranted
        if (isGranted) {
            viewModel.rescheduleReminders()
        }
    }

    val ensurePermissionWhenEnabling: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                refreshNotificationStatus()
            }
        }
    }

    val anyReminderActive = habitsEnabled || routineEnabled || focusEnabled || goalsEnabled || reflectionEnabled

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        title = {
            Text(
                text = stringResource(R.string.focus_reminder_settings_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Privacy notice badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.reminder_privacy_notice),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            lineHeight = 16.sp
                        )
                    )
                }

                // Inline permission / channel blocked warning with Settings deep-link
                if (anyReminderActive && (!hasPermission || !channelsEnabled || permissionDeniedExplicitly)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (!hasPermission) R.string.notification_permission_needed_desc
                                else R.string.notification_channel_disabled_desc
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                lineHeight = 16.sp
                            )
                        )
                        OutlinedButton(
                            onClick = { NotificationHelper.openAppNotificationSettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("dialog_open_notification_settings_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.notification_open_settings),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                // Quiet hours switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = stringResource(R.string.reminder_quiet_hours_label),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "22:00 – 07:00 (No interruptions)",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                    Switch(
                        checked = quietHoursEnabled,
                        onCheckedChange = {
                            quietHoursEnabled = it
                            prefs.isQuietHoursEnabled = it
                        },
                        modifier = Modifier.testTag("switch_quiet_hours"),
                        colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Per-module toggles
                ModuleReminderRow(
                    title = "Daily Habits",
                    checked = habitsEnabled,
                    testTag = "switch_reminder_habits"
                ) {
                    habitsEnabled = it
                    prefs.isHabitsReminderEnabled = it
                    ensurePermissionWhenEnabling(it)
                }
                ModuleReminderRow(
                    title = "Routine Ritual",
                    checked = routineEnabled,
                    testTag = "switch_reminder_routine"
                ) {
                    routineEnabled = it
                    prefs.isRoutineReminderEnabled = it
                    ensurePermissionWhenEnabling(it)
                }
                ModuleReminderRow(
                    title = "Focus Session",
                    checked = focusEnabled,
                    testTag = "switch_reminder_focus"
                ) {
                    focusEnabled = it
                    prefs.isFocusReminderEnabled = it
                    ensurePermissionWhenEnabling(it)
                }
                ModuleReminderRow(
                    title = "Goal Midday Check",
                    checked = goalsEnabled,
                    testTag = "switch_reminder_goals"
                ) {
                    goalsEnabled = it
                    prefs.isGoalsReminderEnabled = it
                    ensurePermissionWhenEnabling(it)
                }
                ModuleReminderRow(
                    title = "Evening Reflection",
                    checked = reflectionEnabled,
                    testTag = "switch_reminder_reflection"
                ) {
                    reflectionEnabled = it
                    prefs.isReflectionReminderEnabled = it
                    ensurePermissionWhenEnabling(it)
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.btn_confirm),
                onClick = {
                    viewModel.rescheduleReminders()
                    if (anyReminderActive &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(context)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("reminder_dialog_confirm_btn")
            )
        }
    )
}

@Composable
private fun ModuleReminderRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
        )
    }
}
