package com.ironmind.shayed.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.AppTopBar
import com.ironmind.shayed.app.ui.components.IronCard
import com.ironmind.shayed.app.ui.theme.*

@Composable
fun PrivacyPolicyScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.privacy_title),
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Card
            IronCard(hasGoldGlow = true) {
                Text(
                    text = stringResource(R.string.privacy_title),
                    color = PrimaryGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_privacy_policy_body),
                    color = TextMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            // 1. What We Collect
            PrivacySectionCard(
                icon = Icons.Default.VisibilityOff,
                title = stringResource(R.string.privacy_collect_title),
                body = stringResource(R.string.privacy_collect_body)
            )

            // 2. Where Your Data Lives
            PrivacySectionCard(
                icon = Icons.Default.PhoneAndroid,
                title = stringResource(R.string.privacy_storage_title),
                body = stringResource(R.string.privacy_storage_body)
            )

            // 3. Notifications
            PrivacySectionCard(
                icon = Icons.Default.NotificationsActive,
                title = stringResource(R.string.privacy_notifications_title),
                body = stringResource(R.string.privacy_notifications_body)
            )

            // 4. Biometrics
            PrivacySectionCard(
                icon = Icons.Default.Fingerprint,
                title = stringResource(R.string.privacy_biometrics_title),
                body = stringResource(R.string.privacy_biometrics_body)
            )

            // 5. Deleting Your Data
            PrivacySectionCard(
                icon = Icons.Default.DeleteSweep,
                title = stringResource(R.string.privacy_delete_title),
                body = stringResource(R.string.privacy_delete_body)
            )

            // 6. Children
            PrivacySectionCard(
                icon = Icons.Default.ChildCare,
                title = stringResource(R.string.privacy_children_title),
                body = stringResource(R.string.privacy_children_body)
            )

            // 7. Future Features
            PrivacySectionCard(
                icon = Icons.Default.CardGiftcard,
                title = stringResource(R.string.privacy_future_title),
                body = stringResource(R.string.privacy_future_body)
            )

            // 8. Changes to This Policy
            PrivacySectionCard(
                icon = Icons.Default.Update,
                title = stringResource(R.string.privacy_changes_title),
                body = stringResource(R.string.privacy_changes_body)
            )

            // 9. Advertisements
            PrivacySectionCard(
                icon = Icons.Default.Campaign,
                title = stringResource(R.string.privacy_ads_title),
                body = stringResource(R.string.privacy_ads_body)
            )

            // 10. Contact (with actionable links)
            IronCard(hasGoldGlow = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContactSupport,
                        contentDescription = null,
                        tint = PrimaryGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.privacy_contact_title),
                        color = PrimaryGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.privacy_contact_body),
                    color = TextWhite,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Telegram Action Button
                OutlinedButton(
                    onClick = { openExternalUrl("https://t.me/gz_holdings") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("privacy_contact_telegram_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceVariantDark
                    ),
                    border = BorderStroke(1.dp, PrimaryGold.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Telegram",
                        tint = AccentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.privacy_contact_telegram_label) + ": ",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "t.me/gz_holdings",
                        color = PrimaryGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Facebook Action Button
                OutlinedButton(
                    onClick = { openExternalUrl("https://facebook.com/gazihltd") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("privacy_contact_facebook_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceVariantDark
                    ),
                    border = BorderStroke(1.dp, PrimaryGold.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Facebook",
                        tint = AccentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.privacy_contact_facebook_label) + ": ",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "facebook.com/gazihltd",
                        color = PrimaryGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PrivacySectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    IronCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AccentAmber,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                color = TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = body,
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 22.sp
        )
    }
}
