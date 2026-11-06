package com.ironmind.app.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ironmind.app.R
import com.ironmind.app.data.repository.LessonWithProgress
import com.ironmind.app.ui.components.*
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.LearningViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningScreen(
    viewModel: LearningViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isBangla = Locale.getDefault().language == "bn"

    val snackbarHostState = remember { SnackbarHostState() }
    val xpAwardedMsg = stringResource(R.string.learning_xp_awarded)

    LaunchedEffect(uiState.justCompletedRewardXp) {
        if (uiState.justCompletedRewardXp != null) {
            snackbarHostState.showSnackbar(xpAwardedMsg)
            viewModel.dismissRewardXp()
        }
    }

    Scaffold(
        containerColor = BackgroundDark,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.learning_screen_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header stats overview card
            item {
                IronCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.learning_screen_title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = TextWhite
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.learning_subtitle),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                            // Ring progress percentage
                            ProgressRing(
                                progress = uiState.completionPercentage / 100f,
                                size = 52.dp,
                                strokeWidth = 5.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Stats row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${stringResource(R.string.learning_stat_completed)}: ${uiState.completedCount}/${uiState.totalCount}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = PrimaryGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = "${uiState.bookmarkedCount} ${stringResource(R.string.learning_tab_bookmarks)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (uiState.completedCount.toFloat() / uiState.totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = PrimaryGold,
                            trackColor = SurfaceOverlay
                        )
                    }
                }
            }

            // Tab row: All / Bookmarks / Completed
            item {
                val tabs = listOf(
                    stringResource(R.string.learning_tab_all),
                    "${stringResource(R.string.learning_tab_bookmarks)} (${uiState.bookmarkedCount})",
                    "${stringResource(R.string.learning_tab_completed)} (${uiState.completedCount})"
                )
                TabRow(
                    selectedTabIndex = uiState.selectedTab,
                    containerColor = SurfaceDark,
                    contentColor = PrimaryGold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = uiState.selectedTab == index,
                            onClick = { viewModel.selectTab(index) },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = if (uiState.selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (uiState.selectedTab == index) PrimaryGold else TextMuted
                                )
                            }
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.learning_search_placeholder),
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryGold)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark,
                        focusedBorderColor = PrimaryGold,
                        unfocusedBorderColor = BorderGoldMuted,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    singleLine = true
                )
            }

            // Category filter chips
            item {
                val categories = listOf(
                    "ALL" to stringResource(R.string.learning_category_all),
                    "Discipline" to stringResource(R.string.learning_category_discipline),
                    "Habit formation" to stringResource(R.string.learning_category_habit),
                    "Focus" to stringResource(R.string.learning_category_focus),
                    "Productivity" to stringResource(R.string.learning_category_productivity),
                    "Mindset" to stringResource(R.string.learning_category_mindset)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { (catKey, label) ->
                        val isSelected = uiState.selectedCategory.equals(catKey, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.selectCategory(catKey) },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) BackgroundDark else TextWhite
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryGold,
                                containerColor = SurfaceDark
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) PrimaryGold else BorderGoldMuted
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }
            }

            // Lessons List
            if (uiState.filteredLessons.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.learning_empty_title),
                        description = stringResource(R.string.learning_empty_desc)
                    )
                }
            } else {
                items(uiState.filteredLessons, key = { it.lesson.id }) { item ->
                    LessonCard(
                        item = item,
                        isBangla = isBangla,
                        onClick = { viewModel.openLesson(item) },
                        onToggleBookmark = { viewModel.toggleBookmark(item.lesson.id) }
                    )
                }
            }

            // Medical/Factual Disclaimer
            item {
                Text(
                    text = stringResource(R.string.learning_disclaimer),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }

            // Banner ad slot at bottom of lesson list
            item {
                AdSlot(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
            }
        }
    }

    // Lesson Detail Full View Modal
    uiState.selectedLesson?.let { lessonWithProgress ->
        LessonDetailDialog(
            item = lessonWithProgress,
            isBangla = isBangla,
            onDismiss = { viewModel.closeLessonDetail() },
            onToggleBookmark = { viewModel.toggleBookmark(lessonWithProgress.lesson.id) },
            onToggleCompleted = { viewModel.toggleCompleted(lessonWithProgress.lesson.id) }
        )
    }
}

@Composable
fun LessonCard(
    item: LessonWithProgress,
    isBangla: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val title = if (isBangla && item.lesson.titleBn.isNotBlank()) item.lesson.titleBn else item.lesson.titleEn
    val body = if (isBangla && item.lesson.bodyBn.isNotBlank()) item.lesson.bodyBn else item.lesson.bodyEn

    IronCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Category, Time & Bookmark Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(PrimaryGold.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .border(1.dp, PrimaryGold.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = item.lesson.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryGold,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                        )
                    }

                    Text(
                        text = stringResource(R.string.learning_card_min_read, item.lesson.estimatedMinutes),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    )

                    if (item.completed) {
                        Box(
                            modifier = Modifier
                                .background(SuccessGreen.copy(alpha = 0.2f), CircleShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "DONE",
                                color = SuccessGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (item.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (item.bookmarked) PrimaryGold else TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    fontSize = 16.sp
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Body excerpt
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = TextMuted,
                    lineHeight = 18.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Exercise teaser
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FitnessCenter,
                    contentDescription = null,
                    tint = PrimaryGold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.learning_card_exercise_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = PrimaryGold,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Default.ArrowForwardIos,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun LessonDetailDialog(
    item: LessonWithProgress,
    isBangla: Boolean,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleCompleted: () -> Unit
) {
    val title = if (isBangla && item.lesson.titleBn.isNotBlank()) item.lesson.titleBn else item.lesson.titleEn
    val body = if (isBangla && item.lesson.bodyBn.isNotBlank()) item.lesson.bodyBn else item.lesson.bodyEn
    val exercise = if (isBangla && item.lesson.exerciseBn.isNotBlank()) item.lesson.exerciseBn else item.lesson.exerciseEn

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = BackgroundDark,
            topBar = {
                AppTopBar(
                    title = item.lesson.category,
                    canNavigateBack = true,
                    onNavigateBack = onDismiss,
                    actions = {
                        IconButton(onClick = onToggleBookmark) {
                            Icon(
                                imageVector = if (item.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (item.bookmarked) PrimaryGold else TextWhite
                            )
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Header meta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(PrimaryGold.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .border(1.dp, PrimaryGold.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = item.lesson.category,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.learning_card_min_read, item.lesson.estimatedMinutes),
                            style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Title
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = TextWhite,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 30.sp
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Body content
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Color(0xFFD4D4D8),
                        lineHeight = 26.sp,
                        fontSize = 15.sp
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Practical Exercise Box
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    shape = RoundedCornerShape(12.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(PrimaryGold.copy(alpha = 0.4f)),
                        width = 1.dp
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(PrimaryGold.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    tint = PrimaryGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.learning_card_exercise_label),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = PrimaryGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = exercise,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = TextWhite,
                                lineHeight = 22.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Complete Action Button
                if (item.completed) {
                    OutlinedGoldButton(
                        text = stringResource(R.string.learning_btn_completed),
                        onClick = onToggleCompleted,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    GoldButton(
                        text = stringResource(R.string.learning_btn_mark_completed),
                        onClick = onToggleCompleted,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Disclaimer note
                Text(
                    text = stringResource(R.string.learning_disclaimer),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Banner ad slot at bottom of lesson detail view
                AdSlot(modifier = Modifier.padding(bottom = 16.dp))
            }
        }
    }
}
