package com.ironmind.app.ui.components

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.ironmind.app.service.security.findFragmentActivity
import com.ironmind.app.util.AdConfig
import com.ironmind.app.util.IronAdManager

/**
 * Standard AdSlot Composable.
 *
 * Requirements:
 * - Single place that loads banner ads.
 * - Safe fallback: renders nothing (zero height) if loading fails, is offline, or no ad is available.
 * - Non-personalized ads only (enforced by [IronAdManager.buildPrivacySafeAdRequest]).
 * - NEVER passes habit, journal, mood, or self-control data.
 */
@Composable
fun AdSlot(
    modifier: Modifier = Modifier,
    adUnitId: String = AdConfig.getBannerAdUnitId()
) {
    var isAdLoaded by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }

    // If there is an error, collapse to zero height with no UI clutter
    if (hasError) {
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context ->
                val hostContext = context.findFragmentActivity() ?: context
                try {
                    AdView(hostContext).apply {
                        this.adUnitId = adUnitId
                        setAdSize(AdSize.BANNER)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )

                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                isAdLoaded = true
                                hasError = false
                            }

                            override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                                // Safe fallback: render nothing
                                isAdLoaded = false
                                hasError = true
                            }
                        }

                        // Request strictly non-personalized ad with no user-data
                        loadAd(IronAdManager.buildPrivacySafeAdRequest())
                    }
                } catch (_: Throwable) {
                    hasError = true
                    View(hostContext)
                }
            },
            update = { _ ->
                // AdView handles its own state
            }
        )
    }
}
