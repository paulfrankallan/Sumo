import androidx.compose.ui.window.ComposeUIViewController
import app.App

fun MainViewController() = ComposeUIViewController { App(
    showInterstitialAd = { false },
    showBannerAd = { /* showBannerAd(it) */ }
) }