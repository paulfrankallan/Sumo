package app.nav

import androidx.navigation.NavBackStackEntry
import feature.ads.AdManager
import feature.ads.ShowInterstitialAd
import feature.common.presentation.CMViewModel
import feature.common.presentation.Intent
import feature.common.presentation.NavigationEvent
import feature.feedback.nav.USER_FEEDBACK_SCREEN_ROUTE
import feature.game.nav.PLAY_GAME_ROUTE
import feature.home.nav.HOME_SCREEN_ROUTE
import feature.instructions.nav.INSTRUCTIONS_SCREEN_ROUTE
import feature.settings.nav.SETTINGS_SCREEN_ROUTE
import kotlinx.coroutines.flow.update
import platform.analytics.KMAnalytics
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_BANNER_HOME_SCREEN

class AppNavViewModel(
    private val adManager: AdManager,
    private val analytics: KMAnalytics
) : CMViewModel<AppNavState, Intent>() {
    val configRevision = adManager.configRevision

    fun isBannerAdVisibleForRoute(entry: NavBackStackEntry?): Boolean {
        if (adManager.adsAreOn().not()) {
            return false
        }
        return when (entry?.destination?.route) {
            HOME_SCREEN_ROUTE ->
                adManager.enabledByProbability(KEY_AD_BANNER_HOME_SCREEN)

            else -> false
        }
    }

    fun onBoutCompleted(show: ShowInterstitialAd) = adManager.onBoutCompleted(show)

    override fun onIntent(intent: Intent) {
        when (intent) {
            is AppNavIntent.ScreenView -> {
                intent.screenName?.let {
                    analytics.logScreenView(intent.screenName)
                }
            }
        }
    }

    override fun onEventComplete(eventId: String) {
        _state.update { state ->
            state.copy(
                events = state.events.filter { it.id != eventId }
            )
        }
    }

    override fun initialViewState(): AppNavState {
        return AppNavState()
    }

    override fun onNavigationComplete(navigationEvent: NavigationEvent) {
        _state.update { state ->
            state.copy(navigateTo = null)
        }
    }

}
