package com.ironmind.app.ui.screens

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
import com.ironmind.app.R
import com.ironmind.app.data.local.entity.JournalEntryEntity
import com.ironmind.app.ui.components.*
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.JournalTab
import com.ironmind.app.ui.viewmodel.JournalViewModel

@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        AppTopBar(
            title = stringResource(R.string.journal_screen_title),
            canNavigateBack = true,
            onNavigateBack = onNavigateBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // Mandatory Medical Disclaimer Notice (NO ADS, NO EXPORT)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E1E24))
                        .border(1.dp, Color(0xFF2C2D35), RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PrimaryGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.journal_medical_disclaimer),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // Tab Selector: Daily / Guided / Weekly
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceDark)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TabButton(
                        text = stringResource(R.string.journal_tab_daily),
                        isSelected = uiState.selectedTab == JournalTab.DAILY,
                        onClick = { viewModel.selectTab(JournalTab.DAILY) },
                        modifier = Modifier.weight(1f)
                    )
                    TabButton(
                        text = stringResource(R.string.journal_tab_prompts),
                        isSelected = uiState.selectedTab == JournalTab.PROMPTS,
                        onClick = { viewModel.selectTab(JournalTab.PROMPTS) },
                        modifier = Modifier.weight(1f)
                    )
                    TabButton(
                        text = stringResource(R.string.journal_tab_weekly),
                        isSelected = uiState.selectedTab == JournalTab.WEEKLY,
                        onClick = { viewModel.selectTab(JournalTab.WEEKLY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Tab Content
            when (uiState.selectedTab) {
                JournalTab.DAILY -> {
                    item {
                        DailyJournalSection(
                            uiState = uiState,
                            onMoodSelected = { mood, rating -> viewModel.setMood(mood, rating) },
                            onGratitudeChange = { viewModel.updateGratitudeText(it) },
                            onAffirmationChange = { viewModel.updateAffirmationText(it) },
                            onJournalTextChange = { viewModel.updateJournalText(it) },
                            onSave = { viewModel.saveDailyEntry() }
                        )
                    }
                }
                JournalTab.PROMPTS -> {
                    item {
                        GuidedPromptSection(
                            prompt = uiState.currentPromptQuestion,
                            answer = uiState.promptAnswer,
                            onAnswerChange = { viewModel.updatePromptAnswer(it) },
                            onShuffle = { viewModel.nextPrompt() },
                            onSave = { viewModel.saveDailyEntry() }
                        )
                    }
                }
                JournalTab.WEEKLY -> {
                    item {
                        WeeklyReviewSection(
                            wentWell = uiState.weeklyWentWell,
                            hard = uiState.weeklyHard,
                            nextStep = uiState.weeklyNextStep,
                            onWentWellChange = { viewModel.updateWeeklyWentWell(it) },
                            onHardChange = { viewModel.updateWeeklyHard(it) },
                            onNextStepChange = { viewModel.updateWeeklyNextStep(it) },
                            onSave = { viewModel.saveWeeklyReview() }
                        )
                    }
                }
            }

            // Past Reflections History Section (With Delete Controls, NO Export)
            item {
                SectionHeader(
                    title = stringResource(R.string.journal_history_title),
                    subtitle = "${uiState.pastEntries.size} reflections stored locally"
                )
            }

            if (uiState.pastEntries.isEmpty()) {
                item {
                    IronCard {
                        EmptyState(
                            title = stringResource(R.string.journal_empty_title),
                            message = stringResource(R.string.journal_empty_desc),
                            icon = Icons.Default.EditNote
                        )
                    }
                }
            } else {
                items(uiState.pastEntries, key = { it.id }) { entry ->
                    PastEntryCard(
                        entry = entry,
                        onDelete = { viewModel.deleteEntry(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) PrimaryGold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) BackgroundDark else TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun DailyJournalSection(
    uiState: com.ironmind.app.ui.viewmodel.JournalUiState,
    onMoodSelected: (String, Int) -> Unit,
    onGratitudeChange: (String) -> Unit,
    onAffirmationChange: (String) -> Unit,
    onJournalTextChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val moods = listOf(
        Pair("Struggling", 1),
        Pair("Heavy", 2),
        Pair("Steady", 3),
        Pair("Focused", 4),
        Pair("Unstoppable", 5)
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Mood Check-in
        IronCard {
            Text(
                text = stringResource(R.string.journal_mood_checkin_title),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                moods.forEach { (moodName, rating) ->
                    val isSelected = uiState.moodRating == rating
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onMoodSelected(moodName, rating) }
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) PrimaryGold else Color(0xFF23242A))
                                .border(
                                    1.dp,
                                    if (isSelected) PrimaryGold else Color(0xFF32343E),
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = rating.toString(),
                                color = if (isSelected) BackgroundDark else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = moodName,
                            color = if (isSelected) PrimaryGold else TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Gratitude Anchor
        IronCard {
            Text(
                text = stringResource(R.string.journal_gratitude_title),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.gratitudeText,
                onValueChange = onGratitudeChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.journal_gratitude_placeholder),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 2
            )
        }

        // Daily Affirmation
        IronCard {
            Text(
                text = stringResource(R.string.journal_affirmation_title),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.affirmationText,
                onValueChange = onAffirmationChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.journal_affirmation_placeholder),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 2
            )
        }

        // Freeform Reflection
        IronCard {
            Text(
                text = "Uncensored Journal Note",
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.journalText,
                onValueChange = onJournalTextChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.journal_entry_placeholder),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 4
            )
        }

        GoldButton(
            text = stringResource(R.string.journal_btn_save) + " (+20 XP)",
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GuidedPromptSection(
    prompt: String,
    answer: String,
    onAnswerChange: (String) -> Unit,
    onShuffle: () -> Unit,
    onSave: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IronCard(hasGoldGlow = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DISCIPLINE PROMPT",
                    color = PrimaryGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                IconButton(onClick = onShuffle, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Shuffle",
                        tint = PrimaryGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = prompt,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = answer,
                onValueChange = onAnswerChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        "Reflect candidly on this question...",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 4
            )
        }

        GoldButton(
            text = "Save Guided Reflection (+20 XP)",
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun WeeklyReviewSection(
    wentWell: String,
    hard: String,
    nextStep: String,
    onWentWellChange: (String) -> Unit,
    onHardChange: (String) -> Unit,
    onNextStepChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IronCard {
            Text(
                text = stringResource(R.string.journal_weekly_went_well),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = wentWell,
                onValueChange = onWentWellChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.journal_victories_placeholder), color = TextSecondary, fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35)
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 2
            )
        }

        IronCard {
            Text(
                text = stringResource(R.string.journal_weekly_hard),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = hard,
                onValueChange = onHardChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.journal_lapses_placeholder), color = TextSecondary, fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35)
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 2
            )
        }

        IronCard {
            Text(
                text = stringResource(R.string.journal_weekly_next_step),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = nextStep,
                onValueChange = onNextStepChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.journal_adjustment_placeholder), color = TextSecondary, fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGold,
                    unfocusedBorderColor = Color(0xFF2C2D35)
                ),
                shape = RoundedCornerShape(8.dp),
                minLines = 2
            )
        }

        GoldButton(
            text = "Complete Weekly Review (+35 XP)",
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PastEntryCard(
    entry: JournalEntryEntity,
    onDelete: () -> Unit
) {
    IronCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = entry.date.toString(),
                    color = PrimaryGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = "Mood: ${entry.mood} (${entry.moodRating}/5)",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = TextSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (entry.text.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.text,
                color = TextPrimary,
                fontSize = 13.sp,
                maxLines = 3
            )
        }
        if (entry.gratitude.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Gratitude: ${entry.gratitude}",
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 2
            )
        }
        if (entry.guidedPromptAnswer.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Prompt: ${entry.guidedPromptAnswer}",
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 2
            )
        }
    }
}
