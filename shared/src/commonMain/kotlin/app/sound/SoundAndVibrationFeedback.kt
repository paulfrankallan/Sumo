package app.sound

import com.russhwolf.settings.ExperimentalSettingsApi
import feature.settings.data.PrefsRepository
import platform.RES_ID_CROWD_AMBIENT
import platform.RES_ID_CROWD_START
import platform.RES_IDS_CROWD_DAMAGE
import platform.RES_IDS_CROWD_WIN
import platform.RES_IDS_RIKISHI_DAMAGE
import platform.RES_ID_HAKKEYOI
import platform.RES_ID_HYOSHIGI
import platform.RES_ID_JIKAN_DESU
import platform.RES_ID_MATTA_NASHI
import platform.RES_ID_NOKOTTA
import platform.RES_ID_SHOBUARI_GAME_OVER
import platform.RES_ID_TE_O_TSUITE
import platform.SoundAndVibrate

@OptIn(ExperimentalSettingsApi::class)
class SoundAndVibrationFeedback(
    private val preferences: PrefsRepository,
    private val soundAndVibrate: SoundAndVibrate,
) {
    fun clashFeedback(duration: Long = 100) {
        if (preferences.isVibrateEnabled()) {
            soundAndVibrate.vibrate(duration)
        }
    }

    fun gameOverFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSoundThen(
                RES_IDS_RIKISHI_DAMAGE.random(),
                RES_IDS_CROWD_DAMAGE.random(),
            )
        }
        if (preferences.isVibrateEnabled()) {
            soundAndVibrate.vibrate()
        }
    }

    fun nokottaFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_NOKOTTA)
        }
    }

    fun mattaNashiFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_MATTA_NASHI)
        }
    }

    fun hyoshigiFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_HYOSHIGI)
        }
    }

    fun startMusic(musicResourceId: String, speed: Float = 1f) {
        if (preferences.isMusicEnabled()) {
            soundAndVibrate.loopSound(musicResourceId, speed)
        }
    }

    fun stopMusic(musicResourceId: String) {
        soundAndVibrate.stopSound(musicResourceId)
    }

    fun startCrowdAmbient() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.loopSound(RES_ID_CROWD_AMBIENT)
        }
    }

    fun stopCrowdAmbient() {
        soundAndVibrate.stopSound(RES_ID_CROWD_AMBIENT)
    }

    fun crowdStartFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_CROWD_START)
        }
    }

    fun finalGameOverFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_SHOBUARI_GAME_OVER)
            soundAndVibrate.playSound(RES_IDS_CROWD_WIN.random())
        }
    }

    fun stopGameFeedback(keepCrowdWin: Boolean = false) {
        soundAndVibrate.stopSound(RES_ID_HAKKEYOI)
        soundAndVibrate.stopSound(RES_ID_HYOSHIGI)
        soundAndVibrate.stopSound(RES_ID_JIKAN_DESU)
        soundAndVibrate.stopSound(RES_ID_MATTA_NASHI)
        soundAndVibrate.stopSound(RES_ID_NOKOTTA)
        soundAndVibrate.stopSound(RES_ID_SHOBUARI_GAME_OVER)
        soundAndVibrate.stopSound(RES_ID_TE_O_TSUITE)
        soundAndVibrate.stopSound(RES_ID_CROWD_START)
        (RES_IDS_RIKISHI_DAMAGE + RES_IDS_CROWD_DAMAGE)
            .forEach(soundAndVibrate::stopSound)
        if (!keepCrowdWin) {
            RES_IDS_CROWD_WIN.forEach(soundAndVibrate::stopSound)
        }
        soundAndVibrate.cancelVibration()
    }

    fun jikanDesuFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_JIKAN_DESU)
        }
    }

    fun teOTsuiteFeedback() {
        if (preferences.isSoundEnabled()) {
            soundAndVibrate.playSound(RES_ID_TE_O_TSUITE)
        }
    }

    /**
     * Play the hakkeyoi cue with subtle variation. Intensity can be used to choose
     * a more emphatic variant where multiple recordings exist. For now we vary speed
     * and volume slightly so the single asset sounds more natural when repeated.
     */
    fun hakkeyoiFeedback(intensity: Int = 1) {
        if (!preferences.isSoundEnabled()) return
        val clamped = intensity.coerceIn(1, 3)
        val sMin: Double
        val sMax: Double
        val vMin: Double
        val vMax: Double
        when (clamped) {
            1 -> {
                sMin = 0.98; sMax = 1.02; vMin = 0.94; vMax = 1.0
            }
            2 -> {
                sMin = 0.99; sMax = 1.03; vMin = 0.98; vMax = 1.0
            }
            else -> {
                sMin = 0.995; sMax = 1.04; vMin = 1.0; vMax = 1.0
            }
        }
        val speed = (sMin..sMax).random().toFloat()
        val volume = (vMin..vMax).random().toFloat().coerceIn(0f, 1f)
        soundAndVibrate.playSound(RES_ID_HAKKEYOI, speed = speed, volume = volume)
    }
}

// Helpers for compact random ranges
private fun ClosedFloatingPointRange<Double>.random(): Double =
    kotlin.random.Random.nextDouble(start, endInclusive)
