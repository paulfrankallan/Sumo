package platform

import com.corbstech.sumo.shared.R

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual class ResourceIdProvider {
    private val crowdAndDamageResources = buildMap {
        putAll(RES_IDS_CROWD_DAMAGE.zip(listOf(
            R.raw.crowd_damage_1, R.raw.crowd_damage_2, R.raw.crowd_damage_3,
            R.raw.crowd_damage_4, R.raw.crowd_damage_5, R.raw.crowd_damage_6,
            R.raw.crowd_damage_7, R.raw.crowd_damage_8, R.raw.crowd_damage_9,
            R.raw.crowd_damage_10,
        )))
        putAll(RES_IDS_CROWD_WIN.zip(listOf(
            R.raw.crowd_win_1, R.raw.crowd_win_2, R.raw.crowd_win_3,
        )))
        putAll(RES_IDS_RIKISHI_DAMAGE.zip(listOf(
            R.raw.rikishi_damage_1, R.raw.rikishi_damage_2, R.raw.rikishi_damage_3,
            R.raw.rikishi_damage_4, R.raw.rikishi_damage_5, R.raw.rikishi_damage_6,
            R.raw.rikishi_damage_7, R.raw.rikishi_damage_8, R.raw.rikishi_damage_9,
            R.raw.rikishi_damage_10, R.raw.rikishi_damage_11, R.raw.rikishi_damage_12,
            R.raw.rikishi_damage_13, R.raw.rikishi_damage_14, R.raw.rikishi_damage_15,
            R.raw.rikishi_damage_16,
        )))
    }

    actual fun getResourceId(resourceName: String): Int? {
        return when (resourceName) {
            RES_ID_DIE_1 -> R.raw.die1
            RES_ID_DIE_2 -> R.raw.die2
            RES_ID_DIE_3 -> R.raw.die3
            RES_ID_DIE_4 -> R.raw.die4
            RES_ID_DIE_5 -> R.raw.die5
            RES_ID_MUSIC_3 -> R.raw.sumo_music_drums
            RES_ID_HOME_LOOP -> R.raw.sumo_music_1
            RES_ID_HAKKEYOI -> R.raw.hakkeyoi
            RES_ID_HYOSHIGI -> R.raw.hyoshigi
            RES_ID_JIKAN_DESU -> R.raw.jikan_desu
            RES_ID_MATTA_NASHI -> R.raw.matta_nashi
            RES_ID_NOKOTTA -> R.raw.nokotta
            RES_ID_SHOBUARI_GAME_OVER -> R.raw.shobuari_game_over
            RES_ID_TE_O_TSUITE -> R.raw.te_o_tsuite
            RES_ID_CROWD_AMBIENT -> R.raw.crowd_ambient
            RES_ID_CROWD_START -> R.raw.crowd_start
            else -> crowdAndDamageResources[resourceName]
        }
    }
}
