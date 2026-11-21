package com.ironmind.shayed.app.ads

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

val BannerAdUnitIdKey = SemanticsPropertyKey<String>("BannerAdUnitId")
var SemanticsPropertyReceiver.bannerAdUnitId by BannerAdUnitIdKey

val BannerAdHeightDpKey = SemanticsPropertyKey<Int>("BannerAdHeightDp")
var SemanticsPropertyReceiver.bannerAdHeightDp by BannerAdHeightDpKey

/**
 * Reusable bottom-bar banner composable for the 7 ad-enabled screens:
 * Home, Habits, Routine, Goals, Analytics, Challenges, and Learning.
 *
 * - Uses [AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize] matching real screen width (~50–60dp).
 * - Sets explicit pixel height on [AdView] (never WRAP_CONTENT) so nothing stretches the banner.
 * - Collapses to 0.dp while loading or if loading fails (offline / no fill).
 * - Loads non-personalized ads once per appearance, syncs pause/resume, and destroys on exit.
 */
@Composable
fun AdBannerBar(
    modifier: Modifier = Modifier,
    applySystemBottomInset: Boolean = false
) {
    val canRequestAds by AdMobManager.canRequestAds.collectAsStateWithLifecycle()
    if (!canRequestAds) {
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configScreenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)
    val adUnitId = remember { AdConfig.activeBannerAdUnitId() }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthDp = if (constraints.hasBoundedWidth && maxWidth.value > 0f && maxWidth.value.isFinite()) {
            maxWidth.value.toInt().coerceAtLeast(1)
        } else {
            configScreenWidthDp
        }

        val adSize = remember(context, widthDp) {
            @Suppress("DEPRECATION")
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        }
        val adSizeHeightDp = remember(adSize) {
            adSize.height.coerceAtLeast(0)
        }
        val bannerHeightDp = remember(adSizeHeightDp) {
            adSizeHeightDp.dp
        }
        val bannerHeightPx = remember(context, adSize) {
            try {
                adSize.getHeightInPixels(context).coerceAtLeast(1)
            } catch (_: Throwable) {
                1
            }
        }

        LaunchedEffect(adSizeHeightDp) {
            if (adSizeHeightDp > 0) {
                AdMobManager.logBannerHeightOnceInDebug(adSizeHeightDp)
            }
        }

        var isAdLoaded by remember(adUnitId, widthDp) { mutableStateOf(false) }

        val adView = remember(adUnitId, widthDp) {
            try {
                AdView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        bannerHeightPx
                    )
                    this.adUnitId = adUnitId
                    setAdSize(adSize)
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            isAdLoaded = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isAdLoaded = false
                        }
                    }
                }
            } catch (_: Throwable) {
                null
            }
        }

        // Load once when entering composition; never reload on recompositions.
        LaunchedEffect(adView) {
            if (adView != null) {
                try {
                    adView.loadAd(AdMobManager.buildNonPersonalizedAdRequest())
                } catch (_: Throwable) {
                    isAdLoaded = false
                }
            }
        }

        // Forward pause/resume to AdView and destroy cleanly when leaving composition.
        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> try {
                        adView?.resume()
                    } catch (_: Throwable) { }
                    Lifecycle.Event.ON_PAUSE -> try {
                        adView?.pause()
                    } catch (_: Throwable) { }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                try {
                    adView?.destroy()
                } catch (_: Throwable) { }
            }
        }

        // Measure child at exact bannerHeightDp so AdView can load, but report 0 height until loaded.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("adaptive_banner_slot")
                .semantics {
                    bannerAdUnitId = adUnitId
                    bannerAdHeightDp = adSizeHeightDp
                }
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    if (isAdLoaded && adView != null) {
                        layout(placeable.width, placeable.height) {
                            placeable.placeRelative(0, 0)
                        }
                    } else {
                        layout(constraints.maxWidth, 0) {
                            // Collapsed to 0.dp while loading or on failure.
                        }
                    }
                }
                .background(MaterialTheme.colorScheme.background)
                .then(
                    if (applySystemBottomInset) {
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (adView != null) {
                AndroidView(
                    factory = { adView },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bannerHeightDp)
                )
            }
        }
    }
}
