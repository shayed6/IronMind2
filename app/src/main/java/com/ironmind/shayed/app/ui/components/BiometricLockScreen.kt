package com.ironmind.shayed.app.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.service.security.BiometricAvailability
import com.ironmind.shayed.app.service.security.findFragmentActivity
import com.ironmind.shayed.app.ui.theme.*

@Composable
fun BiometricLockScreen(
    title: String,
    subtitle: String,
    availability: BiometricAvailability,
    statusMessage: String?,
    onUnlockClick: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onGoBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background != BgGradientStartLight
    val accentColor = if (isDark) PrimaryGold else PrimaryGoldDark
    val iconContainerBg = if (isDark) GlassDarkIconBg else GlassLightIconBg
    val iconContainerBorder = if (isDark) GlassDarkIconBorder else GlassLightIconBorder
    val view = LocalView.current

    if (!view.isInEditMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        DisposableEffect(isDark) {
            val window = view.context.findFragmentActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = !isDark
            onDispose {
                controller?.isAppearanceLightStatusBars = false
            }
        }
    }

    AppBackground(modifier = modifier.testTag("biometric_lock_overlay")) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            IronCard(
                hasGoldGlow = true,
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(iconContainerBg)
                            .border(1.5.dp, iconContainerBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (availability == BiometricAvailability.READY) {
                                Icons.Default.Fingerprint
                            } else {
                                Icons.Default.Lock
                            },
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    val displayMessage = when {
                        !statusMessage.isNullOrBlank() -> statusMessage
                        availability == BiometricAvailability.NONE_ENROLLED ->
                            stringResource(R.string.biometric_setup_required_msg)
                        availability == BiometricAvailability.UNAVAILABLE ->
                            stringResource(R.string.biometric_status_unavailable)
                        else -> null
                    }

                    if (displayMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ErrorRed.copy(alpha = 0.12f))
                                .border(1.dp, ErrorRed.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = displayMessage,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (isDark) ErrorRed else DangerCardTextLight,
                                    fontWeight = FontWeight.Medium
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (availability == BiometricAvailability.NONE_ENROLLED) {
                        GoldButton(
                            text = stringResource(R.string.biometric_enroll_button),
                            onClick = onOpenSecuritySettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("biometric_enroll_button")
                        )
                    } else if (availability == BiometricAvailability.READY) {
                        GoldButton(
                            text = stringResource(R.string.biometric_unlock_button),
                            onClick = onUnlockClick,
                            leadingIcon = Icons.Default.Fingerprint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("biometric_unlock_button")
                        )
                    }

                    if (onGoBack != null) {
                        OutlinedGoldButton(
                            text = stringResource(R.string.biometric_go_back_button),
                            onClick = onGoBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("biometric_go_back_button")
                        )
                    }
                }
            }
        }
    }
}
