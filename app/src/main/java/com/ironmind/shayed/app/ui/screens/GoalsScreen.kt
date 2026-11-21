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
import com.ironmind.shayed.app.data.local.entity.GoalEntity
import com.ironmind.shayed.app.data.local.entity.GoalTimeframe
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.GoalWithMilestones
import com.ironmind.shayed.app.ui.viewmodel.GoalsViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Active, 1: Archived

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var completeGoalTarget by remember { mutableStateOf<GoalEntity?>(null) }
    var addMilestoneTargetId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.goals_screen_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    if (selectedTab == 0) {
                        IconButton(onClick = { showAddGoalDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add Goal", tint = PrimaryGold)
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
            // Tab Header (Active Goals | Completed Archive)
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
                            stringResource(R.string.goals_tab_active),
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
                            stringResource(R.string.goals_tab_archived),
                            color = if (selectedTab == 1) PrimaryGold else TextSecondary,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (selectedTab == 0) {
                    // Timeframe Filters (All | Short-Term | Monthly | Long-Term)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeframeFilterChip(
                            label = "All",
                            isSelected = uiState.selectedTimeframeFilter == null,
                            onClick = { viewModel.setTimeframeFilter(null) },
                            modifier = Modifier.weight(1f)
                        )
                        TimeframeFilterChip(
                            label = "Short",
                            isSelected = uiState.selectedTimeframeFilter == GoalTimeframe.SHORT_TERM,
                            onClick = { viewModel.setTimeframeFilter(GoalTimeframe.SHORT_TERM) },
                            modifier = Modifier.weight(1f)
                        )
                        TimeframeFilterChip(
                            label = "Monthly",
                            isSelected = uiState.selectedTimeframeFilter == GoalTimeframe.MONTHLY,
                            onClick = { viewModel.setTimeframeFilter(GoalTimeframe.MONTHLY) },
                            modifier = Modifier.weight(1f)
                        )
                        TimeframeFilterChip(
                            label = "Long",
                            isSelected = uiState.selectedTimeframeFilter == GoalTimeframe.LONG_TERM,
                            onClick = { viewModel.setTimeframeFilter(GoalTimeframe.LONG_TERM) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (uiState.activeGoals.isEmpty()) {
                        IronCard {
                            EmptyState(
                                title = stringResource(R.string.goals_empty_title),
                                message = stringResource(R.string.goals_empty_desc),
                                icon = Icons.Default.Flag
                            )
                        }
                    } else {
                        uiState.activeGoals.forEach { item ->
                            ActiveGoalCard(
                                item = item,
                                onToggleMilestone = { mId, done ->
                                    viewModel.toggleMilestone(item.goal.id, mId, done)
                                },
                                onAddMilestone = {
                                    addMilestoneTargetId = item.goal.id
                                },
                                onCompleteGoal = {
                                    completeGoalTarget = item.goal
                                },
                                onDeleteGoal = {
                                    viewModel.deleteGoal(item.goal)
                                }
                            )
                        }
                    }
                } else {
                    // Archived Goals Tab
                    if (uiState.archivedGoals.isEmpty()) {
                        IronCard {
                            EmptyState(
                                title = stringResource(R.string.goals_archive_empty_title),
                                message = stringResource(R.string.goals_archive_empty_desc),
                                icon = Icons.Default.EmojiEvents
                            )
                        }
                    } else {
                        uiState.archivedGoals.forEach { goal ->
                            ArchivedGoalCard(goal = goal)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Dialog: Add New Goal
    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { title, category, timeframe, milestones ->
                viewModel.createGoal(title, category, timeframe, LocalDate.now().plusMonths(1), milestones)
                showAddGoalDialog = false
            }
        )
    }

    // Dialog: Complete Goal & Lesson Learned
    if (completeGoalTarget != null) {
        val target = completeGoalTarget!!
        CompleteGoalDialog(
            goalTitle = target.title,
            onDismiss = { completeGoalTarget = null },
            onConfirm = { lesson ->
                viewModel.completeGoal(target.id, lesson)
                completeGoalTarget = null
            }
        )
    }

    // Dialog: Add Milestone to Goal
    if (addMilestoneTargetId != null) {
        val gId = addMilestoneTargetId!!
        AddMilestoneDialog(
            onDismiss = { addMilestoneTargetId = null },
            onConfirm = { mTitle ->
                viewModel.addMilestone(gId, mTitle)
                addMilestoneTargetId = null
            }
        )
    }
}

@Composable
fun TimeframeFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimaryGold else SurfaceDark)
            .border(1.dp, if (isSelected) PrimaryGold else SurfaceVariantDark, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) BackgroundDark else TextSecondary,
                fontSize = 11.sp
            )
        )
    }
}

@Composable
fun ActiveGoalCard(
    item: GoalWithMilestones,
    onToggleMilestone: (milestoneId: Long, done: Boolean) -> Unit,
    onAddMilestone: () -> Unit,
    onCompleteGoal: () -> Unit,
    onDeleteGoal: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    IronCard(hasGoldGlow = item.goal.progress >= 70f) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header Row: Category Badge + Timeframe + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(PrimaryGold.copy(0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = item.goal.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SurfaceVariantDark)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = item.goal.timeframe.name.replace("_", " "),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextSecondary,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteGoal,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(Icons.Default.Close, null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                }
            }

            // Title & Progress Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.goal.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Text(
                        text = "${item.milestones.count { it.done }} of ${item.milestones.size} milestones done",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }

                ProgressRing(
                    progress = item.goal.progress / 100f,
                    size = 54.dp,
                    strokeWidth = 5.dp
                ) {
                    Text(
                        text = "${item.goal.progress.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            color = TextPrimary,
                            fontSize = 11.sp
                        )
                    )
                }
            }

            // Milestones Section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item.milestones.forEach { milestone ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark.copy(0.5f))
                            .clickable { onToggleMilestone(milestone.id, !milestone.done) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (milestone.done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (milestone.done) SuccessGreen else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = milestone.title,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (milestone.done) TextSecondary else TextPrimary,
                                fontWeight = if (milestone.done) FontWeight.Normal else FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // Card Bottom Actions: + Add Milestone & Complete Goal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onAddMilestone) {
                    Text("+ Add Milestone", color = PrimaryGold, style = MaterialTheme.typography.labelSmall)
                }

                Button(
                    onClick = onCompleteGoal,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = stringResource(R.string.goals_btn_complete),
                        color = BackgroundDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ArchivedGoalCard(goal: GoalEntity) {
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
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen.copy(0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SuccessGreen.copy(0.15f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("100% COMPLETE", style = MaterialTheme.typography.labelSmall.copy(color = SuccessGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                }
            }

            // "Lesson Learned" box
            if (!goal.lessonLearned.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceVariantDark)
                        .border(1.dp, GoldSoft.copy(0.25f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = "LESSON LEARNED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = GoldSoft,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = goal.lessonLearned,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: String, timeframe: GoalTimeframe, milestones: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Discipline") }
    var timeframe by remember { mutableStateOf(GoalTimeframe.MONTHLY) }
    var m1 by remember { mutableStateOf("") }
    var m2 by remember { mutableStateOf("") }
    var m3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.goals_dialog_add_title), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text(stringResource(R.string.goals_title_placeholder), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    placeholder = { Text(stringResource(R.string.goals_category_placeholder), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(stringResource(R.string.goals_timeframe_horizon), style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GoalTimeframe.values().forEach { tf ->
                        val isSelected = tf == timeframe
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) PrimaryGold else SurfaceVariantDark)
                                .clickable { timeframe = tf }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf.name.take(5),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) BackgroundDark else TextPrimary,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }

                Text(stringResource(R.string.goals_milestones_steps), style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary))
                OutlinedTextField(
                    value = m1,
                    onValueChange = { m1 = it },
                    placeholder = { Text(stringResource(R.string.goals_milestone_1), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = m2,
                    onValueChange = { m2 = it },
                    placeholder = { Text(stringResource(R.string.goals_milestone_2), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.btn_confirm),
                enabled = title.isNotBlank(),
                onClick = { onConfirm(title.trim(), category.trim(), timeframe, listOfNotNull(m1.takeIf { it.isNotBlank() }, m2.takeIf { it.isNotBlank() })) }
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
fun CompleteGoalDialog(
    goalTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (lessonLearned: String) -> Unit
) {
    var lesson by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.goals_dialog_complete_title), color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Congratulations on conquering \"$goalTitle\"! Record your reflection and wisdom for your archive.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )

                OutlinedTextField(
                    value = lesson,
                    onValueChange = { lesson = it },
                    placeholder = { Text(stringResource(R.string.goals_lesson_placeholder), color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.goals_btn_archive_save),
                onClick = { onConfirm(lesson) }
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
fun AddMilestoneDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit
) {
    var title by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Add Milestone", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Milestone title...", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.btn_confirm),
                enabled = title.isNotBlank(),
                onClick = { onConfirm(title.trim()) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = TextSecondary)
            }
        }
    )
}
