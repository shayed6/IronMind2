package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ads.AdBannerBar
import com.ironmind.shayed.app.data.local.entity.BadgeEntity
import com.ironmind.shayed.app.data.local.entity.ChallengeEntity
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.ChallengeTemplate
import com.ironmind.shayed.app.ui.viewmodel.ChallengesViewModel

@Composable
fun ChallengesScreen(
    viewModel: ChallengesViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var customTitle by remember { mutableStateOf("") }
    var customDays by remember { mutableStateOf("14") }

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.challenges_screen_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            AdBannerBar(applySystemBottomInset = true)
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // Level & XP Hero Header (e.g. "Level 6 • 850 XP")
            item {
                IronCard(hasGoldGlow = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "STRENGTH & MASTERY",
                                color = PrimaryGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.xpText,
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF242014))
                                .border(1.dp, PrimaryGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${uiState.xpForNextLevel} XP to Level ${uiState.currentLevel + 1}",
                                color = PrimaryGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    // Progress bar to next level
                    LinearProgressIndicator(
                        progress = { uiState.levelProgressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = PrimaryGold,
                        trackColor = Color(0xFF26262B)
                    )
                }
            }

            // Active Challenges Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = stringResource(R.string.challenges_active_section),
                        subtitle = "${uiState.activeChallenges.size} in progress"
                    )
                    OutlinedGoldButton(
                        text = "+ Custom",
                        onClick = { viewModel.openCreateDialog() },
                        modifier = Modifier.height(34.dp)
                    )
                }
            }

            if (uiState.activeChallenges.isEmpty()) {
                item {
                    IronCard {
                        EmptyState(
                            title = "No Active Challenge",
                            message = "Pick a discipline challenge below or create a custom trial to push your limits.",
                            icon = Icons.Default.Flag
                        )
                    }
                }
            } else {
                items(uiState.activeChallenges, key = { it.id }) { challenge ->
                    ActiveChallengeCard(
                        challenge = challenge,
                        isCheckedInToday = viewModel.isCheckedInToday(challenge),
                        onCheckin = { viewModel.checkinToday(challenge.id) },
                        onDelete = { viewModel.deleteChallenge(challenge.id) }
                    )
                }
            }

            // Challenge Templates Section (7, 21, 30, 75, 90 Days)
            item {
                SectionHeader(
                    title = stringResource(R.string.challenges_templates_section),
                    subtitle = "Structured protocols forged for mental grit"
                )
            }

            items(uiState.templates) { template ->
                TemplateCard(
                    template = template,
                    onStart = { viewModel.startTemplate(template) }
                )
            }

            // Badges & Mastery Section
            item {
                SectionHeader(
                    title = stringResource(R.string.challenges_badges_title),
                    subtitle = "Internal milestone honors • Pure personal motivation"
                )
            }

            item {
                BadgesGrid(badges = uiState.badges)
            }
        }
    }

    // Custom Challenge Dialog
    if (uiState.showCreateDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissCreateDialog() },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = stringResource(R.string.challenges_custom_title),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Commit to a focused sprint for yourself. No excuses.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        label = { Text(stringResource(R.string.challenges_name_label), color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGold,
                            unfocusedBorderColor = Color(0xFF2C2D35)
                        )
                    )
                    OutlinedTextField(
                        value = customDays,
                        onValueChange = { customDays = it.filter { char -> char.isDigit() } },
                        label = { Text(stringResource(R.string.challenges_duration_label), color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGold,
                            unfocusedBorderColor = Color(0xFF2C2D35)
                        )
                    )
                }
            },
            confirmButton = {
                GoldButton(
                    text = "Launch Challenge",
                    onClick = {
                        val days = customDays.toIntOrNull() ?: 14
                        viewModel.createCustomChallenge(customTitle, days)
                        customTitle = ""
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissCreateDialog() }) {
                    Text(stringResource(R.string.common_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ActiveChallengeCard(
    challenge: ChallengeEntity,
    isCheckedInToday: Boolean,
    onCheckin: () -> Unit,
    onDelete: () -> Unit
) {
    val progressRatio = (challenge.progressDays.toFloat() / challenge.days.toFloat()).coerceIn(0f, 1f)

    IronCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = challenge.title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    text = "${challenge.progressDays} of ${challenge.days} days completed",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Abandon",
                    tint = TextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progressRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = PrimaryGold,
            trackColor = Color(0xFF282830)
        )

        Spacer(modifier = Modifier.height(12.dp))
        if (isCheckedInToday) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E281E))
                    .border(1.dp, Color(0xFF386638), RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF5CD65C),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.challenges_checked_in_today),
                        color = Color(0xFF5CD65C),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else {
            GoldButton(
                text = stringResource(R.string.challenges_btn_checkin),
                onClick = onCheckin,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TemplateCard(
    template: ChallengeTemplate,
    onStart: () -> Unit
) {
    IronCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF282315))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${template.days} DAYS",
                            color = PrimaryGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = template.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = template.description,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedGoldButton(
                text = "Join",
                onClick = onStart,
                modifier = Modifier.height(32.dp)
            )
        }
    }
}

@Composable
private fun BadgesGrid(badges: List<BadgeEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        badges.chunked(2).forEach { rowBadges ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowBadges.forEach { badge ->
                    val isUnlocked = badge.unlockedAt != null
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isUnlocked) Color(0xFF1E1D19) else Color(0xFF16161A))
                            .border(
                                1.dp,
                                if (isUnlocked) PrimaryGold.copy(alpha = 0.5f) else Color(0xFF26262B),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isUnlocked) Icons.Default.MilitaryTech else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (isUnlocked) PrimaryGold else TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = if (isUnlocked) "UNLOCKED" else "LVL ${badge.requiredLevel}",
                                    color = if (isUnlocked) PrimaryGold else TextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = badge.title,
                                color = if (isUnlocked) TextPrimary else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = badge.description,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
                if (rowBadges.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
