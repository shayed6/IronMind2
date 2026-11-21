package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.AppTopBar
import com.ironmind.shayed.app.ui.components.IronCard
import com.ironmind.shayed.app.ui.components.OutlinedGoldButton
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.ActionsViewModel

data class QuickActionDefinition(
    val id: String,
    val titleRes: Int,
    val icon: ImageVector
)

val ALL_AVAILABLE_TOOLS = listOf(
    QuickActionDefinition("habits", R.string.action_habits, Icons.Default.CheckCircle),
    QuickActionDefinition("focus_timer", R.string.action_focus_timer, Icons.Default.Timer),
    QuickActionDefinition("nofap_tracker", R.string.self_control_tracker_title, Icons.Default.Shield),
    QuickActionDefinition("faith", R.string.faith_feature_title, Icons.Default.SelfImprovement),
    QuickActionDefinition("challenges", R.string.action_challenges, Icons.Default.EmojiEvents),
    QuickActionDefinition("routine", R.string.action_routine, Icons.Default.FormatListBulleted),
    QuickActionDefinition("goals", R.string.action_goals, Icons.Default.Flag),
    QuickActionDefinition("journal", R.string.action_journal, Icons.Default.EditNote),
    QuickActionDefinition("learning", R.string.action_learning, Icons.Default.MenuBook),
    QuickActionDefinition("affirmations", R.string.action_affirmations, Icons.Default.FormatQuote)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsScreen(
    viewModel: ActionsViewModel,
    onNavigateToTool: (route: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val activeActionIds by viewModel.activeQuickActions.collectAsState()

    // Combine shown tools in their custom ordered sequence, followed by hidden tools
    val orderedTools = remember(activeActionIds) {
        val shown = activeActionIds.mapNotNull { id -> ALL_AVAILABLE_TOOLS.find { it.id == id } }
        val hidden = ALL_AVAILABLE_TOOLS.filter { it.id !in activeActionIds }
        shown + hidden
    }

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.actions_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Explanation Card
            IronCard(hasGoldGlow = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PrimaryGold.copy(alpha = 0.15f))
                            .border(1.dp, PrimaryGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = PrimaryGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.actions_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.actions_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextSecondary,
                                lineHeight = 16.sp
                            )
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.actions_tap_to_open),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = GoldSoft,
                    fontSize = 11.sp
                ),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // List of Tools
            orderedTools.forEach { tool ->
                val isShown = tool.id in activeActionIds
                val activeIndex = activeActionIds.indexOf(tool.id)

                IronCard(hasGoldGlow = isShown) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToTool(tool.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Tool icon + Title + Tap to open hint
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isShown) PrimaryGold.copy(alpha = 0.15f) else SurfaceVariantDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = null,
                                    tint = if (isShown) PrimaryGold else TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = stringResource(tool.titleRes),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isShown) TextPrimary else TextMuted,
                                        fontSize = 14.sp
                                    )
                                )
                                Text(
                                    text = stringResource(
                                        if (isShown) R.string.actions_shown_on_home else R.string.actions_hidden_from_home
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isShown) GoldSoft else TextSecondary.copy(alpha = 0.7f),
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }

                        // Reorder controls & Toggle Switch
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isShown) {
                                // Move Up Arrow
                                IconButton(
                                    onClick = { viewModel.moveActionUp(tool.id) },
                                    enabled = activeIndex > 0,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("action_up_${tool.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Move Up",
                                        tint = if (activeIndex > 0) PrimaryGold else TextMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Move Down Arrow
                                IconButton(
                                    onClick = { viewModel.moveActionDown(tool.id) },
                                    enabled = activeIndex != -1 && activeIndex < activeActionIds.size - 1,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("action_down_${tool.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Move Down",
                                        tint = if (activeIndex != -1 && activeIndex < activeActionIds.size - 1) PrimaryGold else TextMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // Toggle Switch
                            Switch(
                                checked = isShown,
                                onCheckedChange = { checked ->
                                    viewModel.toggleAction(tool.id, checked)
                                },
                                modifier = Modifier.testTag("action_toggle_${tool.id}"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = BackgroundDark,
                                    checkedTrackColor = PrimaryGold,
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = SurfaceVariantDark
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Reset to Default Layout Button
            OutlinedGoldButton(
                text = stringResource(R.string.actions_reset_default),
                onClick = { viewModel.resetToDefault() },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
