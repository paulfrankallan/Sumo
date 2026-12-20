package feature.ads

import platform.remoteconfig.RemoteConfigProvider
import platform.remoteconfig.getAdProbability
import platform.remoteconfig.getAdsEnabled
import platform.remoteconfig.getAdsProbability
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_INTERSTITIAL_MIN_INTERVAL_SECONDS
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_INTERSTITIAL_RESULT_ENABLED
import platform.remoteconfig.RemoteConfigConstants.KEY_AD_INTERSTITIAL_RESULT_PROB
import kotlin.random.Random
import kotlin.time.ComparableTimeMark
import kotlin.time.TimeSource

typealias ShowInterstitialAd = (onResult: (Boolean) -> Unit) -> Boolean

class AdManager(
    private val config: RemoteConfigProvider
) {
    val configRevision = config.revision
    private var completedBouts = 0
    private var lastInterstitial: ComparableTimeMark? = null
    private var interstitialPending = false

    fun onBoutCompleted(show: ShowInterstitialAd) {
        completedBouts++
        val interval = (config.getDouble(KEY_AD_INTERSTITIAL_MIN_INTERVAL_SECONDS)
            ?.takeIf { it.isFinite() } ?: 180.0)
            .coerceIn(180.0, 86400.0)
        if (completedBouts < 2 || interstitialPending ||
            lastInterstitial?.elapsedNow()?.inWholeSeconds?.let { it < interval } == true
        ) return
        if (!adsAreOn() || config.getBoolean(KEY_AD_INTERSTITIAL_RESULT_ENABLED) != true) return
        if (!enabledByProbability(KEY_AD_INTERSTITIAL_RESULT_PROB)) return
        interstitialPending = true
        val started = show { shown ->
            interstitialPending = false
            if (shown) {
                completedBouts = 0
                lastInterstitial = TimeSource.Monotonic.markNow()
            }
        }
        if (!started) {
            interstitialPending = false
        }
    }

    fun adsAreOn() = getAdsEnabled() && enabledByProbability()

    fun getAdsEnabled(): Boolean {
        return config.getAdsEnabled()
    }

    fun getAdsProbability(): Float {
        return config.getAdsProbability()
    }

    fun getAdProbability(key: String): Float {
        return config.getAdProbability(key)
    }

    fun enabledByProbability(
        key: String
    ) = weightedRandomBoolean(getAdProbability(key))

    fun enabledByProbability() = weightedRandomBoolean()

    private fun weightedRandomBoolean(
        probabilityOfTrue: Float = getAdsProbability()
    ) = Random.nextFloat() < probabilityOfTrue
}
