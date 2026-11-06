package com.ironmind.app.ui.screens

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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.app.R
import com.ironmind.app.ui.components.*
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.HomeViewModel
import com.ironmind.app.util.LevelBadgeArtwork
import com.ironmind.app.util.LevelBadgeRules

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
            QuickActionItem("challenges", R.string.action_challenges, Icons.Default.EmojiEvents),
            QuickActionItem("routine", R.string.action_routine, Icons.Default.FormatListBulleted),
            QuickActionItem("goals", R.string.action_goals, Icons.Default.Flag),
            QuickActionItem("journal", R.string.action_journal, Icons.Default.EditNote),
            QuickActionItem("learning", R.string.action_learning, Icons.Default.MenuBook)
        )
    }

    val displayedActions = remember(activeActionIds) {
        activeActionIds.mapNotNull { id -> allQuickActions.find { it.id == id } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting + Level Tier Badge + Short Daily Line
        val currentTier = LevelBadgeRules.getTierForLevel(uiState.currentLevel)
        val isBangla = java.util.Locale.getDefault().language == "bn"

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                )

                // Level Badge Pill
                Row(
                    modifier = Modifier
                        .background(SurfaceDark, RoundedCornerShape(20.dp))
                        .border(1.dp, currentTier.primaryColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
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

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_daily_line),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = TextSecondary,
                    lineHeight = 20.sp
                )
            )
        }

        // 2. "Today's Progress" Card with Ring Percentage and Checklist
        IronCard(hasGoldGlow = true) {
            Text(
                text = stringResource(R.string.home_todays_progress).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = PrimaryGold,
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
                // Ring Percentage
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
                                color = TextPrimary
                            )
                        )
                        Text(
                            text = "Daily",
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
                                .background(if (uiState.habitsCompleted > 0) SuccessGreen else SurfaceVariantDark),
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
                                    color = TextPrimary
                                )
                            )
                            Text(
                                text = stringResource(R.string.home_item_habits_done, uiState.habitsCompleted, uiState.habitsTotal.coerceAtLeast(4)),
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                            )
                        }
                    }

                    // Item 2: Focus Time
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(PrimaryGold),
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
                                    color = TextPrimary
                                )
                            )
                            Text(
                                text = stringResource(R.string.home_item_focus_done, uiState.focusMinutesDone, uiState.focusMinutesTarget),
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                            )
                        }
                    }

                    // Item 3: Self-Control Check
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(SuccessGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Check, null, tint = BackgroundDark, modifier = Modifier.size(12.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.home_item_self_control),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            )
                            Text(
                                text = stringResource(R.string.home_item_clean_today),
                                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                            )
                        }
                    }
                }
            }
        }

        // 3. Dynamic Quick Action Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.actions_quick_header),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextSecondary,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                TextButton(
                    onClick = { onNavigateTo("actions") },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = PrimaryGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.actions_customize_btn),
                        color = PrimaryGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (displayedActions.isEmpty()) {
                // Friendly Empty State when all tools are hidden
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
                                .background(SurfaceVariantDark),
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
                                color = TextPrimary
                            )
                        )

                        Text(
                            text = stringResource(R.string.home_actions_empty_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = { onNavigateTo("actions") },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.home_btn_customize_actions),
                                color = BackgroundDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                // 2-Column Adaptive Grid (handles even and odd counts perfectly)
                val rows = displayedActions.chunked(2)
                rows.forEach { rowActions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowActions.forEach { action ->
                            val title = stringResource(action.titleRes)
                            Card(
                                onClick = { onNavigateTo(action.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (action.isHighlighted) PrimaryGold.copy(alpha = 0.4f) else SurfaceVariantDark
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceVariantDark),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = title,
                                            tint = if (action.isHighlighted) PrimaryGold else GoldSoft,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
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

        // 4. Small Motivational Card
        IronCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PrimaryGold.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = null,
                        tint = PrimaryGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.home_quote),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                )
            }
        }

        // 5. Clearly Marked Empty Slot for Future Banner Ad
        AdSlot(modifier = Modifier.padding(bottom = 8.dp))
    }
}
