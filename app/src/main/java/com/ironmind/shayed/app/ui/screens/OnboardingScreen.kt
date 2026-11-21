package com.ironmind.shayed.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.GoldButton
import com.ironmind.shayed.app.ui.components.IronCard
import com.ironmind.shayed.app.ui.theme.*

@Composable
fun OnboardingScreen(
    onCompleteOnboarding: (selectedGoals: Set<String>) -> Unit,
    onToggleLanguage: (() -> Unit)? = null,
    currentLanguageCode: String = "en"
) {
    var currentPage by remember { mutableIntStateOf(0) }
    val totalPages = 3

    // State for Page 2: Goals
    val selectedGoals = remember { mutableStateListOf<String>() }

    // State for Page 3: Mandatory Local Privacy Checkbox
    var isConfirmedLocalOnly by remember { mutableStateOf(false) }

    val goalsList = listOf(
        R.string.goal_discipline to "Discipline",
        R.string.goal_habits to "Habits",
        R.string.goal_focus to "Focus",
        R.string.goal_goals to "Goals",
        R.string.goal_self_control to "Self-control"
    )

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Page Indicator Dots
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(totalPages) { index ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (currentPage == index) 24.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (currentPage == index) PrimaryGold else SurfaceVariantDark
                                )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Language Toggle Pill
                    if (onToggleLanguage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceDark,
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderGoldMuted),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleLanguage() }
                        ) {
                            Text(
                                text = if (currentLanguageCode == "bn") "English" else "বাংলা",
                                color = PrimaryGold,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Skip button (visible on pages 0 and 1)
                    if (currentPage < 2) {
                        TextButton(onClick = { currentPage = 2 }) {
                            Text(
                                text = stringResource(R.string.btn_skip),
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp)
            ) {
                var isSaving by remember { mutableStateOf(false) }
                if (currentPage < 2) {
                    GoldButton(
                        text = stringResource(R.string.btn_next),
                        onClick = { currentPage += 1 }
                    )
                } else {
                    GoldButton(
                        text = stringResource(R.string.btn_get_started),
                        enabled = isConfirmedLocalOnly && !isSaving,
                        onClick = {
                            if (!isSaving) {
                                isSaving = true
                                onCompleteOnboarding(selectedGoals.toSet())
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            when (currentPage) {
                0 -> {
                    // Page 1: Welcome to IRON MIND
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                 .size(96.dp)
                                 .background(SurfaceDark, shape = RoundedCornerShape(24.dp))
                                 .border(1.5.dp, PrimaryGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_logo),
                                contentDescription = null,
                                modifier = Modifier.size(68.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        Text(
                            text = stringResource(R.string.onboarding_1_title),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.onboarding_1_subtitle),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = PrimaryGold,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.onboarding_1_body),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = TextSecondary,
                                lineHeight = 24.sp
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }

                1 -> {
                    // Page 2: Set Your Goals (multi-select)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_2_title),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.onboarding_2_subtitle),
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Goal Options
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            goalsList.forEach { (resId, key) ->
                                val isSelected = selectedGoals.contains(key)
                                val text = stringResource(resId)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isSelected) SurfaceDark else SurfaceDark.copy(alpha = 0.5f))
                                        .border(
                                            1.5.dp,
                                            if (isSelected) PrimaryGold else SurfaceVariantDark,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            if (isSelected) selectedGoals.remove(key)
                                            else selectedGoals.add(key)
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) TextPrimary else TextSecondary
                                        )
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) PrimaryGold else SurfaceVariantDark),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = BackgroundDark,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(R.string.goal_select_hint),
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                        )
                    }
                }

                2 -> {
                    // Page 3: Local Storage & Privacy Notice with "I understand" Checkbox
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(SurfaceDark, shape = RoundedCornerShape(20.dp))
                                .border(1.5.dp, ErrorSubtle.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = PrimaryGold,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = stringResource(R.string.onboarding_3_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.onboarding_3_warning_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        IronCard {
                            Text(
                                text = stringResource(R.string.onboarding_3_body),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = TextSecondary,
                                    lineHeight = 22.sp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Checkbox Confirmation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { isConfirmedLocalOnly = !isConfirmedLocalOnly }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isConfirmedLocalOnly,
                                onCheckedChange = { isConfirmedLocalOnly = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = PrimaryGold,
                                    checkmarkColor = BackgroundDark,
                                    uncheckedColor = TextSecondary
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.onboarding_3_checkbox),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isConfirmedLocalOnly) TextPrimary else TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
