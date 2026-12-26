package com.corbstech.sumo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.LocalScreen
import app.Screen
import com.android.tools.screenshot.PreviewTest
import feature.common.model.Position
import feature.game.domain.model.GameMode
import feature.game.domain.model.GameOverResult
import feature.game.joystick.ui.view.rememberJoystickState
import feature.game.presentation.GameOverAnimationPhase
import feature.game.presentation.GameScreenContent
import feature.game.presentation.GameState
import feature.game.presentation.PlayState
import feature.game.presentation.TournamentResults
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

@PreviewTest
@Preview(device = "spec:width=360dp,height=640dp,dpi=320")
@Composable
fun TournamentResultsSmallPreview() {
    TournamentResultsScreenshot(width = 360, height = 640)
}

@PreviewTest
@Preview(widthDp = 400, heightDp = 800)
@Composable
fun TournamentResultsNormalPreview() {
    TournamentResultsScreenshot(width = 400, height = 800)
}

@Composable
private fun TournamentResultsScreenshot(width: Int, height: Int) {
    val density = LocalDensity.current
    val centre = with(density) { Offset((width.dp - 16.dp).toPx() / 2f, width.dp.toPx() / 2f) }
    val top = Player(id = "top", position = Position.TOP, health = 0)
    val bottom = Player(id = "bottom", position = Position.BOTTOM)
    CompositionLocalProvider(LocalScreen provides Screen(width = width.dp, height = height.dp)) {
        GameScreenContent(
            state = GameState(
                gameId = "results",
                topPlayer = top,
                bottomPlayer = bottom,
                gameOverResult = GameOverResult(bottom),
                playState = PlayState.FINISHED,
                gameOverAnimationPhase = GameOverAnimationPhase.SETTLING,
                gameMode = GameMode.FIRST_TO_THREE,
                bottomTournamentWins = 3,
                tournamentResults = TournamentResults(
                    topFightsWon = 7,
                    bottomFightsWon = 8,
                    champion = Position.BOTTOM,
                    gameMode = GameMode.FIRST_TO_THREE,
                ),
                arenaCentre = centre,
                arenaRadius = with(density) { (width.dp - 16.dp).toPx() * 0.425f },
                rikishiRadius = with(density) { width.dp.toPx() * 0.08f },
                topRikishiPosition = centre - Offset(0f, with(density) { 80.dp.toPx() }),
                bottomRikishiPosition = centre + Offset(0f, with(density) { 80.dp.toPx() }),
            ),
            resetThumbPositions = false,
            topJoystickState = rememberJoystickState(),
            bottomJoystickState = rememberJoystickState(),
            onIntent = {},
            onSubmitInput = {},
            onSubmitRapidTap = { _, _ -> },
            safeContentInsets = if (width == 360) {
                WindowInsets(top = 24.dp, bottom = 32.dp)
            } else {
                WindowInsets(0.dp)
            },
        )
    }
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
