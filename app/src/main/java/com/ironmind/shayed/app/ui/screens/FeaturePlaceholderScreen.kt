package com.ironmind.shayed.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ironmind.shayed.app.R
import com.ironmind.shayed.app.ui.components.AppTopBar
import com.ironmind.shayed.app.ui.components.EmptyState
import com.ironmind.shayed.app.ui.components.IronCard
import com.ironmind.shayed.app.ui.theme.BackgroundDark

@Composable
fun FeaturePlaceholderScreen(
    title: String,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = BackgroundDark,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal),
        topBar = {
            AppTopBar(
                title = title,
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            IronCard(hasGoldGlow = true) {
                EmptyState(
                    title = stringResource(R.string.placeholder_feature_headline, title),
                    message = stringResource(R.string.placeholder_feature_desc),
                    icon = Icons.Default.Construction
                )
            }
        }
    }
}
