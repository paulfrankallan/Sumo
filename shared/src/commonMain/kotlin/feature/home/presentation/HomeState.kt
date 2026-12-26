package feature.home.presentation

import feature.common.events.Event
import feature.common.presentation.Intent
import feature.common.presentation.NavigationEvent
import feature.common.presentation.ViewState
import feature.game.domain.model.GameMode

data class HomeState(
    val navigateTo: NavigationEvent? = null,
    val events: List<Event> = emptyList(),
    val musicOn: Boolean = false,
    val gameMode: GameMode = GameMode.DEFAULT,
) : ViewState

sealed class HomeIntent : Intent {
    data object StartMusic : HomeIntent()
    data object StopMusic : HomeIntent()
    data object ToggleMusic : HomeIntent()
    data class SelectGameMode(val mode: GameMode) : HomeIntent()
}
