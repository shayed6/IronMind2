package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.entity.JournalEntryEntity
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.viewmodel.JournalMood
import com.ironmind.shayed.app.ui.viewmodel.JournalTab
import com.ironmind.shayed.app.ui.viewmodel.JournalUiState
import com.ironmind.shayed.app.ui.viewmodel.JournalViewModel
import com.ironmind.shayed.app.util.XpRules
import com.ironmind.shayed.app.util.locale.currentAppLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val appLocale = currentAppLocale()
    val snackbarHostState = remember { SnackbarHostState() }

    val dateFormatter = remember(appLocale) {
        DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", appLocale)
    }
    val selectedDateFormatted = remember(uiState.selectedDate, dateFormatter) {
        uiState.selectedDate.format(dateFormatter)
    }
    val isEditingToday = uiState.selectedDate == LocalDate.now()

    LaunchedEffect(uiState.statusMessageRes) {
        val msgRes = uiState.statusMessageRes
        if (msgRes != null) {
            snackbarHostState.showSnackbar(context.getString(msgRes))
            viewModel.clearStatusMessage()
        }
    }

    val unicodeTextKeyboard = remember {
        KeyboardOptions(
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Sentences,
            autoCorrectEnabled = true,
            imeAction = ImeAction.Default
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.journal_screen_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        val promptText = stringResource(uiState.currentPromptQuestionRes)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .padding(horizontal = 16.dp)
                .testTag("journal_list"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // Privacy & Non-Medical Notice
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.journal_medical_disclaimer),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    )
                }
            }

            // Active Date Chip & Back to Today Control
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isEditingToday) {
                                "${stringResource(R.string.journal_today_badge)} • $selectedDateFormatted"
                            } else {
                                stringResource(R.string.journal_editing_date, selectedDateFormatted)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isEditingToday) {
                        TextButton(
                            onClick = { viewModel.resetToToday() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("journal_back_today_button")
                        ) {
                            Text(
                                text = stringResource(R.string.journal_back_to_today),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Tab Selector: Daily Thoughts / Guided Prompt / Weekly Review
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TabButton(
                        text = stringResource(R.string.journal_tab_daily),
                        isSelected = uiState.selectedTab == JournalTab.DAILY,
                        onClick = { viewModel.selectTab(JournalTab.DAILY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_tab_daily")
                    )
                    TabButton(
                        text = stringResource(R.string.journal_tab_prompts),
                        isSelected = uiState.selectedTab == JournalTab.PROMPTS,
                        onClick = { viewModel.selectTab(JournalTab.PROMPTS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_tab_prompts")
                    )
                    TabButton(
                        text = stringResource(R.string.journal_tab_weekly),
                        isSelected = uiState.selectedTab == JournalTab.WEEKLY,
                        onClick = { viewModel.selectTab(JournalTab.WEEKLY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("journal_tab_weekly")
                    )
                }
            }

            // Active Tab Form
            when (uiState.selectedTab) {
                JournalTab.DAILY -> {
                    dailyJournalSectionItems(
                        uiState = uiState,
                        keyboardOptions = unicodeTextKeyboard,
                        onMoodSelected = { mood -> viewModel.setMood(mood) },
                        onJournalTextChange = { viewModel.updateJournalText(it) },
                        onGratitudeChange = { viewModel.updateGratitudeText(it) },
                        onAffirmationChange = { viewModel.updateAffirmationText(it) },
                        onSave = { viewModel.saveDailyEntry(promptText) }
                    )
                }

                JournalTab.PROMPTS -> {
                    guidedPromptSectionItems(
                        prompt = promptText,
                        answer = uiState.promptAnswer,
                        keyboardOptions = unicodeTextKeyboard,
                        isSaving = uiState.isSaving,
                        onAnswerChange = { viewModel.updatePromptAnswer(it) },
                        onShuffle = { viewModel.nextPrompt() },
                        onSave = { viewModel.saveDailyEntry(promptText) }
                    )
                }

                JournalTab.WEEKLY -> {
                    weeklyReviewSectionItems(
                        wentWell = uiState.weeklyWentWell,
                        hard = uiState.weeklyHard,
                        nextStep = uiState.weeklyNextStep,
                        keyboardOptions = unicodeTextKeyboard,
                        isSaving = uiState.isSaving,
                        onWentWellChange = { viewModel.updateWeeklyWentWell(it) },
                        onHardChange = { viewModel.updateWeeklyHard(it) },
                        onNextStepChange = { viewModel.updateWeeklyNextStep(it) },
                        onSave = { viewModel.saveWeeklyReview() }
                    )
                }
            }

            // Past Reflections History Section (Room Database)
            item {
                SectionHeader(
                    title = stringResource(R.string.journal_history_title),
                    subtitle = stringResource(R.string.journal_history_count, uiState.pastEntries.size)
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
                        formattedDate = remember(entry.date, dateFormatter) {
                            entry.date.format(dateFormatter)
                        },
                        isSelectedDate = entry.date == uiState.selectedDate,
                        onSelectForEdit = { viewModel.selectDate(entry.date) },
                        onDelete = { viewModel.deleteEntry(entry.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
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
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun journalTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
)

@Composable
private fun journalInputTextStyle() = MaterialTheme.typography.bodyLarge.copy(
    color = MaterialTheme.colorScheme.onSurface,
    lineHeight = 24.sp
)

private fun LazyListScope.dailyJournalSectionItems(
    uiState: JournalUiState,
    keyboardOptions: KeyboardOptions,
    onMoodSelected: (JournalMood) -> Unit,
    onJournalTextChange: (String) -> Unit,
    onGratitudeChange: (String) -> Unit,
    onAffirmationChange: (String) -> Unit,
    onSave: () -> Unit
) {
    // 1. Primary Daily Thoughts Input Card (English + Bangla Seamless)
    item(key = "daily_thoughts_card") {
        IronCard(hasGoldGlow = true) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.journal_thought_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = stringResource(R.string.journal_thought_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                OutlinedTextField(
                    value = uiState.journalText,
                    onValueChange = onJournalTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_thought_input"),
                    textStyle = journalInputTextStyle(),
                    keyboardOptions = keyboardOptions,
                    singleLine = false,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.journal_entry_placeholder),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 22.sp
                            )
                        )
                    },
                    colors = journalTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 4
                )
            }
        }
    }

    // 2. Mood Check-in
    item(key = "daily_mood_card") {
        IronCard {
            Text(
                text = stringResource(R.string.journal_mood_checkin_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                JournalMood.entries.forEach { mood ->
                    val isSelected = uiState.moodRating == mood.rating
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onMoodSelected(mood) }
                            .padding(vertical = 6.dp, horizontal = 2.dp)
                            .testTag("journal_mood_${mood.rating}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mood.rating.toString(),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(mood.labelRes),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // 3. Gratitude Anchor (Optional)
    item(key = "daily_gratitude_card") {
        IronCard {
            Text(
                text = stringResource(R.string.journal_gratitude_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.gratitudeText,
                onValueChange = onGratitudeChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_gratitude_input"),
                textStyle = journalInputTextStyle(),
                keyboardOptions = keyboardOptions,
                singleLine = false,
                placeholder = {
                    Text(
                        text = stringResource(R.string.journal_gratitude_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    )
                },
                colors = journalTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )
        }
    }

    // 4. Daily Affirmation (Optional)
    item(key = "daily_affirmation_card") {
        IronCard {
            Text(
                text = stringResource(R.string.journal_affirmation_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.affirmationText,
                onValueChange = onAffirmationChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_affirmation_input"),
                textStyle = journalInputTextStyle(),
                keyboardOptions = keyboardOptions,
                singleLine = false,
                placeholder = {
                    Text(
                        text = stringResource(R.string.journal_affirmation_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    )
                },
                colors = journalTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )
        }
    }

    // 5. Save Button
    item(key = "daily_save_button") {
        GoldButton(
            text = "${stringResource(R.string.journal_btn_save)} (+${XpRules.XP_JOURNAL_DAILY_LOG} XP)",
            onClick = onSave,
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("journal_save_button")
        )
    }
}

private fun LazyListScope.guidedPromptSectionItems(
    prompt: String,
    answer: String,
    keyboardOptions: KeyboardOptions,
    isSaving: Boolean,
    onAnswerChange: (String) -> Unit,
    onShuffle: () -> Unit,
    onSave: () -> Unit
) {
    item(key = "guided_prompt_card") {
        IronCard(hasGoldGlow = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.journal_prompt_badge),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                IconButton(
                    onClick = onShuffle,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("journal_prompt_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.journal_prompt_shuffle_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = prompt,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 24.sp
                )
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = answer,
                onValueChange = onAnswerChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_prompt_input"),
                textStyle = journalInputTextStyle(),
                keyboardOptions = keyboardOptions,
                singleLine = false,
                placeholder = {
                    Text(
                        text = stringResource(R.string.journal_prompt_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    )
                },
                colors = journalTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                minLines = 4
            )
        }
    }

    item(key = "guided_save_button") {
        GoldButton(
            text = "${stringResource(R.string.journal_btn_save_guided)} (+${XpRules.XP_JOURNAL_DAILY_LOG} XP)",
            onClick = onSave,
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("journal_save_guided_button")
        )
    }
}

private fun LazyListScope.weeklyReviewSectionItems(
    wentWell: String,
    hard: String,
    nextStep: String,
    keyboardOptions: KeyboardOptions,
    isSaving: Boolean,
    onWentWellChange: (String) -> Unit,
    onHardChange: (String) -> Unit,
    onNextStepChange: (String) -> Unit,
    onSave: () -> Unit
) {
    item(key = "weekly_went_well_card") {
        IronCard {
            Text(
                text = stringResource(R.string.journal_weekly_went_well),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = wentWell,
                onValueChange = onWentWellChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_weekly_went_well_input"),
                textStyle = journalInputTextStyle(),
                keyboardOptions = keyboardOptions,
                singleLine = false,
                placeholder = {
                    Text(
                        text = stringResource(R.string.journal_victories_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    )
                },
                colors = journalTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )
        }
    }

    item(key = "weekly_hard_card") {
        IronCard {
            Text(
                text = stringResource(R.string.journal_weekly_hard),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = hard,
                onValueChange = onHardChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_weekly_hard_input"),
                textStyle = journalInputTextStyle(),
                keyboardOptions = keyboardOptions,
                singleLine = false,
                placeholder = {
                    Text(
                        text = stringResource(R.string.journal_lapses_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    )
                },
                colors = journalTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )
        }
    }

    item(key = "weekly_next_step_card") {
        IronCard {
            Text(
                text = stringResource(R.string.journal_weekly_next_step),
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = nextStep,
                onValueChange = onNextStepChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_weekly_next_step_input"),
                textStyle = journalInputTextStyle(),
                keyboardOptions = keyboardOptions,
                singleLine = false,
                placeholder = {
                    Text(
                        text = stringResource(R.string.journal_adjustment_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    )
                },
                colors = journalTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                minLines = 2
            )
        }
    }

    item(key = "weekly_save_button") {
        GoldButton(
            text = "${stringResource(R.string.journal_btn_save_weekly)} (+${XpRules.XP_WEEKLY_REVIEW} XP)",
            onClick = onSave,
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("journal_save_weekly_button")
        )
    }
}

@Composable
private fun PastEntryCard(
    entry: JournalEntryEntity,
    formattedDate: String,
    isSelectedDate: Boolean,
    onSelectForEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val moodLabel = stringResource(JournalMood.fromStored(entry.mood, entry.moodRating).labelRes)

    IronCard(
        hasGoldGlow = isSelectedDate,
        onClick = onSelectForEdit,
        modifier = Modifier.testTag("journal_entry_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedDate,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = stringResource(R.string.journal_mood_summary, moodLabel, entry.moodRating),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.journal_tap_to_edit),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("journal_delete_entry_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.journal_btn_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (entry.text.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp
                ),
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (entry.gratitude.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.journal_gratitude_prefix, entry.gratitude),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (entry.affirmation.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.journal_affirmation_prefix, entry.affirmation),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (entry.guidedPromptAnswer.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.journal_prompt_prefix, entry.guidedPromptAnswer),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (entry.weeklyWentWell.isNotBlank() || entry.weeklyNextStep.isNotBlank()) {
            val weeklySummary = listOf(entry.weeklyWentWell, entry.weeklyNextStep)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.journal_weekly_prefix, weeklySummary),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
