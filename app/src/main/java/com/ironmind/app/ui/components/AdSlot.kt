package com.ironmind.app.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Reserved empty slot at the very bottom for a future banner ad.
 * Currently renders an empty spacer with no network calls or third-party SDK dependencies.
 */
@Composable
fun AdSlot(
    modifier: Modifier = Modifier
) {
    // Currently renders nothing as required for V1 (Free + Ads in future release)
    Spacer(modifier = modifier.fillMaxWidth().height(0.dp))
}
