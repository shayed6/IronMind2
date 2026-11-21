package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.entity.DailyAffirmationEntity
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.AffirmationFilter
import com.ironmind.shayed.app.ui.viewmodel.DailyAffirmationsViewModel

@Composable
fun DailyAffirmationsScreen(
    viewModel: DailyAffirmationsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val primaryGold = MaterialTheme.colorScheme.primary

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingQuote by remember { mutableStateOf<DailyAffirmationEntity?>(null) }

    val starterQuotes = listOf(
        stringResource(R.string.affirmations_starter_1_quote) to stringResource(R.string.affirmations_starter_1_author),
        stringResource(R.string.affirmations_starter_2_quote) to stringResource(R.string.affirmations_starter_2_author),
        stringResource(R.string.affirmations_starter_3_quote) to stringResource(R.string.affirmations_starter_3_author),
        stringResource(R.string.affirmations_starter_4_quote) to stringResource(R.string.affirmations_starter_4_author)
    )

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.affirmations_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingQuote = null
                    showEditorDialog = true
                },
                containerColor = PrimaryGold,
                contentColor = Color(0xFF1A1A1A),
                modifier = Modifier.testTag("add_affirmation_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.affirmations_add_button)
                )
            }
        }
    ) { paddingValues ->
        AppBackground {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 14.dp, bottom = 92.dp)
            ) {
                // Featured / Spotlight Quote Hero Card
                item {
                    val featured = uiState.featuredQuote
                    IronCard(hasGoldGlow = true) {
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
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(primaryGold.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = primaryGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.affirmations_today_spotlight).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = primaryGold,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }

                            if (uiState.totalCount > 1) {
                                IconButton(
                                    onClick = { viewModel.cycleFeaturedQuote() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("next_affirmation_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = stringResource(R.string.affirmations_next_quote),
                                        tint = primaryGold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (featured != null) "“${featured.quote}”" else stringResource(R.string.home_quote),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.SemiBold,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 24.sp
                            )
                        )

                        if (featured != null && featured.author.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "— ${featured.author}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = primaryGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.affirmations_saved_count, uiState.totalCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                // Filter Chips Row
                if (uiState.affirmations.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AffirmationFilter.entries.forEach { filter ->
                                TagChip(
                                    text = filterLabel(filter),
                                    isSelected = uiState.selectedFilter == filter,
                                    onClick = { viewModel.selectFilter(filter) },
                                    modifier = Modifier.testTag("affirmation_filter_${filter.key.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Empty State vs Saved Quotes List
                if (uiState.filteredAffirmations.isEmpty()) {
                    item {
                        IronCard {
                            EmptyState(
                                title = stringResource(R.string.affirmations_empty_title),
                                message = stringResource(R.string.affirmations_empty_desc),
                                icon = Icons.Default.FormatQuote,
                                actionButton = {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GoldButton(
                                            text = stringResource(R.string.affirmations_add_button),
                                            onClick = {
                                                editingQuote = null
                                                showEditorDialog = true
                                            },
                                            leadingIcon = Icons.Default.Add
                                        )
                                        if (uiState.affirmations.isEmpty()) {
                                            OutlinedGoldButton(
                                                text = stringResource(R.string.affirmations_load_starter),
                                                onClick = { viewModel.seedStarterQuotes(starterQuotes) }
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredAffirmations,
                        key = { it.id }
                    ) { affirmation ->
                        AffirmationQuoteCard(
                            affirmation = affirmation,
                            categoryLabel = categoryLabel(affirmation.category),
                            isDark = isDark,
                            onToggleFavorite = { viewModel.toggleFavorite(affirmation) },
                            onEdit = {
                                editingQuote = affirmation
                                showEditorDialog = true
                            },
                            onDelete = { viewModel.deleteAffirmation(affirmation.id) }
                        )
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        AffirmationEditorDialog(
            initialQuote = editingQuote,
            onDismiss = { showEditorDialog = false },
            onSave = { quote, author, category, isFavorite ->
                viewModel.saveAffirmation(
                    quote = quote,
                    author = author,
                    category = category,
                    isFavorite = isFavorite,
                    editingId = editingQuote?.id ?: 0L
                )
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun AffirmationQuoteCard(
    affirmation: DailyAffirmationEntity,
    categoryLabel: String,
    isDark: Boolean,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val primaryGold = MaterialTheme.colorScheme.primary
    val badgeBg = if (isDark) GlassDarkIconBg else GlassLightIconBg
    val badgeBorder = if (isDark) GlassDarkIconBorder else GlassLightIconBorder

    IronCard(
        hasGoldGlow = affirmation.isFavorite,
        modifier = Modifier.testTag("affirmation_card_${affirmation.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = primaryGold,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("affirmation_fav_${affirmation.id}")
                ) {
                    Icon(
                        imageVector = if (affirmation.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = stringResource(R.string.affirmations_favorite_cd),
                        tint = if (affirmation.isFavorite) primaryGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("affirmation_edit_${affirmation.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.affirmations_edit_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("affirmation_delete_${affirmation.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.affirmations_delete_cd),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "“${affirmation.quote}”",
            style = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                lineHeight = 22.sp
            )
        )

        if (affirmation.author.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "— ${affirmation.author}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun AffirmationEditorDialog(
    initialQuote: DailyAffirmationEntity?,
    onDismiss: () -> Unit,
    onSave: (quote: String, author: String, category: String, isFavorite: Boolean) -> Unit
) {
    var quoteText by remember(initialQuote) { mutableStateOf(initialQuote?.quote ?: "") }
    var authorText by remember(initialQuote) { mutableStateOf(initialQuote?.author ?: "") }
    var selectedCategory by remember(initialQuote) {
        mutableStateOf(initialQuote?.category ?: DailyAffirmationEntity.CATEGORY_CUSTOM)
    }
    var isFavorite by remember(initialQuote) { mutableStateOf(initialQuote?.isFavorite ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(
                    if (initialQuote == null) {
                        R.string.affirmations_dialog_add_title
                    } else {
                        R.string.affirmations_dialog_edit_title
                    }
                ),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { quoteText = it },
                    label = { Text(stringResource(R.string.affirmations_quote_label)) },
                    placeholder = { Text(stringResource(R.string.affirmations_quote_placeholder)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("affirmation_quote_input")
                )

                OutlinedTextField(
                    value = authorText,
                    onValueChange = { authorText = it },
                    label = { Text(stringResource(R.string.affirmations_author_label)) },
                    placeholder = { Text(stringResource(R.string.affirmations_author_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("affirmation_author_input")
                )

                Text(
                    text = stringResource(R.string.affirmations_category_label),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyAffirmationEntity.ALL_CATEGORIES.forEach { category ->
                        TagChip(
                            text = categoryLabel(category),
                            isSelected = selectedCategory == category,
                            onClick = { selectedCategory = category }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.affirmations_mark_favorite),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Switch(
                        checked = isFavorite,
                        onCheckedChange = { isFavorite = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(quoteText, authorText, selectedCategory, isFavorite) },
                enabled = quoteText.isNotBlank(),
                modifier = Modifier.testTag("affirmation_save_button")
            ) {
                Text(stringResource(R.string.affirmations_save_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.affirmations_cancel_button))
            }
        }
    )
}

@Composable
private fun filterLabel(filter: AffirmationFilter): String = when (filter) {
    AffirmationFilter.ALL -> stringResource(R.string.affirmations_filter_all)
    AffirmationFilter.FAVORITES -> stringResource(R.string.affirmations_filter_favorites)
    AffirmationFilter.DISCIPLINE -> stringResource(R.string.affirmations_cat_discipline)
    AffirmationFilter.MINDSET -> stringResource(R.string.affirmations_cat_mindset)
    AffirmationFilter.RESILIENCE -> stringResource(R.string.affirmations_cat_resilience)
    AffirmationFilter.FOCUS -> stringResource(R.string.affirmations_cat_focus)
    AffirmationFilter.CUSTOM -> stringResource(R.string.affirmations_cat_custom)
}

@Composable
private fun categoryLabel(category: String): String = when (category) {
    DailyAffirmationEntity.CATEGORY_DISCIPLINE -> stringResource(R.string.affirmations_cat_discipline)
    DailyAffirmationEntity.CATEGORY_MINDSET -> stringResource(R.string.affirmations_cat_mindset)
    DailyAffirmationEntity.CATEGORY_RESILIENCE -> stringResource(R.string.affirmations_cat_resilience)
    DailyAffirmationEntity.CATEGORY_FOCUS -> stringResource(R.string.affirmations_cat_focus)
    else -> stringResource(R.string.affirmations_cat_custom)
}
