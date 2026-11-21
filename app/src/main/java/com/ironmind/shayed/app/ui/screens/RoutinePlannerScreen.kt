package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ads.AdBannerBar
import com.ironmind.shayed.app.data.local.entity.RoutineItemEntity
import com.ironmind.shayed.app.data.local.entity.RoutinePeriod
import com.ironmind.shayed.app.data.local.entity.RoutinePreset
import com.ironmind.shayed.app.data.local.entity.TaskEntity
import com.ironmind.shayed.app.data.local.entity.TaskPriority
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.RoutinePlannerViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinePlannerScreen(
    viewModel: RoutinePlannerViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Routine, 1: Daily Planner, 2: Summary

    var showAddItemDialog by remember { mutableStateOf<RoutinePeriod?>(null) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.routine_planner_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    if (selectedTab == 0) {
                        IconButton(onClick = { viewModel.resetDailyChecklist() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Checklist", tint = TextSecondary)
                        }
                    }
                }
            )
        },
        bottomBar = {
            AdBannerBar(applySystemBottomInset = true)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Header (Routine | Daily Planner | Summary)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceDark,
                contentColor = PrimaryGold,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = PrimaryGold
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            stringResource(R.string.routine_tab_routines),
                            color = if (selectedTab == 0) PrimaryGold else TextSecondary,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            stringResource(R.string.routine_tab_planner),
                            color = if (selectedTab == 1) PrimaryGold else TextSecondary,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            stringResource(R.string.routine_tab_summary),
                            color = if (selectedTab == 2) PrimaryGold else TextSecondary,
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }

            // Tab Body with scroll
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (selectedTab) {
                    0 -> RoutineTabContent(
                        selectedPreset = uiState.selectedPreset,
                        itemsByPeriod = uiState.itemsByPeriod,
                        onSelectPreset = { viewModel.selectPreset(it) },
                        onToggleItem = { id, done -> viewModel.toggleRoutineItem(id, done) },
                        onDeleteItem = { viewModel.deleteRoutineItem(it) },
                        onOpenAddItem = { showAddItemDialog = it }
                    )
                    1 -> DailyPlannerTabContent(
                        tasks = uiState.tasks,
                        onToggleTask = { id, done -> viewModel.toggleTaskDone(id, done) },
                        onDeleteTask = { viewModel.deleteTask(it) },
                        onOpenAddTask = { showAddTaskDialog = true }
                    )
                    2 -> RoutineSummaryTabContent(
                        summary = uiState.summary,
                        onReset = { viewModel.resetDailyChecklist() }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Dialog: Add Routine Item
    if (showAddItemDialog != null) {
        val targetPeriod = showAddItemDialog!!
        AddRoutineItemDialog(
            period = targetPeriod,
            onDismiss = { showAddItemDialog = null },
            onConfirm = { title, duration ->
                viewModel.addRoutineItem(targetPeriod, title, duration)
                showAddItemDialog = null
            }
        )
    }

    // Dialog: Add Planner Task
    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, priority, recurring ->
                viewModel.addTask(title, priority, LocalDate.now(), recurring)
                showAddTaskDialog = false
            }
        )
    }
}

/**
 * Sub-View: Routines (Morning, Afternoon, Night with Template presets)
 */
@Composable
fun RoutineTabContent(
    selectedPreset: RoutinePreset,
    itemsByPeriod: Map<RoutinePeriod, List<RoutineItemEntity>>,
    onSelectPreset: (RoutinePreset) -> Unit,
    onToggleItem: (id: Long, done: Boolean) -> Unit,
    onDeleteItem: (RoutineItemEntity) -> Unit,
    onOpenAddItem: (RoutinePeriod) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Preset Switcher: Workday, Study Day, Weekend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RoutinePreset.values().forEach { preset ->
                val isSelected = preset == selectedPreset
                val label = when (preset) {
                    RoutinePreset.WORKDAY -> stringResource(R.string.template_workday)
                    RoutinePreset.STUDY_DAY -> stringResource(R.string.template_study_day)
                    RoutinePreset.WEEKEND -> stringResource(R.string.template_weekend)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) PrimaryGold else SurfaceDark)
                        .border(1.dp, if (isSelected) PrimaryGold else SurfaceVariantDark, RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(preset) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                            color = if (isSelected) BackgroundDark else TextSecondary
                        )
                    )
                }
            }
        }

        // Period 1: Morning Routine
        RoutinePeriodSection(
            periodTitle = stringResource(R.string.routine_morning_title),
            periodSubtitle = "Wake up, hydrate, set the tone",
            icon = Icons.Default.WbSunny,
            items = itemsByPeriod[RoutinePeriod.MORNING] ?: emptyList(),
            onToggleItem = onToggleItem,
            onDeleteItem = onDeleteItem,
            onAddItem = { onOpenAddItem(RoutinePeriod.MORNING) }
        )

        // Period 2: Afternoon Routine
        RoutinePeriodSection(
            periodTitle = stringResource(R.string.routine_afternoon_title),
            periodSubtitle = "Focus sprint, energy check, posture",
            icon = Icons.Default.BrightnessMedium,
            items = itemsByPeriod[RoutinePeriod.AFTERNOON] ?: emptyList(),
            onToggleItem = onToggleItem,
            onDeleteItem = onDeleteItem,
            onAddItem = { onOpenAddItem(RoutinePeriod.AFTERNOON) }
        )

        // Period 3: Night Routine
        RoutinePeriodSection(
            periodTitle = stringResource(R.string.routine_night_title),
            periodSubtitle = "Screen curfew, review wins, recovery",
            icon = Icons.Default.NightsStay,
            items = itemsByPeriod[RoutinePeriod.NIGHT] ?: emptyList(),
            onToggleItem = onToggleItem,
            onDeleteItem = onDeleteItem,
            onAddItem = { onOpenAddItem(RoutinePeriod.NIGHT) }
        )
    }
}

@Composable
fun RoutinePeriodSection(
    periodTitle: String,
    periodSubtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    items: List<RoutineItemEntity>,
    onToggleItem: (id: Long, done: Boolean) -> Unit,
    onDeleteItem: (RoutineItemEntity) -> Unit,
    onAddItem: () -> Unit
) {
    IronCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PrimaryGold.copy(0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = PrimaryGold, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        )
                        Text(
                            text = periodSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 10.sp)
                        )
                    }
                }

                TextButton(onClick = onAddItem) {
                    Text("+ Add", color = PrimaryGold, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = "No routine items yet. Tap + Add to construct this ritual.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (item.doneToday) SurfaceVariantDark.copy(0.4f) else SurfaceVariantDark)
                            .clickable { onToggleItem(item.id, !item.doneToday) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (item.doneToday) SuccessGreen else BackgroundDark)
                                .border(1.5.dp, if (item.doneToday) SuccessGreen else TextSecondary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.doneToday) {
                                Icon(Icons.Default.Check, null, tint = BackgroundDark, modifier = Modifier.size(14.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = if (item.doneToday) TextSecondary else TextPrimary
                                )
                            )
                            if (item.durationMinutes != null) {
                                Text(
                                    text = "${item.durationMinutes} min target",
                                    style = MaterialTheme.typography.labelSmall.copy(color = GoldSoft, fontSize = 10.sp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onDeleteItem(item) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sub-View: Daily Planner (To-do list with priorities and recurring tasks)
 */
@Composable
fun DailyPlannerTabContent(
    tasks: List<TaskEntity>,
    onToggleTask: (id: Long, done: Boolean) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onOpenAddTask: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.planner_tasks_headline),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            )

            GoldButton(
                text = stringResource(R.string.planner_btn_add_task),
                onClick = onOpenAddTask,
                modifier = Modifier.height(38.dp)
            )
        }

        if (tasks.isEmpty()) {
            IronCard {
                EmptyState(
                    title = stringResource(R.string.planner_empty_title),
                    message = stringResource(R.string.planner_empty_desc),
                    icon = Icons.Default.FormatListBulleted
                )
            }
        } else {
            tasks.forEach { task ->
                IronCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleTask(task.id, !task.done) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (task.done) SuccessGreen else SurfaceVariantDark)
                                .border(1.5.dp, if (task.done) SuccessGreen else TextSecondary, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (task.done) {
                                Icon(Icons.Default.Check, null, tint = BackgroundDark, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (task.done) TextSecondary else TextPrimary
                                )
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Priority Badge
                                val (priorityColor, priorityText) = when (task.priority) {
                                    TaskPriority.HIGH -> ErrorRed to "HIGH"
                                    TaskPriority.MEDIUM -> PrimaryGold to "MED"
                                    TaskPriority.LOW -> TextSecondary to "LOW"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(priorityColor.copy(0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = priorityText,
                                        style = MaterialTheme.typography.labelSmall.copy(color = priorityColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }

                                if (task.recurring) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(SurfaceVariantDark)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "RECURRING",
                                            style = MaterialTheme.typography.labelSmall.copy(color = GoldSoft, fontSize = 9.sp)
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(onClick = { onDeleteTask(task) }) {
                            Icon(Icons.Default.DeleteOutline, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sub-View: Daily Routine Completion Summary
 */
@Composable
fun RoutineSummaryTabContent(
    summary: com.ironmind.shayed.app.ui.viewmodel.RoutineSummary,
    onReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        IronCard(hasGoldGlow = true) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.routine_summary_headline),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                ProgressRing(
                    progress = summary.overallPercent / 100f,
                    size = 140.dp,
                    strokeWidth = 10.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${summary.overallPercent}%",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                        )
                        Text(
                            text = "Routines Done",
                            style = MaterialTheme.typography.labelSmall.copy(color = GoldSoft)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    SummaryStat(title = "Morning", count = "${summary.morningDone}/${summary.morningTotal}")
                    SummaryStat(title = "Afternoon", count = "${summary.afternoonDone}/${summary.afternoonTotal}")
                    SummaryStat(title = "Night", count = "${summary.nightDone}/${summary.nightTotal}")
                    SummaryStat(title = "Tasks", count = "${summary.tasksDone}/${summary.tasksTotal}")
                }
            }
        }

        OutlinedGoldButton(
            text = "Reset Today's Routine Checklist",
            onClick = onReset
        )
    }
}

@Composable
fun SummaryStat(title: String, count: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = count, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = PrimaryGold))
        Text(text = title, style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
    }
}

@Composable
fun AddRoutineItemDialog(
    period: RoutinePeriod,
    onDismiss: () -> Unit,
    onConfirm: (title: String, durationMinutes: Int?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.routine_add_item_title, period.name), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text(stringResource(R.string.routine_item_name_placeholder), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it },
                    placeholder = { Text(stringResource(R.string.routine_duration_placeholder), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.btn_confirm),
                enabled = title.isNotBlank(),
                onClick = { onConfirm(title.trim(), durationText.toIntOrNull()) }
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
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, priority: TaskPriority, recurring: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var recurring by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.planner_dialog_add_title), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text(stringResource(R.string.routine_task_title_placeholder), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(stringResource(R.string.routine_priority_level), style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.values().forEach { p ->
                        val isSelected = p == priority
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) PrimaryGold else SurfaceVariantDark)
                                .clickable { priority = p }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) BackgroundDark else TextPrimary
                                )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { recurring = !recurring },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = recurring,
                        onCheckedChange = { recurring = it },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.routine_daily_recurring_task), style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary))
                }
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.btn_confirm),
                enabled = title.isNotBlank(),
                onClick = { onConfirm(title.trim(), priority, recurring) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = TextSecondary)
            }
        }
    )
}
