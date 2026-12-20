package app

import androidx.compose.runtime.Composable
import app.theme.AppTheme
import co.touchlab.kermit.Logger
import feature.ads.ShowInterstitialAd
import org.koin.compose.KoinContext

@Composable
fun AppInit(
    showInterstitialAd: ShowInterstitialAd,
    showBannerAd: (Boolean) -> Unit,
    bannerHeight: Int,
    privacyOptionsRequired: Boolean = false,
    showPrivacyOptions: () -> Unit = {},
) {
    // Use a consistent tag so all debug output from the sound system is easy to filter.
    Logger.setTag("PFASOUND")
    KoinContext {
        AppTheme {
            App(
                bannerHeight = bannerHeight,
                showInterstitialAd = showInterstitialAd,
                showBannerAd = showBannerAd,
                privacyOptionsRequired = privacyOptionsRequired,
                showPrivacyOptions = showPrivacyOptions,
            )
        }
    }
}
