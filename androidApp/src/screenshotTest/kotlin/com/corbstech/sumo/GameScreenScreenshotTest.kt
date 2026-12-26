package com.corbstech.sumo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.LocalScreen
import app.Screen
import com.android.tools.screenshot.PreviewTest
import feature.common.model.Position
import feature.game.joystick.ui.view.rememberJoystickState
import feature.game.presentation.GameScreenContent
import feature.game.presentation.GameState
import feature.game.presentation.model.Player

@PreviewTest
@Preview(widthDp = 400, heightDp = 800)
@Composable
fun NewTournamentPreview() {
    GameScreenScreenshot(topWins = 0, bottomWins = 0)
}

@PreviewTest
@Preview(widthDp = 400, heightDp = 800)
@Composable
fun TournamentInProgressPreview() {
    GameScreenScreenshot(topWins = 2, bottomWins = 4)
}

@Composable
private fun GameScreenScreenshot(topWins: Int, bottomWins: Int) {
    val density = LocalDensity.current
    val centre = with(density) { Offset(192.dp.toPx(), 200.dp.toPx()) }
    val radius = with(density) { 32.dp.toPx() }
    val separation = with(density) { 100.dp.toPx() }
    CompositionLocalProvider(LocalScreen provides Screen(width = 400.dp, height = 800.dp)) {
        GameScreenContent(
            state = GameState(
                gameId = "screenshot",
                topPlayer = Player(id = "top", position = Position.TOP),
                bottomPlayer = Player(id = "bottom", position = Position.BOTTOM),
                topTournamentWins = topWins,
                bottomTournamentWins = bottomWins,
                arenaCentre = centre,
                arenaRadius = with(density) { 163.2.dp.toPx() },
                rikishiRadius = radius,
                topRikishiPosition = centre - Offset(0f, separation),
                bottomRikishiPosition = centre + Offset(0f, separation),
            ),
            resetThumbPositions = false,
            topJoystickState = rememberJoystickState(),
            bottomJoystickState = rememberJoystickState(),
            onIntent = {},
            onSubmitInput = {},
            onSubmitRapidTap = { _, _ -> },
        )
    }
}
