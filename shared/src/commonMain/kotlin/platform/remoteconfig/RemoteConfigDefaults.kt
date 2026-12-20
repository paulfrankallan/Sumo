package platform.remoteconfig

import platform.remoteconfig.RemoteConfigConstants.KEY_ADS_ENABLED
import platform.remoteconfig.RemoteConfigConstants.KEY_ADS_PROBABILITY
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_BANNER_HOME_SCREEN
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_INTERSTITIAL_RESULT_ENABLED
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_INTERSTITIAL_RESULT_PROB
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_INTERSTITIAL_MIN_INTERVAL_SECONDS

class RemoteConfigDefaults {
    val defaults: Map<String, Any> = mapOf(
        KEY_ADS_ENABLED to true,
        KEY_ADS_PROBABILITY to "1",
        KEY_AD_BANNER_HOME_SCREEN to "1",
        KEY_AD_INTERSTITIAL_RESULT_ENABLED to true,
        KEY_AD_INTERSTITIAL_RESULT_PROB to "0.5",
        KEY_AD_INTERSTITIAL_MIN_INTERVAL_SECONDS to "180",
    )
}
