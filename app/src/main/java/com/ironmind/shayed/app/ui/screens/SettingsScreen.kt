package com.ironmind.shayed.app.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.AppLanguage
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import com.ironmind.shayed.app.service.reminder.ReminderHealthSnapshot
import com.ironmind.shayed.app.service.security.BiometricAvailability
import com.ironmind.shayed.app.service.security.BiometricPromptHelper
import com.ironmind.shayed.app.service.security.SensitiveSection
import com.ironmind.shayed.app.service.security.findFragmentActivity
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.ProfileViewModel
import com.ironmind.shayed.app.util.locale.currentAppLanguage
import com.ironmind.shayed.app.util.locale.currentAppLocale
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PendingNotificationDiagnosticAction {
    NONE,
    SEND_NOW,
    TEST_1_MIN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onDataWiped: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showFirstConfirmDelete by remember { mutableStateOf(false) }
    var showSecondConfirmDelete by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var pendingDiagnosticAction by remember { mutableStateOf(PendingNotificationDiagnosticAction.NONE) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.refreshReminderHealth(rescheduleIfReady = isGranted)
        val action = pendingDiagnosticAction
        pendingDiagnosticAction = PendingNotificationDiagnosticAction.NONE
        if (isGranted) {
            when (action) {
                PendingNotificationDiagnosticAction.SEND_NOW -> viewModel.sendTestNotificationNow()
                PendingNotificationDiagnosticAction.TEST_1_MIN -> viewModel.scheduleOneMinuteTestNotification()
                PendingNotificationDiagnosticAction.NONE -> Unit
            }
        } else if (action != PendingNotificationDiagnosticAction.NONE) {
            viewModel.sendTestNotificationNow()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshReminderHealth(rescheduleIfReady = true)
                viewModel.refreshBiometricAvailability()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.notificationDiagnosticMessageRes) {
        val msgRes = uiState.notificationDiagnosticMessageRes
        if (msgRes != null) {
            snackbarHostState.showSnackbar(context.getString(msgRes))
            viewModel.clearDiagnosticMessage()
        }
    }

    LaunchedEffect(uiState.dataWipedSuccessfully) {
        if (uiState.dataWipedSuccessfully) {
            viewModel.resetDataWipedFlag()
            onDataWiped()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings_screen_title),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Section 1: General Preferences
            SectionHeader(
                title = stringResource(R.string.settings_section_general),
                subtitle = stringResource(R.string.settings_general_subtitle)
            )

            IronCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Language Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_language_label),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = if (uiState.selectedLanguage == AppLanguage.BANGLA.code) {
                                        stringResource(R.string.settings_language_bn)
                                    } else {
                                        stringResource(R.string.settings_language_en)
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(2.dp)
                        ) {
                            Button(
                                onClick = { viewModel.setLanguage(AppLanguage.ENGLISH.code) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.selectedLanguage == AppLanguage.ENGLISH.code) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (uiState.selectedLanguage == AppLanguage.ENGLISH.code) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lang_en_button"),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                elevation = null
                            ) {
                                Text("EN", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = { viewModel.setLanguage(AppLanguage.BANGLA.code) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.selectedLanguage == AppLanguage.BANGLA.code) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (uiState.selectedLanguage == AppLanguage.BANGLA.code) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lang_bn_button"),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                elevation = null
                            ) {
                                Text("বাংলা", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Theme Selector (Dark / Light / System default)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showThemeDialog = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_theme_label),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            val themeSubtitle = when (uiState.appTheme) {
                                "LIGHT" -> stringResource(R.string.settings_theme_light)
                                "SYSTEM" -> stringResource(R.string.settings_theme_system)
                                else -> stringResource(R.string.settings_theme_dark)
                            }
                            Text(
                                text = themeSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = when (uiState.appTheme) {
                                    "LIGHT" -> stringResource(R.string.settings_theme_light)
                                    "SYSTEM" -> stringResource(R.string.settings_theme_system)
                                    else -> stringResource(R.string.settings_theme_dark)
                                },
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Divider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Accessibility: Font Size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_font_size),
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (uiState.fontSize == "LARGE") stringResource(R.string.settings_font_large) else stringResource(R.string.settings_font_normal),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .background(SurfaceDark, RoundedCornerShape(12.dp))
                                .border(1.dp, BorderGoldMuted, RoundedCornerShape(12.dp))
                                .padding(2.dp)
                        ) {
                            TextButton(
                                onClick = { viewModel.setFontSize("NORMAL") },
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if (uiState.fontSize == "NORMAL") PrimaryGold else Color.Transparent,
                                    contentColor = if (uiState.fontSize == "NORMAL") BackgroundDark else TextMuted
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("A", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { viewModel.setFontSize("LARGE") },
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if (uiState.fontSize == "LARGE") PrimaryGold else Color.Transparent,
                                    contentColor = if (uiState.fontSize == "LARGE") BackgroundDark else TextMuted
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("A+", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            // Section 2: Notifications & Reminder Health Diagnostics
            SectionHeader(
                title = stringResource(R.string.settings_section_notifications),
                subtitle = stringResource(R.string.settings_notifications_subtitle)
            )

            NotificationsDiagnosticSection(
                health = uiState.reminderHealth,
                isBangla = currentAppLanguage() == AppLanguage.BANGLA,
                onRefreshHealth = { viewModel.refreshReminderHealth() },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pendingDiagnosticAction = PendingNotificationDiagnosticAction.NONE
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onOpenNotificationSettings = { NotificationHelper.openAppNotificationSettings(context) },
                onOpenBatterySettings = { NotificationHelper.openAppBatterySettings(context) },
                onSendTestNow = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(context)
                    ) {
                        pendingDiagnosticAction = PendingNotificationDiagnosticAction.SEND_NOW
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.sendTestNotificationNow()
                    }
                },
                onScheduleOneMinuteTest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(context)
                    ) {
                        pendingDiagnosticAction = PendingNotificationDiagnosticAction.TEST_1_MIN
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.scheduleOneMinuteTestNotification()
                    }
                }
            )

            // Section 3: Privacy & Security
            SectionHeader(
                title = stringResource(R.string.settings_section_privacy),
                subtitle = stringResource(R.string.settings_privacy_subtitle)
            )

            fun confirmWithBiometricsAndRun(
                enablingProtection: Boolean,
                action: () -> Unit
            ) {
                viewModel.refreshBiometricAvailability()
                val availability = BiometricPromptHelper.checkBiometricAvailability(context)
                if (availability != BiometricAvailability.READY) {
                    if (!enablingProtection) {
                        // Never trap user if hardware/credential was removed externally
                        action()
                        return
                    }
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(
                                if (availability == BiometricAvailability.NONE_ENROLLED) {
                                    R.string.biometric_setup_required_msg
                                } else {
                                    R.string.biometric_status_unavailable
                                }
                            )
                        )
                    }
                    return
                }

                val activity = context.findFragmentActivity()
                if (activity == null) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.biometric_status_unavailable))
                    }
                    return
                }

                BiometricPromptHelper.launchBiometricPrompt(
                    activity = activity,
                    title = context.getString(R.string.biometric_prompt_title),
                    subtitle = context.getString(R.string.biometric_prompt_confirm_toggle_subtitle),
                    onPromptVisibilityChanged = { active ->
                        viewModel.setBiometricPromptActive(active)
                    },
                    onSuccess = action,
                    onError = { message, _ ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                )
            }

            IronCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Biometric Hardware Status Banner
                    val availability = uiState.biometricAvailability
                    val isDarkSec = MaterialTheme.colorScheme.background != BgGradientStartLight
                    val statusTint = when (availability) {
                        BiometricAvailability.READY -> SuccessGreen
                        BiometricAvailability.NONE_ENROLLED -> if (isDarkSec) PrimaryGold else PrimaryGoldDark
                        BiometricAvailability.UNAVAILABLE -> ErrorRed
                    }
                    val statusTextRes = when (availability) {
                        BiometricAvailability.READY -> R.string.biometric_status_ready
                        BiometricAvailability.NONE_ENROLLED -> R.string.biometric_status_none_enrolled
                        BiometricAvailability.UNAVAILABLE -> R.string.biometric_status_unavailable
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusTint.copy(alpha = 0.12f))
                            .border(1.dp, statusTint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (availability == BiometricAvailability.READY) {
                                Icons.Default.Fingerprint
                            } else {
                                Icons.Default.Lock
                            },
                            contentDescription = null,
                            tint = statusTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(statusTextRes),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (availability == BiometricAvailability.NONE_ENROLLED) {
                        OutlinedGoldButton(
                            text = stringResource(R.string.biometric_enroll_button),
                            onClick = {
                                viewModel.setBiometricPromptActive(true)
                                BiometricPromptHelper.openBiometricEnrollSettings(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_biometric_enroll_button")
                        )
                    }

                    // Biometric App Lock Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_app_lock),
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.settings_app_lock_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 11.sp)
                            )
                        }

                        Switch(
                            checked = uiState.isBiometricLockEnabled,
                            onCheckedChange = { targetEnabled ->
                                confirmWithBiometricsAndRun(enablingProtection = targetEnabled) {
                                    viewModel.setBiometricLock(targetEnabled)
                                }
                            },
                            modifier = Modifier.testTag("settings_app_lock_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BackgroundDark,
                                checkedTrackColor = PrimaryGold,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = SurfaceDark
                            )
                        )
                    }

                    if (uiState.isBiometricLockEnabled) {
                        OutlinedGoldButton(
                            text = stringResource(R.string.biometric_lock_now_button),
                            onClick = { viewModel.lockAppNow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lock_app_now_button")
                        )
                    }

                    HorizontalDivider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Lock Specific Sensitive Sections
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.biometric_locked_sections_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = TextWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = stringResource(R.string.biometric_locked_sections_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        )

                        SensitiveSection.entries.forEach { section ->
                            val isSectionLocked = section in uiState.lockedSections
                            val sectionIcon = when (section) {
                                SensitiveSection.SELF_CONTROL -> Icons.Default.Shield
                                SensitiveSection.JOURNAL -> Icons.Default.EditNote
                                SensitiveSection.FAITH -> Icons.Default.SelfImprovement
                                SensitiveSection.ANALYTICS -> Icons.Default.BarChart
                                SensitiveSection.GOALS -> Icons.Default.Flag
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = sectionIcon,
                                        contentDescription = null,
                                        tint = if (isSectionLocked) MaterialTheme.colorScheme.primary else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(section.titleRes),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = TextWhite,
                                            fontWeight = if (isSectionLocked) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    )
                                }

                                Switch(
                                    checked = isSectionLocked,
                                    onCheckedChange = { targetLocked ->
                                        confirmWithBiometricsAndRun(enablingProtection = targetLocked) {
                                            viewModel.setSectionLocked(section, targetLocked)
                                        }
                                    },
                                    modifier = Modifier.testTag("section_lock_switch_${section.key}"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = BackgroundDark,
                                        checkedTrackColor = PrimaryGold,
                                        uncheckedThumbColor = TextMuted,
                                        uncheckedTrackColor = SurfaceDark
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // FLAG_SECURE Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_flag_secure),
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.settings_flag_secure_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 11.sp)
                            )
                        }

                        Switch(
                            checked = uiState.isFlagSecureEnabled,
                            onCheckedChange = { viewModel.setFlagSecure(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BackgroundDark,
                                checkedTrackColor = PrimaryGold,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = SurfaceDark
                            )
                        )
                    }

                    HorizontalDivider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Mask Notification Content
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_hide_notifications),
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.settings_hide_notifications_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted, fontSize = 11.sp)
                            )
                        }

                        Switch(
                            checked = uiState.isMaskNotificationsEnabled,
                            onCheckedChange = { viewModel.setMaskNotifications(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BackgroundDark,
                                checkedTrackColor = PrimaryGold,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = SurfaceDark
                            )
                        )
                    }

                    HorizontalDivider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Auto-Lock Timeout
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.settings_autolock),
                            style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "IMMEDIATE" to stringResource(R.string.settings_autolock_immediate),
                                "1MIN" to stringResource(R.string.settings_autolock_1min),
                                "5MIN" to stringResource(R.string.settings_autolock_5min)
                            ).forEach { (code, label) ->
                                val isSelected = uiState.autoLockTimeout == code
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) PrimaryGold else SurfaceDark)
                                        .border(1.dp, if (isSelected) PrimaryGold else BorderGoldMuted, RoundedCornerShape(10.dp))
                                        .clickable { viewModel.setAutoLockTimeout(code) }
                                        .padding(horizontal = 6.dp, vertical = 8.dp)
                                        .testTag("autolock_option_$code"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color(0xFF1A1A1A) else TextWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Visible Permanent Privacy Callout
            val isDarkTheme = MaterialTheme.colorScheme.background != BgGradientStartLight
            WarningNoticeCard {
                Text(
                    text = stringResource(R.string.settings_local_data_notice),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isDarkTheme) Color(0xFFFEE685) else WarningCardTextLight,
                        lineHeight = 18.sp,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            // Danger Zone: Wipe All Local Data
            DangerZoneCard {
                Text(
                    text = stringResource(R.string.settings_danger_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = if (isDarkTheme) Color(0xFFFF6B6B) else DangerCardTextLight,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = stringResource(R.string.settings_danger_desc),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isDarkTheme) TextMuted else DangerCardTextLight.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                )
                Button(
                    onClick = { showFirstConfirmDelete = true },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isDarkTheme) Color(0xFF991B1B) else Color(0xFFDC2626)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_btn_delete_all),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }


            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Theme Selection Dialog (Dark / Light / System default)
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.settings_theme_dialog_title),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val themes = listOf(
                        "DARK" to stringResource(R.string.settings_theme_dark),
                        "LIGHT" to stringResource(R.string.settings_theme_light),
                        "SYSTEM" to stringResource(R.string.settings_theme_system)
                    )
                    themes.forEach { (key, label) ->
                        val isSelected = uiState.appTheme == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.setAppTheme(key)
                                    showThemeDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    // Step 1 Delete Confirmation Dialog
    if (showFirstConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showFirstConfirmDelete = false },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = stringResource(R.string.settings_delete_confirm_title_1),
                    color = Color(0xFFFF6B6B),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_delete_confirm_msg_1),
                    color = TextWhite,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFirstConfirmDelete = false
                        showSecondConfirmDelete = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text(stringResource(R.string.settings_proceed_final_check))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFirstConfirmDelete = false }) {
                    Text(stringResource(R.string.btn_cancel), color = TextMuted)
                }
            }
        )
    }

    // Step 2 Double Confirmation Dialog
    if (showSecondConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showSecondConfirmDelete = false },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = stringResource(R.string.settings_delete_confirm_title_2),
                    color = Color(0xFFFF4D4D),
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_delete_confirm_msg_2),
                    color = TextWhite,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSecondConfirmDelete = false
                        viewModel.wipeAllLocalData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                ) {
                    Text(stringResource(R.string.settings_btn_confirm_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecondConfirmDelete = false }) {
                    Text(stringResource(R.string.btn_cancel), color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun NotificationsDiagnosticSection(
    health: ReminderHealthSnapshot?,
    isBangla: Boolean,
    onRefreshHealth: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onSendTestNow: () -> Unit,
    onScheduleOneMinuteTest: () -> Unit
) {
    val context = LocalContext.current
    val isDarkTheme = MaterialTheme.colorScheme.background != BgGradientStartLight
    val okColor = if (isDarkTheme) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val badColor = MaterialTheme.colorScheme.error

    IronCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.reminder_health_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                IconButton(
                    onClick = onRefreshHealth,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_reminder_health_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.reminder_health_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (health != null) {
                // 1. Notification permission
                ReminderHealthStatusRow(
                    label = stringResource(R.string.reminder_health_permission),
                    statusText = stringResource(
                        if (health.hasPermission) R.string.reminder_health_granted else R.string.reminder_health_denied
                    ),
                    isHealthy = health.hasPermission,
                    okColor = okColor,
                    badColor = badColor,
                    actionLabel = if (!health.hasPermission) stringResource(R.string.notification_enable_permission) else null,
                    actionTestTag = "allow_notifications_btn",
                    onActionClick = onRequestNotificationPermission
                )

                // 2. Channels enabled
                ReminderHealthStatusRow(
                    label = stringResource(R.string.reminder_health_channels),
                    statusText = stringResource(
                        if (health.channelsEnabled) R.string.reminder_health_enabled else R.string.reminder_health_disabled
                    ),
                    isHealthy = health.channelsEnabled,
                    okColor = okColor,
                    badColor = badColor,
                    actionLabel = if (!health.channelsEnabled) stringResource(R.string.notification_open_settings) else null,
                    actionTestTag = "open_notification_settings_btn",
                    onActionClick = onOpenNotificationSettings
                )

                // 3. Scheduled reminders count + next fire time
                val activeLocale = currentAppLocale()
                val scheduledStatusText = if (health.scheduledCount > 0 && health.nextFireTimeMillis != null) {
                    val formattedNext = formatDiagnosticNextTime(
                        context = context,
                        millis = health.nextFireTimeMillis,
                        isBangla = isBangla,
                        appLocale = activeLocale
                    )
                    stringResource(
                        R.string.reminder_health_scheduled_format,
                        health.scheduledCount,
                        formattedNext
                    )
                } else {
                    stringResource(R.string.reminder_health_none_scheduled)
                }
                ReminderHealthStatusRow(
                    label = stringResource(R.string.reminder_health_scheduled),
                    statusText = scheduledStatusText,
                    isHealthy = health.scheduledCount > 0,
                    okColor = okColor,
                    badColor = badColor
                )

                // 4. Battery optimization status + Battery settings button
                ReminderHealthStatusRow(
                    label = stringResource(R.string.reminder_health_battery),
                    statusText = stringResource(
                        if (health.isBatteryUnrestricted) R.string.reminder_health_unrestricted else R.string.reminder_health_optimized
                    ),
                    isHealthy = health.isBatteryUnrestricted,
                    okColor = okColor,
                    badColor = badColor,
                    actionLabel = stringResource(R.string.reminder_health_battery_btn),
                    actionTestTag = "battery_settings_btn",
                    onActionClick = onOpenBatterySettings
                )
            }

            // Friendly explanation that exact alarms are not used
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.reminder_health_inexact_note),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                )
            }

            // Diagnostic Test Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendTestNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("send_test_notification_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.notification_send_test_now),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onScheduleOneMinuteTest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("test_1min_notification_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.notification_test_in_1_min),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderHealthStatusRow(
    label: String,
    statusText: String,
    isHealthy: Boolean,
    okColor: Color,
    badColor: Color,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isHealthy) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = statusText,
                tint = if (isHealthy) okColor else badColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (isHealthy) okColor else badColor,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        if (actionLabel != null && onActionClick != null) {
            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
            ) {
                Text(
                    text = actionLabel,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun formatDiagnosticNextTime(
    context: Context,
    millis: Long,
    isBangla: Boolean,
    appLocale: Locale
): String {
    val pattern = if (DateFormat.is24HourFormat(context)) "EEE, HH:mm" else "EEE, hh:mm a"
    val locale = if (isBangla) Locale.forLanguageTag("bn") else appLocale
    val formatted = SimpleDateFormat(pattern, locale).format(Date(millis))
    if (!isBangla) return formatted
    val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString(formatted.length) {
        for (ch in formatted) {
            if (ch in '0'..'9') append(banglaDigits[ch - '0']) else append(ch)
        }
    }
}
