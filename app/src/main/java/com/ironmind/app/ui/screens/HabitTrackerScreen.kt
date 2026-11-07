package com.ironmind.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.app.R
import com.ironmind.app.data.local.entity.HabitEntity
import com.ironmind.app.data.local.entity.HabitType
import com.ironmind.app.data.local.entity.ScheduleType
import com.ironmind.app.ui.components.*
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.HabitItemUiModel
import com.ironmind.app.ui.viewmodel.HabitTab
import com.ironmind.app.ui.viewmodel.HabitViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerScreen(
    viewModel: HabitViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedHabitForDetail by remember { mutableStateOf<HabitItemUiModel?>(null) }

    Scaffold(
        containerColor = BackgroundDark,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.habits_screen_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.habit_add_new),
                            tint = PrimaryGold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            // Tabs: Today / This Week / This Month
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark)
                    .border(1.dp, SurfaceVariantDark, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    HabitTab.TODAY to R.string.tab_today,
                    HabitTab.THIS_WEEK to R.string.tab_this_week,
                    HabitTab.THIS_MONTH to R.string.tab_this_month
                ).forEach { (tab, labelRes) ->
                    val isSelected = uiState.selectedTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) PrimaryGold else Color.Transparent)
                            .clickable { viewModel.selectTab(tab) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) BackgroundDark else TextSecondary
                            )
                        )
                    }
                }
            }

            // Body Content
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryGold)
                }
            } else if (uiState.habits.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.habit_empty_title),
                    message = stringResource(R.string.habit_empty_message),
                    icon = Icons.Default.CheckCircle
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(uiState.habits, key = { it.habit.id }) { item ->
                        HabitCardItem(
                            item = item,
                            onToggleDone = { viewModel.toggleHabitToday(item.habit.id) },
                            onClick = { selectedHabitForDetail = item }
                        )
                    }

                    // AdSlot below the habit list (only visible when viewing list, not while creating/completing)
                    item {
                        com.ironmind.app.ui.components.AdSlot(
                            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showAddDialog) {
        AddHabitDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, type, schedule, weekdays, grace, reminder ->
                viewModel.addHabit(
                    name = name,
                    icon = "star",
                    type = type,
                    scheduleType = schedule,
                    weekdaysMask = weekdays,
                    graceDays = grace,
                    reminderTime = reminder
                )
                showAddDialog = false
            }
        )
    }

    // Detail & Calendar View Dialog
    selectedHabitForDetail?.let { item ->
        HabitDetailDialog(
            item = item,
            onDismiss = { selectedHabitForDetail = null },
            onArchive = {
                viewModel.archiveHabit(item.habit.id)
                selectedHabitForDetail = null
            },
            onDelete = {
                viewModel.deleteHabit(item.habit)
                selectedHabitForDetail = null
            }
        )
    }
}

@Composable
fun HabitCardItem(
    item: HabitItemUiModel,
    onToggleDone: () -> Unit,
    onClick: () -> Unit
) {
    val habit = item.habit
    val streak = item.streakResult

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isDoneToday) SurfaceDark.copy(alpha = 0.6f) else SurfaceDark
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (item.isDoneToday) SuccessGreen.copy(alpha = 0.4f) else SurfaceVariantDark
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left details
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceVariantDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (habit.type == HabitType.GOOD) Icons.Default.SelfImprovement else Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (item.isDoneToday) SuccessGreen else PrimaryGold,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (item.isDoneToday) TextSecondary else TextPrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.habit_streak_days, streak.currentStreak),
                            style = MaterialTheme.typography.labelSmall.copy(color = GoldSoft)
                        )
                        if (streak.isInGracePeriod) {
                            Text(
                                text = "• ${stringResource(R.string.habit_grace_active)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = PrimaryGold)
                            )
                        }
                    }
                }
            }

            // Right: Check Circle (Tap to complete)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (item.isDoneToday) SuccessGreen else SurfaceVariantDark)
                    .clickable { onToggleDone() },
                contentAlignment = Alignment.Center
            ) {
                if (item.isDoneToday) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = BackgroundDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: HabitType, schedule: ScheduleType, weekdays: Int, grace: Int, reminder: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(HabitType.GOOD) }
    var selectedSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var graceDays by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(R.string.habit_add_new),
                style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.habit_name_hint), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGold,
                        unfocusedBorderColor = SurfaceVariantDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Habit Type Toggle
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { selectedType = HabitType.GOOD },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedType == HabitType.GOOD) PrimaryGold else SurfaceVariantDark,
                            contentColor = if (selectedType == HabitType.GOOD) BackgroundDark else TextSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.habit_type_good), fontSize = 12.sp) }

                    Button(
                        onClick = { selectedType = HabitType.AVOID },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedType == HabitType.AVOID) PrimaryGold else SurfaceVariantDark,
                            contentColor = if (selectedType == HabitType.AVOID) BackgroundDark else TextSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.habit_type_avoid), fontSize = 12.sp) }
                }

                // Grace days allowed selector
                Column {
                    Text(
                        text = stringResource(R.string.habit_grace_label),
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        listOf(0, 1, 2).forEach { days ->
                            FilterChip(
                                selected = graceDays == days,
                                onClick = { graceDays = days },
                                label = { Text("$days Days") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.habit_btn_save),
                enabled = name.isNotBlank(),
                onClick = {
                    onConfirm(name.trim(), selectedType, selectedSchedule, 127, graceDays, null)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
fun HabitDetailDialog(
    item: HabitItemUiModel,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val habit = item.habit
    val streak = item.streakResult
    val today = LocalDate.now()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Streak Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatTile(
                        title = "Current Streak",
                        value = "${streak.currentStreak}",
                        unit = "days",
                        isHighlighted = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatTile(
                        title = "Best Record",
                        value = "${streak.bestStreak}",
                        unit = "days",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Supportive message
                Text(
                    text = streak.supportiveMessage,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )

                // Calendar View (Past 7 days)
                Text(
                    text = stringResource(R.string.habit_calendar_title),
                    style = MaterialTheme.typography.labelSmall.copy(color = GoldSoft)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (6 downTo 0).forEach { daysAgo ->
                        val date = today.minusDays(daysAgo.toLong())
                        val wasDone = item.recentDoneDates.contains(date)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = date.dayOfWeek.name.take(1),
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (wasDone) SuccessGreen else SurfaceVariantDark),
                                contentAlignment = Alignment.Center
                            ) {
                                if (wasDone) {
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
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedGoldButton(
                    text = stringResource(R.string.habit_btn_archive),
                    onClick = onArchive,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorSubtle),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.habit_btn_delete), color = TextPrimary)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_back), color = TextSecondary)
            }
        }
    )
}
