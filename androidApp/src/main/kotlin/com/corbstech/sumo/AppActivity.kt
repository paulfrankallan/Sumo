package com.corbstech.sumo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import app.AppInit
import com.corbstech.sumo.ads.AndroidAds
import com.corbstech.sumo.ads.BannerAd
import feature.ads.AdManager
import org.koin.android.ext.android.get

class AppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val adManager: AdManager = get()
        val ads = AndroidAds(this, adManager.getAdsEnabled())
        setContent {
            var bannerRequested by remember { mutableStateOf(false) }
            val configRevision by adManager.configRevision.collectAsState()
            LaunchedEffect(configRevision) {
                ads.setEnabled(adManager.getAdsEnabled())
            }
            DisposableEffect(ads) {
                onDispose { ads.destroy() }
            }
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AppInit(
                        bannerHeight = 0,
                        showInterstitialAd = ads::showInterstitial,
                        showBannerAd = { bannerRequested = it },
                        privacyOptionsRequired = ads.privacyOptionsRequired,
                        showPrivacyOptions = ads::showPrivacyOptions,
                    )
                }
                if (bannerRequested && ads.canLoadAds) {
                    BannerAd()
                }
            }
        }
        configureScreen()
        // The consent SDK accesses decorView on a worker thread.
        ads.start()
    }
}


private fun ComponentActivity.configureScreen() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.light(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
        ),
        navigationBarStyle = SystemBarStyle.light(
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT,
        ),
    )
    with(WindowCompat.getInsetsController(window, window.decorView)) {
        hide(WindowInsetsCompat.Type.systemBars())
        systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}