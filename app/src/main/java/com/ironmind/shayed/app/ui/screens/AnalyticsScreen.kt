package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.repository.AnalyticsRange
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.AnalyticsViewModel
import com.ironmind.shayed.app.util.locale.currentAppLocale
import java.time.format.DateTimeFormatter

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val summary = uiState.summary

    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val primaryGoldColor = MaterialTheme.colorScheme.primary
    val emptyCellColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = stringResource(R.string.analytics_screen_title),
            canNavigateBack = false
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp)
        ) {
            // Range Filter Tabs: 7D / 30D / 90D / 1Y
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnalyticsRange.values().forEach { range ->
                        val isSelected = uiState.selectedRange == range
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { viewModel.setRange(range) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = range.label,
                                color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Consistency Gold Bar Chart (Drawn via Compose Canvas)
            item {
                IronCard(hasGoldGlow = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.analytics_chart_consistency),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Daily discipline score • Range: ${uiState.selectedRange.label}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "${((summary?.habitConsistencyRate ?: 0f) * 100).toInt()}% Avg",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val dataPoints = summary?.dailyConsistencyScores ?: emptyList()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barCount = dataPoints.size.coerceAtLeast(1)
                            val totalWidth = size.width
                            val totalHeight = size.height
                            val spacing = 8.dp.toPx()
                            val barWidth = ((totalWidth - (spacing * (barCount - 1))) / barCount).coerceAtLeast(4.dp.toPx())

                            // Draw subtle grid line at 50%
                            drawLine(
                                color = outlineColor,
                                start = Offset(0f, totalHeight * 0.5f),
                                end = Offset(totalWidth, totalHeight * 0.5f),
                                strokeWidth = 1.dp.toPx()
                            )

                            dataPoints.forEachIndexed { index, pair ->
                                val score = pair.second.coerceIn(0.0f, 1.0f)
                                val barHeight = totalHeight * score
                                val left = index * (barWidth + spacing)
                                val top = totalHeight - barHeight

                                if (barHeight > 0f) {
                                    drawRoundRect(
                                        color = primaryGoldColor,
                                        topLeft = Offset(left, top),
                                        size = Size(barWidth, barHeight),
                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val firstDate = dataPoints.firstOrNull()?.first
                        val lastDate = dataPoints.lastOrNull()?.first
                        val appLocale = currentAppLocale()
                        val formatter = DateTimeFormatter.ofPattern("MMM d", appLocale)
                        Text(
                            text = firstDate?.format(formatter) ?: "",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                        Text(
                            text = lastDate?.format(formatter) ?: "Today",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Metric Summary 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            title = stringResource(R.string.analytics_metric_habit_rate),
                            value = "${((summary?.habitConsistencyRate ?: 0f) * 100).toInt()}%",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = stringResource(R.string.analytics_metric_focus_time),
                            value = "${String.format("%.1f", summary?.totalFocusHours ?: 0f)}h",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            title = stringResource(R.string.analytics_metric_goal_progress),
                            value = "${((summary?.goalCompletionRate ?: 0f) * 100).toInt()}%",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = stringResource(R.string.analytics_metric_total_xp),
                            value = "${summary?.totalXpEarned ?: 0} XP",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Calendar Heatmap Section
            item {
                IronCard {
                    Text(
                        text = stringResource(R.string.analytics_heatmap_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = stringResource(R.string.analytics_heatmap_desc),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val heatmap = summary?.heatmapDays ?: emptyList()
                    // Render 4 rows of 7 days
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        heatmap.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                week.forEach { (_, intensity) ->
                                    val cellColor = when (intensity) {
                                        4 -> primaryGoldColor
                                        3 -> primaryGoldColor.copy(alpha = 0.75f)
                                        2 -> primaryGoldColor.copy(alpha = 0.50f)
                                        1 -> primaryGoldColor.copy(alpha = 0.25f)
                                        else -> emptyCellColor
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cellColor)
                                            .border(1.dp, outlineColor, RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Privacy Notice (Explicitly NO report export, all Room data)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .border(1.dp, outlineColor, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.analytics_privacy_note),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}
