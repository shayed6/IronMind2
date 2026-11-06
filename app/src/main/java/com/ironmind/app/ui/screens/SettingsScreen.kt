package com.ironmind.app.ui.screens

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.app.R
import com.ironmind.app.ui.components.*
import com.ironmind.app.ui.theme.*
import com.ironmind.app.ui.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onDataWiped: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    var showFirstConfirmDelete by remember { mutableStateOf(false) }
    var showSecondConfirmDelete by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.dataWipedSuccessfully) {
        if (uiState.dataWipedSuccessfully) {
            viewModel.resetDataWipedFlag()
            onDataWiped()
        }
    }

    Scaffold(
        containerColor = BackgroundDark,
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
                subtitle = "Language, display, and typography"
            )

            IronCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Language Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_language_label),
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (uiState.selectedLanguage == "bn") stringResource(R.string.settings_language_bn) else stringResource(R.string.settings_language_en),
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
                                onClick = { viewModel.setLanguage("en") },
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if (uiState.selectedLanguage == "en") PrimaryGold else Color.Transparent,
                                    contentColor = if (uiState.selectedLanguage == "en") BackgroundDark else TextMuted
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("EN", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { viewModel.setLanguage("bn") },
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if (uiState.selectedLanguage == "bn") PrimaryGold else Color.Transparent,
                                    contentColor = if (uiState.selectedLanguage == "bn") BackgroundDark else TextMuted
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("বাংলা", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    Divider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Theme Display (Iron Dark default)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_theme_label),
                                style = MaterialTheme.typography.titleSmall.copy(color = TextWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_dark),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextMuted)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(PrimaryGold.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, PrimaryGold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(stringResource(R.string.settings_pure_dark), color = PrimaryGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

            // Section 2: Privacy & Security
            SectionHeader(
                title = stringResource(R.string.settings_section_privacy),
                subtitle = "Biometrics, FLAG_SECURE, and local storage guarantees"
            )

            IronCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Biometric Lock Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                            onCheckedChange = { viewModel.setBiometricLock(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BackgroundDark,
                                checkedTrackColor = PrimaryGold,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = SurfaceDark
                            )
                        )
                    }

                    Divider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // FLAG_SECURE Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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

                    Divider(color = BorderGoldMuted.copy(alpha = 0.5f))

                    // Mask Notification Content
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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

                    Divider(color = BorderGoldMuted.copy(alpha = 0.5f))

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
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) PrimaryGold else SurfaceDark)
                                        .border(1.dp, if (isSelected) PrimaryGold else BorderGoldMuted, RoundedCornerShape(8.dp))
                                        .clickable { viewModel.setAutoLockTimeout(code) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) BackgroundDark else TextWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Visible Permanent Privacy Callout
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1408)),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(PrimaryGold.copy(alpha = 0.5f)),
                    width = 1.dp
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = PrimaryGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_local_data_notice),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFFEE685),
                            lineHeight = 18.sp,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            // Danger Zone: Wipe All Local Data
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF200E10)),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE74C3C).copy(alpha = 0.4f)),
                    width = 1.dp
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Data Sovereignty & Reset",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = Color(0xFFFF6B6B),
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Permanent reset: purge all Room database tables, remove logs and preferences, and restore initial guest state.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    )
                    Button(
                        onClick = { showFirstConfirmDelete = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF991B1B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_btn_delete_all),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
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
