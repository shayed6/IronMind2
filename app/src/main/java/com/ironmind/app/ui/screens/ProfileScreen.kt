package com.ironmind.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ironmind.app.R
import com.ironmind.app.ui.components.*
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.ProfileViewModel
import com.ironmind.app.util.LevelBadgeArtwork
import java.util.Locale

data class ProfileMenuItem(
    val titleRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val isPrimary: Boolean = false,
    val badgeTextRes: Int? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateToActions: () -> Unit,
    onNavigateToFaith: () -> Unit,
    onNavigateToRewards: () -> Unit,
    onNavigateToGoals: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToLearning: () -> Unit,
    onNavigateToAffirmations: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToTerms: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isBangla = Locale.getDefault().language == "bn"

    // Dialogs for info modals
    var showAboutDialog by remember { mutableStateOf(false) }
    var showAvatarOptions by remember { mutableStateOf(false) }

    // Photo picker for optional local avatar
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.setAvatarUri(uri.toString())
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.profile_title),
                canNavigateBack = false,
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.primary)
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Header Card: Avatar + "Comrade" + Level & XP + Level Badge
            IronCard(hasGoldGlow = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Avatar & Level Badge Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatar (Default App Logo or Local Photo)
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .clickable { showAvatarOptions = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "IM",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                            )
                        }

                        // Level Badge Artwork Display
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            LevelBadgeArtwork(
                                tier = uiState.currentTier,
                                size = 56.dp,
                                showGlow = true
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isBangla) uiState.currentTier.nameBn else uiState.currentTier.nameEn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = uiState.currentTier.primaryColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Title: Strictly "Comrade" (NO name field, NO editing)
                    Text(
                        text = stringResource(R.string.profile_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )

                    Text(
                        text = "${stringResource(R.string.challenges_level_label)} ${uiState.level} • ${if (isBangla) uiState.currentTier.nameBn else uiState.currentTier.nameEn}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tier supportive quote
                    Text(
                        text = if (isBangla) uiState.currentTier.subtitleBn else uiState.currentTier.subtitleEn,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // XP Progress Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${uiState.xpInLevel} / ${uiState.xpThreshold} XP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = "${uiState.xp} Total XP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = PrimaryGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { uiState.progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimaryGold,
                        trackColor = SurfaceOverlay
                    )
                }
            }

            // Menu List
            val menuItems = listOf(
                ProfileMenuItem(R.string.profile_menu_actions, Icons.Default.Tune, onNavigateToActions, isPrimary = true),
                ProfileMenuItem(R.string.faith_feature_title, Icons.Default.SelfImprovement, onNavigateToFaith, isPrimary = true),
                ProfileMenuItem(R.string.profile_menu_rewards, Icons.Default.CardGiftcard, onNavigateToRewards, isPrimary = false, badgeTextRes = R.string.badge_coming_soon),
                ProfileMenuItem(R.string.profile_menu_goals, Icons.Default.Flag, onNavigateToGoals, isPrimary = true),
                ProfileMenuItem(R.string.profile_menu_settings, Icons.Default.Settings, onNavigateToSettings, isPrimary = true),
                ProfileMenuItem(R.string.profile_menu_notifications, Icons.Default.Notifications, onNavigateToReminders),
                ProfileMenuItem(R.string.affirmations_title, Icons.Default.FormatQuote, onNavigateToAffirmations, isPrimary = true),
                ProfileMenuItem(R.string.profile_menu_learning, Icons.Default.MenuBook, onNavigateToLearning),
                ProfileMenuItem(R.string.profile_menu_about, Icons.Default.Info, { showAboutDialog = true }),
                ProfileMenuItem(R.string.profile_menu_share, Icons.Default.Share, {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, "IRON MIND: Privacy-first discipline & self-improvement. No cloud. No distractions.")
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share IRON MIND"))
                }),
                ProfileMenuItem(R.string.profile_menu_privacy, Icons.Default.Shield, onNavigateToPrivacy),
                ProfileMenuItem(R.string.profile_menu_terms, Icons.Default.Description, onNavigateToTerms)
            )

            IronCard {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    menuItems.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { item.onClick() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            if (item.isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (item.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(item.titleRes),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (item.isPrimary) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (item.badgeTextRes != null) {
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(100.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(item.badgeTextRes),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (index < menuItems.size - 1) {
                            Divider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            // Onboarding Replay Action
            OutlinedGoldButton(
                text = stringResource(R.string.profile_replay_onboarding),
                onClick = onReplayOnboarding,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Avatar Selection Modal
    if (showAvatarOptions) {
        AlertDialog(
            onDismissRequest = { showAvatarOptions = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.profile_avatar_change),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showAvatarOptions = false
                            imagePicker.launch("image/*")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.profile_pick_gallery), color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showAvatarOptions = false
                            viewModel.setAvatarUri(null)
                        },
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.profile_avatar_reset), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAvatarOptions = false }) {
                    Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Level Tier Celebration Dialog (Calm Celebration: "Comrade, you reached Steel!")
    uiState.celebrationTier?.let { tier ->
        Dialog(onDismissRequest = { viewModel.dismissCelebration() }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(tier.primaryColor.copy(alpha = 0.7f)),
                    width = 2.dp
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LevelBadgeArtwork(tier = tier, size = 80.dp, showGlow = true)

                    Text(
                        text = stringResource(
                            R.string.profile_celebration_title,
                            if (isBangla) tier.nameBn else tier.nameEn
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = tier.primaryColor,
                            fontWeight = FontWeight.Black
                        )
                    )

                    Text(
                        text = if (isBangla) tier.subtitleBn else tier.subtitleEn,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    )

                    GoldButton(
                        text = stringResource(R.string.profile_btn_continue),
                        onClick = { viewModel.dismissCelebration() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // About App Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.settings_about_title),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_about_body),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.common_close), color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
