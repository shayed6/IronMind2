package com.ironmind.shayed.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.DailyConsistencyPoint
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyConsistencyStreakCard(
    points: List<DailyConsistencyPoint>,
    streakDays: Int,
    averagePercent: Int,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    appLocale: Locale,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val accentGold = if (isDark) PrimaryGold else PrimaryGoldDark
    val barGoldTop = PrimaryGold
    val barGoldBottom = if (isDark) PrimaryGoldDark.copy(alpha = 0.72f) else PrimaryGold.copy(alpha = 0.65f)
    val goalGreenTop = SuccessGreen
    val goalGreenBottom = SuccessGreen.copy(alpha = 0.62f)
    val trackColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    } else {
        GlassLightIconBg.copy(alpha = 0.85f)
    }
    val gridLineColor = if (isDark) {
        GlassDarkBorderStart.copy(alpha = 0.65f)
    } else {
        GlassLightBorderEnd.copy(alpha = 0.75f)
    }
    val splineColor = if (isDark) PrimaryGold else PrimaryGoldDark
    val nodeCenterColor = if (isDark) GlassDarkFillBottom else SurfaceCardLight
    val onSurface = MaterialTheme.colorScheme.onBackground
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val numberFormatter = remember(appLocale) {
        NumberFormat.getIntegerInstance(appLocale)
    }
    val safeSelectedIndex = if (points.isNotEmpty()) {
        selectedIndex.coerceIn(0, points.lastIndex)
    } else {
        0
    }
    val selectedPoint = points.getOrNull(safeSelectedIndex)

    var chartRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(points.size) {
        chartRevealed = true
    }
    val animProgress by animateFloatAsState(
        targetValue = if (chartRevealed) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "weekly_consistency_chart_anim"
    )

    IronCard(
        modifier = modifier.testTag("weekly_consistency_streak_card"),
        hasGoldGlow = true
    ) {
        // Header: Title + Subtitle and Streak/Avg Pill Badges
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_weekly_streak_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = onSurface
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_weekly_streak_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = onSurfaceVariant
                        )
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StreakMetricPill(
                    icon = Icons.Default.LocalFireDepartment,
                    text = stringResource(R.string.home_weekly_streak_badge, streakDays),
                    tint = if (streakDays > 0) accentGold else onSurfaceVariant,
                    isHighlighted = streakDays > 0,
                    isDark = isDark
                )
                StreakMetricPill(
                    icon = Icons.Default.AutoGraph,
                    text = stringResource(R.string.home_weekly_avg_badge, averagePercent),
                    tint = if (averagePercent >= 50) SuccessGreen else onSurfaceVariant,
                    isHighlighted = false,
                    isDark = isDark
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (points.isNotEmpty()) {
            // D3-inspired multi-layer chart: dashed reference gridlines, capsule tracks, gradient bars, and smooth cubic spline + area
            val axisWidth = 36.dp
            val chartHeight = 144.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(axisWidth)
                        .height(chartHeight)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "${numberFormatter.format(100)}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = onSurfaceVariant
                        )
                    )
                    Text(
                        text = "${numberFormatter.format(50)}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = onSurfaceVariant
                        )
                    )
                    Text(
                        text = "${numberFormatter.format(0)}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = onSurfaceVariant
                        )
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(chartHeight)
                ) {
                    val count = points.size
                    val topPad = 10.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val colWidth = size.width / count.toFloat()
                    val barWidth = (colWidth * 0.42f).coerceIn(10.dp.toPx(), 24.dp.toPx())
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)

                    // 100%, 50%, 0% dashed reference lines
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = topPad + usableHeight * fraction
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (fraction < 1f) dashEffect else null
                        )
                    }

                    val nodeOffsets = ArrayList<Offset>(count)

                    points.forEachIndexed { index, point ->
                        val centerX = colWidth * index + (colWidth / 2f)
                        val barLeft = centerX - (barWidth / 2f)
                        val isSelected = index == safeSelectedIndex

                        // Selected column subtle aura
                        if (isSelected) {
                            drawRoundRect(
                                color = accentGold.copy(alpha = if (isDark) 0.14f else 0.12f),
                                topLeft = Offset(barLeft - 5.dp.toPx(), topPad - 4.dp.toPx()),
                                size = Size(barWidth + 10.dp.toPx(), usableHeight + 8.dp.toPx()),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                        }

                        // Background capsule track
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(barLeft, topPad),
                            size = Size(barWidth, usableHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )

                        val animatedRatio = (point.completionRatio.coerceIn(0f, 1f) * animProgress)
                        val barHeight = (usableHeight * animatedRatio).coerceAtLeast(
                            if (point.completionRatio > 0f) 6.dp.toPx() * animProgress else 0f
                        )
                        val barTop = topPad + usableHeight - barHeight

                        if (barHeight > 0f) {
                            val fillTopColor = if (point.isGoalMet) goalGreenTop else barGoldTop
                            val fillBottomColor = if (point.isGoalMet) goalGreenBottom else barGoldBottom
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(fillTopColor, fillBottomColor),
                                    startY = barTop,
                                    endY = topPad + usableHeight
                                ),
                                topLeft = Offset(barLeft, barTop),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }

                        val nodeY = topPad + usableHeight * (1f - animatedRatio)
                        nodeOffsets.add(Offset(centerX, nodeY))
                    }

                    // Smooth cubic Bezier trend curve + translucent gradient area underneath
                    if (nodeOffsets.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(nodeOffsets.first().x, nodeOffsets.first().y)
                            for (i in 0 until nodeOffsets.lastIndex) {
                                val p0 = nodeOffsets[i]
                                val p1 = nodeOffsets[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }

                        val baselineY = topPad + usableHeight
                        val areaPath = Path().apply {
                            addPath(linePath)
                            lineTo(nodeOffsets.last().x, baselineY)
                            lineTo(nodeOffsets.first().x, baselineY)
                            close()
                        }

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    splineColor.copy(alpha = if (isDark) 0.22f else 0.18f),
                                    Color.Transparent
                                ),
                                startY = topPad,
                                endY = baselineY
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = splineColor,
                            style = Stroke(
                                width = 2.25.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Nodes on spline curve
                    nodeOffsets.forEachIndexed { index, offset ->
                        val point = points[index]
                        val isSelected = index == safeSelectedIndex
                        val nodeColor = if (point.isGoalMet) SuccessGreen else splineColor

                        if (isSelected) {
                            drawCircle(
                                color = nodeColor.copy(alpha = 0.28f),
                                radius = 7.5.dp.toPx(),
                                center = offset
                            )
                        }
                        drawCircle(
                            color = nodeColor,
                            radius = if (isSelected) 4.5.dp.toPx() else 3.5.dp.toPx(),
                            center = offset
                        )
                        drawCircle(
                            color = nodeCenterColor,
                            radius = if (isSelected) 2.dp.toPx() else 1.5.dp.toPx(),
                            center = offset
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 7 Interactive Day Columns aligned directly under the chart bars (>= 48.dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(axisWidth))

                points.forEachIndexed { index, point ->
                    val isSelected = index == safeSelectedIndex
                    val isToday = index == points.lastIndex
                    val dayLabel = remember(point.date, appLocale) {
                        point.date.dayOfWeek.getDisplayName(TextStyle.NARROW, appLocale)
                    }

                    val pillBg = if (isSelected) {
                        accentGold.copy(alpha = if (isDark) 0.20f else 0.14f)
                    } else {
                        Color.Transparent
                    }
                    val pillBorder = if (isSelected) {
                        accentGold.copy(alpha = 0.65f)
                    } else {
                        Color.Transparent
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBg)
                            .border(1.dp, pillBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelectDay(index) }
                            .padding(vertical = 6.dp)
                            .testTag("weekly_streak_day_$index"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> accentGold
                                    isToday -> onSurface
                                    else -> onSurfaceVariant
                                }
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        point.isGoalMet -> SuccessGreen
                                        point.completionRatio > 0f -> accentGold
                                        else -> onSurfaceVariant.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val hasAnySevenDayActivity = points.any {
                it.completionRatio > 0f || it.habitsDone > 0 || it.focusMinutes > 0 || it.isSelfControlClean
            }

            if (!hasAnySevenDayActivity) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isDark) {
                                GlassDarkIconBg.copy(alpha = 0.7f)
                            } else {
                                GlassLightIconBg.copy(alpha = 0.85f)
                            }
                        )
                        .border(
                            1.dp,
                            if (isDark) GlassDarkIconBorder else GlassLightIconBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoGraph,
                        contentDescription = null,
                        tint = accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_weekly_streak_empty_tip),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    )
                }
            } else if (selectedPoint != null) {
                val formattedDate = remember(selectedPoint.date, appLocale) {
                    selectedPoint.date.format(DateTimeFormatter.ofPattern("EEE, MMM d", appLocale))
                }
                val percentInt = (selectedPoint.completionRatio * 100f).roundToInt().coerceIn(0, 100)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isDark) {
                                GlassDarkIconBg.copy(alpha = 0.75f)
                            } else {
                                GlassLightIconBg.copy(alpha = 0.90f)
                            }
                        )
                        .border(
                            1.dp,
                            if (isDark) GlassDarkIconBorder else GlassLightIconBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_weekly_day_score_label, formattedDate, percentInt),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = onSurface
                            )
                        )

                        if (selectedPoint.isGoalMet) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = stringResource(R.string.home_weekly_goal_met),
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.home_weekly_goal_met),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (selectedPoint.habitsTotal > 0) {
                            BreakdownChip(
                                icon = Icons.Default.CheckCircle,
                                text = stringResource(
                                    R.string.home_weekly_day_habits_chip,
                                    selectedPoint.habitsDone,
                                    selectedPoint.habitsTotal
                                ),
                                tint = if (selectedPoint.habitsDone > 0) SuccessGreen else onSurfaceVariant,
                                isDark = isDark
                            )
                        }
                        BreakdownChip(
                            icon = Icons.Default.Timer,
                            text = stringResource(
                                R.string.home_weekly_day_focus_chip,
                                selectedPoint.focusMinutes
                            ),
                            tint = if (selectedPoint.focusMinutes > 0) accentGold else onSurfaceVariant,
                            isDark = isDark
                        )
                        if (selectedPoint.isSelfControlClean) {
                            BreakdownChip(
                                icon = Icons.Default.Shield,
                                text = stringResource(R.string.home_weekly_day_clean_chip),
                                tint = SuccessGreen,
                                isDark = isDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakMetricPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    isHighlighted: Boolean,
    isDark: Boolean
) {
    val bg = when {
        isHighlighted && isDark -> PrimaryGold.copy(alpha = 0.16f)
        isHighlighted -> PrimaryGold.copy(alpha = 0.14f)
        isDark -> GlassDarkIconBg
        else -> GlassLightIconBg
    }
    val border = when {
        isHighlighted -> PrimaryGold.copy(alpha = 0.45f)
        isDark -> GlassDarkIconBorder
        else -> GlassLightIconBorder
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isHighlighted) tint else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun BreakdownChip(
    icon: ImageVector,
    text: String,
    tint: Color,
    isDark: Boolean
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isDark) GlassDarkFillTop.copy(alpha = 0.7f) else SurfaceCardLight.copy(alpha = 0.85f)
            )
            .border(
                1.dp,
                if (isDark) GlassDarkBorderStart.copy(alpha = 0.5f) else GlassLightBorderEnd.copy(alpha = 0.7f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
