package app.data

import com.russhwolf.settings.ExperimentalSettingsApi
import feature.game.domain.model.GameMode
import feature.settings.data.PrefsRepository

@OptIn(ExperimentalSettingsApi::class)
class AppRepository(
    private val preferences: PrefsRepository,
) {
    // region Preferences

    fun setMusicOn(isMusicOn: Boolean) {
        preferences.setMusicEnabled(isMusicOn)
    }

    fun isMusicOn(): Boolean {
        return preferences.isMusicEnabled()
    }

    fun toggleMusic(): Boolean {
        val toggled = isMusicOn().not()
        setMusicOn(toggled)
        return toggled
    }

    fun gameMode(): GameMode = preferences.gameMode()

    fun setGameMode(mode: GameMode) = preferences.setGameMode(mode)

    // endregion Preferences
}