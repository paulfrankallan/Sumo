package com.corbstech.sumo.ads

import android.util.Log
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

@Composable
internal fun BannerAd() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding()) {
        val width = maxWidth.value.toInt()
        if (width > 0) {
            val adView = remember(context, width) {
                AdView(context).apply {
                    adUnitId = bannerUnitId
                    setAdSize(AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, width))
                    adListener = object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Log.w(TAG, "Banner load failed: ${error.message}")
                        }
                    }
                }
            }
            DisposableEffect(adView, lifecycle) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> adView.resume()
                        Lifecycle.Event.ON_PAUSE -> adView.pause()
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                adView.loadAd(AdRequest.Builder().build())
                onDispose {
                    lifecycle.removeObserver(observer)
                    adView.destroy()
                }
            }
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth())
        }
    }
}
