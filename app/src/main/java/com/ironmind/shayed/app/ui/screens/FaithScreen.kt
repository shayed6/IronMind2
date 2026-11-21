package com.ironmind.shayed.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.data.local.datastore.AppLanguage
import com.ironmind.shayed.app.service.reminder.NotificationHelper
import com.ironmind.shayed.app.service.security.findFragmentActivity
import com.ironmind.shayed.app.ui.components.*
import com.ironmind.shayed.app.ui.theme.*
import com.ironmind.shayed.app.ui.viewmodel.FaithUiState
import com.ironmind.shayed.app.ui.viewmodel.FaithViewModel
import com.ironmind.shayed.app.ui.viewmodel.ReligionType
import com.ironmind.shayed.app.ui.viewmodel.ScheduleItem
import com.ironmind.shayed.app.util.faith.BundledPlaces
import com.ironmind.shayed.app.util.faith.FaithLocationHelper
import com.ironmind.shayed.app.util.faith.GeoPlace
import com.ironmind.shayed.app.util.locale.currentAppLanguage
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaithScreen(
    viewModel: FaithViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isBangla = currentAppLanguage() == AppLanguage.BANGLA
    val is24Hour = remember { DateFormat.is24HourFormat(context) }

    var showLocationDialog by remember { mutableStateOf(false) }
    var showCalcSettingsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showGpsSettingsDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var isChangingReligion by remember { mutableStateOf(false) }

    BackHandler(enabled = isChangingReligion) {
        isChangingReligion = false
    }

    // Location Permission Rationale & Settings Dialog states
    var showRationaleDialog by remember { mutableStateOf(false) }
    var showBlockedPermissionDialog by remember { mutableStateOf(false) }

    // Notification permission flow when user enables a prayer reminder
    var pendingReminderItem by remember { mutableStateOf<ScheduleItem?>(null) }
    var showNotificationDeniedDialog by remember { mutableStateOf(false) }
    var notificationsReady by remember {
        mutableStateOf(
            NotificationHelper.hasNotificationPermission(context) &&
                NotificationHelper.areReminderChannelsEnabled(context)
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val readyNow = NotificationHelper.hasNotificationPermission(context) &&
                    NotificationHelper.areReminderChannelsEnabled(context)
                if (readyNow && !notificationsReady) {
                    viewModel.rescheduleActiveReminders()
                }
                notificationsReady = readyNow
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        notificationsReady = NotificationHelper.hasNotificationPermission(context) &&
            NotificationHelper.areReminderChannelsEnabled(context)
        val target = pendingReminderItem
        pendingReminderItem = null
        if (isGranted) {
            if (target != null && !target.isReminderEnabled) {
                viewModel.toggleReminder(target)
            }
            if (!NotificationHelper.areReminderChannelsEnabled(context)) {
                showNotificationDeniedDialog = true
            }
        } else {
            showNotificationDeniedDialog = true
        }
    }

    val handleReminderToggle: (ScheduleItem) -> Unit = { item ->
        if (item.isReminderEnabled) {
            viewModel.toggleReminder(item)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingReminderItem = item
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.toggleReminder(item)
            if (!NotificationHelper.areReminderChannelsEnabled(context)) {
                showNotificationDeniedDialog = true
            }
        }
    }

    // Lifecycle-safe permission launcher for ACCESS_COARSE_LOCATION
    val coarsePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.fetchCurrentLocation()
        } else {
            val activity = context.findFragmentActivity()
            val isPermanentlyBlocked = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (isPermanentlyBlocked) {
                showBlockedPermissionDialog = true
            } else {
                // Calm message on regular denial
                viewModel.fetchCurrentLocation() // Helper handles permission-denied gracefully
            }
        }
    }

    // Trigger one-time GPS fix flow with pre-permission explanation
    val triggerLocationFlow = {
        if (!uiState.neverUseGps) {
            if (FaithLocationHelper.hasCoarseLocationPermission(context)) {
                viewModel.fetchCurrentLocation()
            } else {
                showRationaleDialog = true
            }
        }
    }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
            topBar = {
                AppTopBar(
                    title = stringResource(R.string.faith_feature_title),
                    canNavigateBack = true,
                    onNavigateBack = {
                        if (isChangingReligion) {
                            isChangingReligion = false
                        } else {
                            onNavigateBack()
                        }
                    },
                    actions = {
                        if (uiState.selectedReligion != ReligionType.NONE && !isChangingReligion) {
                            // Location button
                            IconButton(
                                onClick = { showLocationDialog = true },
                                modifier = Modifier.testTag("faith_location_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = stringResource(R.string.faith_change_location),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Calculation Settings (for Muslim)
                            if (uiState.selectedReligion == ReligionType.MUSLIM) {
                                IconButton(
                                    onClick = { showCalcSettingsDialog = true },
                                    modifier = Modifier.testTag("faith_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = stringResource(R.string.faith_settings),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // More options
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.testTag("faith_menu_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.faith_change_religion)) },
                                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            isChangingReligion = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.faith_change_location)) },
                                        leadingIcon = { Icon(Icons.Default.Place, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showLocationDialog = true
                                        }
                                    )
                                    if (!uiState.neverUseGps) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.faith_update_location)) },
                                            leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                triggerLocationFlow()
                                            }
                                        )
                                    }
                                    if (uiState.selectedReligion == ReligionType.MUSLIM) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.faith_settings)) },
                                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                showCalcSettingsDialog = true
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.faith_never_use_gps_title)) },
                                        leadingIcon = { Icon(Icons.Default.LocationOff, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showGpsSettingsDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.faith_lock_screen_names)) },
                                        leadingIcon = { Icon(Icons.Default.Security, contentDescription = null) },
                                        onClick = {
                                            showMenu = false
                                            showPrivacyDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (uiState.selectedReligion == ReligionType.NONE || isChangingReligion) {
                    ReligionPickerContent(
                        isBangla = isBangla,
                        onSelectReligion = { religion ->
                            viewModel.chooseReligion(religion)
                            isChangingReligion = false
                        },
                        onSkip = {
                            viewModel.chooseReligion(ReligionType.OTHER)
                            isChangingReligion = false
                        }
                    )
                } else {
                    FaithDashboardContent(
                        uiState = uiState,
                        isBangla = isBangla,
                        is24Hour = is24Hour,
                        notificationsReady = notificationsReady,
                        onOpenNotificationSettings = { NotificationHelper.openAppNotificationSettings(context) },
                        onToggleDone = { item -> viewModel.toggleItemDone(item) },
                        onToggleReminder = handleReminderToggle,
                        onChangeLocation = { showLocationDialog = true },
                        onUpdateLocation = { triggerLocationFlow() },
                        onDismissTravel = { viewModel.dismissTravelSuggestion() },
                        onDismissMessage = { viewModel.clearLocationMessage() }
                    )
                }
            }
        }
    }

    // 1. Pre-Permission Explanation Dialog
    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.faith_location_rationale_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.faith_location_rationale_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    ),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRationaleDialog = false
                        coarsePermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.faith_location_rationale_continue))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRationaleDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // 2. Permanently Blocked Permission Dialog ("Don't Ask Again")
    if (showBlockedPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedPermissionDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.faith_location_rationale_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.faith_location_permission_blocked),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockedPermissionDialog = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.faith_open_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockedPermissionDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // 3. Location Selection Dialog (Offline Bundled Places + Optional GPS + Manual Coords)
    if (showLocationDialog) {
        LocationSelectionDialog(
            currentPlaceName = uiState.placeName,
            isBangla = isBangla,
            neverUseGps = uiState.neverUseGps,
            onDismiss = { showLocationDialog = false },
            onUseCurrentLocation = {
                showLocationDialog = false
                triggerLocationFlow()
            },
            onSelectPlace = { place ->
                viewModel.setLocation(place)
                showLocationDialog = false
            },
            onManualCoords = { lat, lng ->
                viewModel.setManualCoordinates(lat, lng)
                showLocationDialog = false
            }
        )
    }

    // 4. Muslim Settings Dialog (Methods, Asr, and Never Use GPS)
    if (showCalcSettingsDialog) {
        MuslimSettingsDialog(
            currentMethod = uiState.calcMethod,
            currentAsr = uiState.asrSchool,
            neverUseGps = uiState.neverUseGps,
            onDismiss = { showCalcSettingsDialog = false },
            onSelectMethod = { method -> viewModel.setCalculationMethod(method) },
            onSelectAsr = { asr -> viewModel.setAsrSchool(asr) },
            onToggleNeverUseGps = { never -> viewModel.setNeverUseGps(never) }
        )
    }

    // 5. GPS Standalone Settings Dialog (Accessible for any religion)
    if (showGpsSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showGpsSettingsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.faith_never_use_gps_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.faith_never_use_gps_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.neverUseGps) "Active (GPS Disabled)" else "Off (GPS Allowed)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = uiState.neverUseGps,
                            onCheckedChange = { checked ->
                                viewModel.setNeverUseGps(checked)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showGpsSettingsDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.common_close))
                }
            }
        )
    }

    // 6. Lock-screen Privacy Dialog
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.faith_lock_screen_names),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.faith_lock_screen_names_desc),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.showNamesOnLock) "Enabled (Shows Names)" else "Privacy Mode (Shows 'Reminder')",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = uiState.showNamesOnLock,
                            onCheckedChange = { checked ->
                                viewModel.setShowNamesOnLock(checked)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPrivacyDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.common_close))
                }
            }
        )
    }

    // 7. Notification Permission / Channel Blocked Dialog
    if (showNotificationDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationDeniedDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.notification_permission_needed_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.notification_permission_needed_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationDeniedDialog = false
                        NotificationHelper.openAppNotificationSettings(context)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.notification_open_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showNotificationDeniedDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

/**
 * 1. RELIGION PICKER (FIRST OPEN OR RE-PICK)
 */
@Composable
private fun ReligionPickerContent(
    isBangla: Boolean,
    onSelectReligion: (ReligionType) -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Title and description
        Text(
            text = stringResource(R.string.faith_picker_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.faith_picker_desc),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Muslim Card
        ReligionOptionCard(
            title = stringResource(R.string.religion_muslim),
            subtitle = stringResource(R.string.religion_muslim_desc),
            icon = Icons.Default.NightsStay,
            testTag = "religion_muslim",
            onClick = { onSelectReligion(ReligionType.MUSLIM) }
        )

        // Hindu Card
        ReligionOptionCard(
            title = stringResource(R.string.religion_hindu),
            subtitle = stringResource(R.string.religion_hindu_desc),
            icon = Icons.Default.WbSunny,
            testTag = "religion_hindu",
            onClick = { onSelectReligion(ReligionType.HINDU) }
        )

        // Christian Card
        ReligionOptionCard(
            title = stringResource(R.string.religion_christian),
            subtitle = stringResource(R.string.religion_christian_desc),
            icon = Icons.Default.MenuBook,
            testTag = "religion_christian",
            onClick = { onSelectReligion(ReligionType.CHRISTIAN) }
        )

        // Buddhist Card
        ReligionOptionCard(
            title = stringResource(R.string.religion_buddhist),
            subtitle = stringResource(R.string.religion_buddhist_desc),
            icon = Icons.Default.SelfImprovement,
            testTag = "religion_buddhist",
            onClick = { onSelectReligion(ReligionType.BUDDHIST) }
        )

        // Other / Custom Card
        ReligionOptionCard(
            title = stringResource(R.string.religion_other),
            subtitle = stringResource(R.string.religion_other_desc),
            icon = Icons.Default.AutoAwesome,
            testTag = "religion_other",
            onClick = { onSelectReligion(ReligionType.OTHER) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Skip Link
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .height(48.dp)
                .testTag("faith_skip_button")
        ) {
            Text(
                text = stringResource(R.string.faith_skip_link),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun ReligionOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    IronCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * 2. FAITH DASHBOARD
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FaithDashboardContent(
    uiState: FaithUiState,
    isBangla: Boolean,
    is24Hour: Boolean,
    notificationsReady: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onToggleDone: (ScheduleItem) -> Unit,
    onToggleReminder: (ScheduleItem) -> Unit,
    onChangeLocation: () -> Unit,
    onUpdateLocation: () -> Unit,
    onDismissTravel: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val hasActiveFaithReminders = uiState.items.any { it.isReminderEnabled }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Notification permission / channel warning if user enabled reminders while blocked
        if (hasActiveFaithReminders && !notificationsReady) {
            WarningNoticeCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.notification_permission_needed_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    Text(
                        text = stringResource(R.string.notification_permission_needed_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    OutlinedButton(
                        onClick = onOpenNotificationSettings,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.notification_open_settings))
                    }
                }
            }
        }

        // Location & Timezone Banner Card (2-Row / FlowRow layout that never squeezes text)
        IronCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("faith_location_card"),
            contentPadding = PaddingValues(14.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useCompactCustomize = maxWidth < 340.dp || LocalDensity.current.fontScale >= 1.25f

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Row 1: Place Icon + Place Name (weight 1f, ellipsis) + GPS button + Customize button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.isGpsDetected) Icons.Default.MyLocation else Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = uiState.placeName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("faith_place_name_text")
                        )

                        if (!uiState.neverUseGps) {
                            IconButton(
                                onClick = onUpdateLocation,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("faith_update_location_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = stringResource(R.string.faith_update_location),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (useCompactCustomize) {
                            IconButton(
                                onClick = onChangeLocation,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("faith_customize_location_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = stringResource(R.string.actions_customize_btn),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            TextButton(
                                onClick = onChangeLocation,
                                modifier = Modifier
                                    .widthIn(min = 48.dp)
                                    .heightIn(min = 48.dp)
                                    .testTag("faith_customize_location_btn"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.actions_customize_btn),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Row 2: Timezone & Sunset as separate FlowRow chips (wrap as whole items, never letter-by-letter)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 0.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = uiState.timeZoneId,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                ),
                                modifier = Modifier.testTag("faith_timezone_chip_text")
                            )
                        }

                        if (uiState.sunsetTimeText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 0.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                        RoundedCornerShape(100.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${stringResource(R.string.prayer_sunset_label)} ${formatTimeText(uiState.sunsetTimeText, isBangla)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    modifier = Modifier.testTag("faith_sunset_chip_text")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Locating Progress Pill
        if (uiState.isLocating) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.faith_locating_progress),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // Location Feedback / Error Notice Banner
        if (!uiState.locationMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.locationMessage,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp
                            )
                        )
                    }

                    IconButton(
                        onClick = onDismissMessage,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Travel Suggestion Banner (Optional gentle card)
        if (uiState.isPotentialTravelDetected && !uiState.neverUseGps) {
            IronCard(
                hasGoldGlow = true,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.faith_travel_suggestion_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = stringResource(R.string.faith_travel_suggestion_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextButton(
                            onClick = onDismissTravel,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.faith_travel_dismiss),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Button(
                            onClick = onUpdateLocation,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(stringResource(R.string.faith_travel_update))
                        }
                    }
                }
            }
        }

        // Hijri Date Banner (for Muslim)
        if (uiState.selectedReligion == ReligionType.MUSLIM && uiState.hijriDateString.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.hijriDateString,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    Text(
                        text = uiState.calcMethod,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    )
                }
            }
        }

        // Buddhist Uposatha Banner
        if (uiState.selectedReligion == ReligionType.BUDDHIST && uiState.uposathaSubtitle != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Brightness2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.practice_uposatha_title)} (${uiState.uposathaSubtitle})",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        }

        // Next Upcoming Practice Banner
        if (uiState.nextItem != null && uiState.nextItemCountdownText.isNotBlank()) {
            val next = uiState.nextItem
            val nextName = if (isBangla) next.nameBnFallback else next.nameEnFallback

            IronCard(
                hasGoldGlow = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackNextBanner = maxWidth < 330.dp || LocalDensity.current.fontScale >= 1.35f

                    val nextDetails: @Composable (Modifier) -> Unit = { mod ->
                        Column(modifier = mod) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = stringResource(R.string.faith_next_label),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp,
                                        letterSpacing = 1.sp
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = nextName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = formatLocalTime(next.time, is24Hour, isBangla),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    val countdownPill: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isBangla) uiState.nextItemCountdownText.toBanglaDigits() else uiState.nextItemCountdownText,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (stackNextBanner) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            nextDetails(Modifier.fillMaxWidth())
                            countdownPill()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            nextDetails(Modifier.weight(1f).padding(end = 12.dp))
                            countdownPill()
                        }
                    }
                }
            }
        }

        // Progress & 7-Day Consistency Row (stacks vertically on narrow screens or large font scales)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val stackSummaryCards = maxWidth < 330.dp || fontScale >= 1.35f
            val indicatorSize = (64f * fontScale.coerceIn(1f, 1.45f)).dp

            val todayProgressCard: @Composable (Modifier) -> Unit = { cardModifier ->
                IronCard(
                    modifier = cardModifier,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressRing(
                            progress = uiState.todayProgressPercent,
                            size = indicatorSize,
                            strokeWidth = 7.dp,
                            progressColor = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            val countText = "${uiState.todayCompletedCount}/${uiState.todayTotalCount}"
                            Text(
                                text = if (isBangla) countText.toBanglaDigits() else countText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }

                        Text(
                            text = stringResource(R.string.faith_today_progress),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            val consistencyCard: @Composable (Modifier) -> Unit = { cardModifier ->
                IronCard(
                    modifier = cardModifier,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .sizeIn(minWidth = indicatorSize, minHeight = indicatorSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val pctText = "${uiState.sevenDayConsistencyPercent}%"
                            Text(
                                text = if (isBangla) pctText.toBanglaDigits() else pctText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        Text(
                            text = stringResource(R.string.faith_seven_day_consistency),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            if (stackSummaryCards) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    todayProgressCard(Modifier.fillMaxWidth())
                    consistencyCard(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    todayProgressCard(Modifier.weight(1f))
                    consistencyCard(Modifier.weight(1f))
                }
            }
        }

        // Daily Practice List Header
        Text(
            text = stringResource(R.string.actions_quick_header),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            ),
            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        )

        // Schedule Items
        uiState.items.forEach { item ->
            ScheduleItemRow(
                item = item,
                isBangla = isBangla,
                is24Hour = is24Hour,
                onToggleDone = { onToggleDone(item) },
                onToggleReminder = { onToggleReminder(item) }
            )
        }

        // Muslim Calculation Disclaimer
        if (uiState.selectedReligion == ReligionType.MUSLIM) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.faith_calculated_disclaimer),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleItemRow(
    item: ScheduleItem,
    isBangla: Boolean,
    is24Hour: Boolean,
    onToggleDone: () -> Unit,
    onToggleReminder: () -> Unit
) {
    val name = if (isBangla) item.nameBnFallback else item.nameEnFallback
    val formattedTime = formatLocalTime(item.time, is24Hour, isBangla)

    IronCard(
        hasGoldGlow = item.isNext,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useStackedTime = maxWidth < 340.dp || LocalDensity.current.fontScale >= 1.3f

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Checkmark button (interactive, minimum 48dp target)
                IconButton(
                    onClick = onToggleDone,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("toggle_item_${item.id}")
                ) {
                    if (item.isDone) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Marked Done",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape)
                        )
                    }
                }

                // Name, Subtitle (and Time below on narrow/large-font screens so text never squeezes)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("schedule_item_content_${item.id}")
                        .padding(horizontal = 6.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggleDone
                        )
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp
                            ),
                            modifier = Modifier.testTag("schedule_item_name_${item.id}")
                        )
                        if (item.isNext) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "NEXT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (useStackedTime) {
                        Spacer(modifier = Modifier.height(2.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            )
                            if (item.subtitle != null) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    } else if (item.subtitle != null) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                // Inline Time (on standard/wide screens) & Reminder Bell
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!useStackedTime) {
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (item.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    IconButton(
                        onClick = onToggleReminder,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_reminder_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isReminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            contentDescription = "Toggle Reminder",
                            tint = if (item.isReminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 3. LOCATION SELECTION DIALOG (OFFLINE BUNDLED PLACES + OPTIONAL GPS + MANUAL COORDS)
 */
@Composable
private fun LocationSelectionDialog(
    currentPlaceName: String,
    isBangla: Boolean,
    neverUseGps: Boolean,
    onDismiss: () -> Unit,
    onUseCurrentLocation: () -> Unit,
    onSelectPlace: (GeoPlace) -> Unit,
    onManualCoords: (Double, Double) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showManualInput by remember { mutableStateOf(false) }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }

    val filteredPlaces = remember(searchQuery) {
        BundledPlaces.searchPlaces(searchQuery)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.faith_dialog_location_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Optional "Use my current location" Button
                if (!neverUseGps) {
                    Button(
                        onClick = onUseCurrentLocation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("faith_use_my_location_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.faith_use_current_location),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Search field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.faith_search_location_placeholder)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("faith_search_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Toggle manual coords button
                TextButton(
                    onClick = { showManualInput = !showManualInput },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (showManualInput) "Back to Places List" else stringResource(R.string.faith_manual_coordinates),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }

                if (showManualInput) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text(stringResource(R.string.faith_latitude_hint)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lngText,
                            onValueChange = { lngText = it },
                            label = { Text(stringResource(R.string.faith_longitude_hint)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                val lat = latText.toDoubleOrNull()
                                val lng = lngText.toDoubleOrNull()
                                if (lat != null && lng != null) {
                                    onManualCoords(lat, lng)
                                }
                            },
                            enabled = latText.toDoubleOrNull() != null && lngText.toDoubleOrNull() != null,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Apply Coordinates")
                        }
                    }
                } else {
                    // Places List
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredPlaces, key = { it.id }) { place ->
                            val placeName = if (isBangla) place.nameBn else place.nameEn
                            val countryName = if (isBangla) place.countryBn else place.countryEn
                            val isSelected = currentPlaceName.contains(place.nameEn, ignoreCase = true)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable { onSelectPlace(place) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = "$placeName, $countryName",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = place.timeZoneId,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. MUSLIM CALCULATION SETTINGS DIALOG (WITH NEVER USE GPS SWITCH)
 */
@Composable
private fun MuslimSettingsDialog(
    currentMethod: String,
    currentAsr: String,
    neverUseGps: Boolean,
    onDismiss: () -> Unit,
    onSelectMethod: (String) -> Unit,
    onSelectAsr: (String) -> Unit,
    onToggleNeverUseGps: (Boolean) -> Unit
) {
    val methods = listOf(
        "KARACHI" to R.string.faith_method_karachi,
        "MWL" to R.string.faith_method_mwl,
        "MAKKAH" to R.string.faith_method_makkah,
        "EGYPT" to R.string.faith_method_egypt,
        "ISNA" to R.string.faith_method_isna
    )

    val asrSchools = listOf(
        "HANAFI" to R.string.faith_asr_hanafi,
        "SHAFI" to R.string.faith_asr_shafi
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.faith_settings),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Calculation Method
                Text(
                    text = stringResource(R.string.faith_calc_method_title),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                methods.forEach { (code, nameRes) ->
                    val isSelected = currentMethod == code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectMethod(code) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectMethod(code) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(nameRes),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 4.dp))

                // Asr Method
                Text(
                    text = stringResource(R.string.faith_asr_school_title),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

                asrSchools.forEach { (code, nameRes) ->
                    val isSelected = currentAsr == code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectAsr(code) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectAsr(code) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(nameRes),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Divider(modifier = Modifier.padding(vertical = 4.dp))

                // Never Use GPS Switch
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.faith_never_use_gps_title),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = neverUseGps,
                            onCheckedChange = onToggleNeverUseGps,
                            modifier = Modifier.testTag("faith_never_use_gps_switch")
                        )
                    }
                    Text(
                        text = stringResource(R.string.faith_never_use_gps_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.common_close))
                }
            }
        }
    }
}

/**
 * Utility: format LocalTime based on 24h/12h mode and Bangla locale
 */
private fun formatLocalTime(time: LocalTime, is24Hour: Boolean, isBangla: Boolean): String {
    val pattern = if (is24Hour) "HH:mm" else "h:mm a"
    val formatted = time.format(DateTimeFormatter.ofPattern(pattern, Locale.US))
    return if (isBangla) formatted.toBanglaDigits() else formatted
}

private fun formatTimeText(timeText: String, isBangla: Boolean): String {
    return if (isBangla) timeText.toBanglaDigits() else timeText
}

private fun String.toBanglaDigits(): String {
    val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return this.map { ch ->
        if (ch in '0'..'9') bnDigits[ch - '0'] else ch
    }.joinToString("")
}
