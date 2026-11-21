package com.ironmind.shayed.app.ui.screens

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.SelfControlViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfControlTrackerScreen(
    viewModel: SelfControlViewModel,
    onNavigateBack: () -> Unit,
    onOpenEmergencyFlow: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var showLogUrgeDialog by remember { mutableStateOf(false) }
    var showSlipDialog by remember { mutableStateOf(false) }
    var showAddBenefitDialog by remember { mutableStateOf(false) }
    var showTargetSelectorDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.self_control_tracker_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { showContactDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Trusted Contact",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.commitment == null) {
                EmptyState(
                    title = stringResource(R.string.self_control_empty_title),
                    message = stringResource(R.string.self_control_empty_desc),
                    icon = Icons.Default.Shield,
                    modifier = Modifier.padding(top = 40.dp),
                    actionButton = {
                        GoldButton(
                            text = stringResource(R.string.self_control_btn_start_commitment),
                            onClick = { viewModel.startNewCommitment(30) }
                        )
                    }
                )
            } else {
                // 1. Big Streak Ring Card with Encouraging Line & Next Milestone
                IronCard(hasGoldGlow = true) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.self_control_next_milestone, uiState.nextMilestoneDays).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            )

                            // Target Selector Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { showTargetSelectorDialog = true }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.self_control_target, uiState.targetDays),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Big Circular Progress Ring
                        ProgressRing(
                            progress = uiState.progressToMilestone,
                            size = 180.dp,
                            strokeWidth = 12.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${uiState.daysClean}",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = "DAYS CLEAN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.self_control_hours_mins, uiState.hoursClean, uiState.minutesClean),
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = uiState.encouragingLine,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

            // 2. Big Prominent "I Need Help Now" Button
                Button(
                    onClick = onOpenEmergencyFlow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.Black
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.self_control_btn_emergency),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    )
                }

                // 3. Action Buttons: "Log Urge" & "I Slipped"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedGoldButton(
                        text = stringResource(R.string.self_control_btn_log_urge),
                        onClick = { showLogUrgeDialog = true },
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = { showSlipDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = stringResource(R.string.self_control_btn_slipped),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                // 4. "Benefits" List (User Editable)
                IronCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.self_control_benefits_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        TextButton(onClick = { showAddBenefitDialog = true }) {
                            Text(
                                text = "+ Add",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.benefits.forEach { benefit ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = benefit,
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removeBenefit(benefit) },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                // 5. Urge Trend (Past 7 Days Histogram)
                IronCard {
                    Text(
                        text = stringResource(R.string.self_control_urge_trend_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val maxVal = (uiState.urgeTrendPast7Days.maxOrNull() ?: 1).coerceAtLeast(1)
                        val daysLabels = listOf("6d", "5d", "4d", "3d", "2d", "Yday", "Today")

                        uiState.urgeTrendPast7Days.forEachIndexed { idx, count ->
                            val heightRatio = (count.toFloat() / maxVal.toFloat()).coerceIn(0.15f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(44.dp * heightRatio)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (idx == 6) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = daysLabels[idx],
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (idx == 6) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 9.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 6. Non-Medical Self-Management Disclaimer
            Text(
                text = stringResource(R.string.self_control_disclaimer),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    // Dialog: Log Urge
    if (showLogUrgeDialog) {
        LogUrgeDialog(
            onDismiss = { showLogUrgeDialog = false },
            onConfirm = { intensity, trigger, mood, note ->
                viewModel.logUrge(intensity, trigger, mood, note)
                showLogUrgeDialog = false
            }
        )
    }

    // Dialog: I Slipped (Non-Judgmental Reflection)
    if (showSlipDialog) {
        SlipReflectionDialog(
            onDismiss = { showSlipDialog = false },
            onConfirm = { whatHappened, whatHelpsNextTime ->
                viewModel.recordSlip(whatHappened, whatHelpsNextTime)
                showSlipDialog = false
            }
        )
    }

    // Dialog: Add Benefit
    if (showAddBenefitDialog) {
        AddBenefitDialog(
            onDismiss = { showAddBenefitDialog = false },
            onConfirm = { benefit ->
                viewModel.addBenefit(benefit)
                showAddBenefitDialog = false
            }
        )
    }

    // Dialog: Target Commitment Selector (7, 30, 90 days)
    if (showTargetSelectorDialog) {
        TargetSelectorDialog(
            currentTarget = uiState.targetDays,
            onDismiss = { showTargetSelectorDialog = false },
            onSelect = { days ->
                viewModel.setTargetDays(days)
                showTargetSelectorDialog = false
            }
        )
    }

    // Dialog: Configure Trusted Contact
    if (showContactDialog) {
        TrustedContactDialog(
            currentName = uiState.trustedContactName,
            currentPhone = uiState.trustedContactPhone,
            onDismiss = { showContactDialog = false },
            onSave = { name, phone ->
                viewModel.saveTrustedContact(name, phone)
                showContactDialog = false
            }
        )
    }
}

@Composable
fun LogUrgeDialog(
    onDismiss: () -> Unit,
    onConfirm: (intensity: Int, trigger: String, mood: String, note: String) -> Unit
) {
    var intensity by remember { mutableFloatStateOf(6f) }
    var trigger by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(stringResource(R.string.log_urge_title), color = MaterialTheme.colorScheme.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.log_urge_intensity_label, intensity.toInt()),
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                )
                Slider(
                    value = intensity,
                    onValueChange = { intensity = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )

                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    placeholder = { Text(stringResource(R.string.log_urge_trigger_label), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it },
                    placeholder = { Text(stringResource(R.string.log_urge_mood_label), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text(stringResource(R.string.log_urge_note_label), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.log_urge_save),
                onClick = { onConfirm(intensity.toInt(), trigger, mood, note) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun SlipReflectionDialog(
    onDismiss: () -> Unit,
    onConfirm: (whatHappened: String, whatHelpsNextTime: String) -> Unit
) {
    var whatHappened by remember { mutableStateOf("") }
    var whatHelps by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(stringResource(R.string.slip_dialog_title), color = MaterialTheme.colorScheme.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.slip_dialog_intro),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                OutlinedTextField(
                    value = whatHappened,
                    onValueChange = { whatHappened = it },
                    placeholder = { Text(stringResource(R.string.slip_question_what_happened), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                OutlinedTextField(
                    value = whatHelps,
                    onValueChange = { whatHelps = it },
                    placeholder = { Text(stringResource(R.string.slip_question_what_helps), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.slip_btn_start_again),
                onClick = { onConfirm(whatHappened, whatHelps) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun AddBenefitDialog(
    onDismiss: () -> Unit,
    onConfirm: (benefit: String) -> Unit
) {
    var benefitText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.self_control_btn_add_benefit), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            OutlinedTextField(
                value = benefitText,
                onValueChange = { benefitText = it },
                placeholder = { Text(stringResource(R.string.self_control_benefit_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            GoldButton(
                text = stringResource(R.string.btn_confirm),
                enabled = benefitText.isNotBlank(),
                onClick = { onConfirm(benefitText.trim()) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun TargetSelectorDialog(
    currentTarget: Int,
    onDismiss: () -> Unit,
    onSelect: (days: Int) -> Unit
) {
    val presets = listOf(7, 14, 30, 60, 90, 180, 365)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.self_control_target_label), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { days ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (days == currentTarget) MaterialTheme.colorScheme.primary.copy(0.15f) else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onSelect(days) }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$days Days Target",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (days == currentTarget) FontWeight.Bold else FontWeight.Medium,
                                color = if (days == currentTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        )
                        if (days == currentTarget) {
                            Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun TrustedContactDialog(
    currentName: String,
    currentPhone: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var phone by remember { mutableStateOf(currentPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = { Text(stringResource(R.string.self_control_support_contact_title), color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Store a friend or mentor's phone number locally on this phone to reach out during emergency urge surfing.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.self_control_contact_name_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    placeholder = { Text(stringResource(R.string.self_control_phone_number_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GoldButton(
                text = "Save Contact",
                onClick = { onSave(name.trim(), phone.trim()) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
