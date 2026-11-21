package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.AppTopBar
import com.ironmind.shayed.app.ui.components.IronCard
import com.ironmind.shayed.app.ui.theme.*

@Composable
fun TermsScreen(
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.terms_title),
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
            // Header Intro
            IronCard(hasGoldGlow = true) {
                Text(
                    text = stringResource(R.string.terms_title),
                    color = PrimaryGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.settings_terms_body),
                    color = TextMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            // 1. Purpose
            TermsSectionCard(
                icon = Icons.Default.SelfImprovement,
                title = stringResource(R.string.terms_purpose_title),
                body = stringResource(R.string.terms_purpose_body)
            )

            // 2. Your Data
            TermsSectionCard(
                icon = Icons.Default.FolderShared,
                title = stringResource(R.string.terms_data_title),
                body = stringResource(R.string.terms_data_body)
            )

            // 3. Privacy-Focused Design
            TermsSectionCard(
                icon = Icons.Default.Shield,
                title = stringResource(R.string.terms_privacy_design_title),
                body = stringResource(R.string.terms_privacy_design_body),
                isHighlighted = true
            )

            // 4. Acceptable Use
            TermsSectionCard(
                icon = Icons.Default.VerifiedUser,
                title = stringResource(R.string.terms_acceptable_use_title),
                body = stringResource(R.string.terms_acceptable_use_body)
            )

            // 5. Limitation of Liability
            TermsSectionCard(
                icon = Icons.Default.Gavel,
                title = stringResource(R.string.terms_liability_title),
                body = stringResource(R.string.terms_liability_body)
            )

            // 6. Advertisements
            TermsSectionCard(
                icon = Icons.Default.Campaign,
                title = stringResource(R.string.terms_ads_title),
                body = stringResource(R.string.terms_ads_body)
            )

            // 7. Changes to Terms
            TermsSectionCard(
                icon = Icons.Default.Update,
                title = stringResource(R.string.terms_changes_title),
                body = stringResource(R.string.terms_changes_body)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TermsSectionCard(
    icon: ImageVector,
    title: String,
    body: String,
    isHighlighted: Boolean = false
) {
    IronCard(hasGoldGlow = isHighlighted) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isHighlighted) PrimaryGold else AccentAmber,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                color = if (isHighlighted) PrimaryGold else TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = body,
            color = if (isHighlighted) TextWhite else TextMuted,
            fontSize = 14.sp,
            lineHeight = 22.sp
        )
    }
}
