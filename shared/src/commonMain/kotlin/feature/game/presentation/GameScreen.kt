package feature.game.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.LocalScreen
import app.Screen
import app.theme.playerOneColor
import app.theme.playerTwoColor
import com.russhwolf.settings.ExperimentalSettingsApi
import feature.common.model.Position
import feature.common.presentation.Intent
import feature.game.domain.input.InputCommand
import feature.game.domain.input.InputSource
import feature.game.domain.input.PowerMove
import feature.game.domain.model.GameMode
import feature.game.domain.model.GameOverResult
import feature.game.joystick.RikishiJoystick
import feature.game.joystick.ui.state.JoystickState
import feature.game.joystick.ui.view.rememberJoystickState
import feature.game.presentation.model.Player
import feature.game.presentation.ui.Janome
import feature.game.presentation.ui.PlayerHealthHud
import feature.game.presentation.ui.TournamentResultsOverlay
import feature.game.presentation.ui.TournamentWinsPanel
import feature.settings.data.PrefsRepository
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import platform.presentation.KeepScreenOn
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.game_bg
import sumo.shared.generated.resources.janome
import sumo.shared.generated.resources.rikishi_blue_fall
import sumo.shared.generated.resources.rikishi_red_fall

@OptIn(ExperimentalSettingsApi::class)
@Composable
fun GameScreen(
    onBoutCompleted: () -> Unit,
    onExitToMenu: () -> Unit,
) {
    val viewModel: GameViewModel = koinInject()
    val state by viewModel.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val resetThumbPositions by viewModel.resetThumbPositions
    var handledBouts by remember { mutableIntStateOf(state.completedBouts) }

    val topJoystickState = rememberJoystickState()
    val bottomJoystickState = rememberJoystickState()

    LaunchedEffect(Unit) {
        viewModel.playHyoshigiFeedback()
    }

    LaunchedEffect(state.completedBouts) {
        if (state.completedBouts > handledBouts) {
            handledBouts = state.completedBouts
            val current = viewModel.state.value
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                current.playState == PlayState.FINISHED &&
                !current.isTopPlayerReady && !current.isBottomPlayerReady
            ) {
                onBoutCompleted()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startCrowdAmbient()
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.stopCrowdAmbient()
                    val current = viewModel.state.value
                    if (!current.gameOverAnimationPhase.isActive ||
                        (current.topTournamentWins < current.gameMode.stoneCount &&
                            current.bottomTournamentWins < current.gameMode.stoneCount)
                    ) {
                        viewModel.onIntent(GameIntent.StopGame)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopCrowdAmbient()
            viewModel.onIntent(GameIntent.LeaveGame)
        }
    }

    val prefs: PrefsRepository = koinInject()
    val isFullContact = prefs.isFullContactEnabled()

    GameScreenContent(
        state = state,
        resetThumbPositions = resetThumbPositions,
        topJoystickState = topJoystickState,
        bottomJoystickState = bottomJoystickState,
        onIntent = viewModel::onIntent,
        onSubmitInput = viewModel::submitInput,
        onSubmitRapidTap = viewModel::submitRapidTap,
        isFullContact = isFullContact,
        onExitToMenu = onExitToMenu,
    )

    KeepScreenOn()
}

@Composable
fun GameScreenContent(
    state: GameState,
    resetThumbPositions: Boolean,
    topJoystickState: JoystickState,
    bottomJoystickState: JoystickState,
    onIntent: (Intent) -> Unit,
    onSubmitInput: (InputCommand) -> Unit,
    onSubmitRapidTap: (String, Offset) -> Unit,
    isFullContact: Boolean = false,
    safeContentInsets: WindowInsets = WindowInsets.safeContent,
    onExitToMenu: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .paint(
                painter = painterResource(Res.drawable.game_bg),
                contentScale = ContentScale.FillBounds
            ),
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().run {
                val insets = safeContentInsets.asPaddingValues()
                val symmetricPadding =
                    max(
                        insets.calculateTopPadding(),
                        insets.calculateBottomPadding()
                    )
                padding(vertical = symmetricPadding)
            }
        ) {
            Column(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .weight(1f)
                    .fillMaxWidth()
                    .rotate(180f)
                    .zIndex(if (state.gameOverAnimationPhase.isActive) 1f else 0f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ReadyOrJoystick(
                    isReady = state.isTopPlayerReady,
                    resultBadge = state.resultBadgeFor(Position.TOP),
                    showResultBadge = state.gameOverAnimationPhase.showsResults && state.tournamentResults == null,
                    isGameOverAnimationActive = state.gameOverAnimationPhase.isActive,
                    onReady = {
                        onIntent(GameIntent.PlayerReady(state.topPlayer.id))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { modifier ->
                    RikishiJoystick(
                        state = topJoystickState,
                        primaryColor = playerTwoColor,
                        accentColor = playerTwoColor,
                        isPullPowerMoveEnabled = state.isPullPowerMoveEnabled && state.activePowerMove == null,
                        onPull = {
                            onIntent(
                                GameIntent.PowerMovePressed(
                                    playerId = state.topPlayer.id,
                                    powerMove = PowerMove.PULL,
                                )
                            )
                        },
                        isPushPowerMoveEnabled = state.isPushPowerMoveEnabled && state.activePowerMove == null,
                        onPush = {
                            onIntent(
                                GameIntent.PowerMovePressed(
                                    playerId = state.topPlayer.id,
                                    powerMove = PowerMove.PUSH,
                                )
                            )
                        },
                        onMoveStart = { snapshot ->
                            joystickTapDirection(
                                position = snapshot.position,
                                center = topJoystickState.center,
                                strength = snapshot.strength,
                                reverse = true,
                            )?.let { direction ->
                                onSubmitRapidTap(state.topPlayer.id, direction)
                            }
                        },
                        onMove = { snapshot ->
                            onSubmitInput(InputCommand(
                                playerId = state.topPlayer.id,
                                // Negate: top joystick is rotated 180° visually.
                                velocityVector = Offset(
                                    x = -snapshot.position.x.minus(topJoystickState.center.x)
                                        .div(topJoystickState.radius)
                                        .times(snapshot.strength * JOYSTICK_INPUT_SCALE),
                                    y = -snapshot.position.y.minus(topJoystickState.center.y)
                                        .div(topJoystickState.radius)
                                        .times(snapshot.strength * JOYSTICK_INPUT_SCALE),
                                ),
                                source = InputSource.JOYSTICK,
                            ))
                        },
                        modifier = modifier,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 0.dp)
                        .paint(
                            painter = painterResource(Res.drawable.janome),
                            contentScale = ContentScale.FillBounds,
                        ),
                )
                Janome(
                    state = state,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    onPressed = { isPressed, player ->
                        onIntent(GameIntent.PressStateChanged(isPressed, player))
                    },
                    resetThumbPositions = resetThumbPositions,
                    onInputCommand = onSubmitInput,
                    onIntent = onIntent,
                    topJoystickState = topJoystickState,
                    bottomJoystickState = bottomJoystickState,
                    isFullContact = isFullContact,
                    showBackground = false,
                )
                PlayerHealthHud(
                    health = state.topPlayer.health,
                    playerColor = playerTwoColor,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .rotate(180f),
                )
                PlayerHealthHud(
                    health = state.bottomPlayer.health,
                    playerColor = playerOneColor,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .align(Alignment.BottomCenter),
                )
                Box(
                    modifier = Modifier.matchParentSize().padding(horizontal = 6.dp),
                ) {
                    TournamentWinsPanel(
                        topStones = state.topTournamentWins,
                        bottomStones = state.bottomTournamentWins,
                        stoneCount = state.gameMode.stoneCount,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight(0.66f),
                    )
                    TournamentWinsPanel(
                        topStones = state.topTournamentWins,
                        bottomStones = state.bottomTournamentWins,
                        stoneCount = state.gameMode.stoneCount,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight(0.66f),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .weight(1f)
                    .fillMaxWidth()
                    .zIndex(if (state.gameOverAnimationPhase.isActive) 1f else 0f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ReadyOrJoystick(
                    isReady = state.isBottomPlayerReady,
                    resultBadge = state.resultBadgeFor(Position.BOTTOM),
                    showResultBadge = state.gameOverAnimationPhase.showsResults && state.tournamentResults == null,
                    isGameOverAnimationActive = state.gameOverAnimationPhase.isActive,
                    onReady = {
                        onIntent(GameIntent.PlayerReady(state.bottomPlayer.id))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { modifier ->
                    RikishiJoystick(
                        state = bottomJoystickState,
                        primaryColor = playerOneColor,
                        accentColor = playerOneColor,
                        isPullPowerMoveEnabled = state.isPullPowerMoveEnabled && state.activePowerMove == null,
                        onPull = {
                            onIntent(
                                GameIntent.PowerMovePressed(
                                    playerId = state.bottomPlayer.id,
                                    powerMove = PowerMove.PULL,
                                )
                            )
                        },
                        isPushPowerMoveEnabled = state.isPushPowerMoveEnabled && state.activePowerMove == null,
                        onPush = {
                            onIntent(
                                GameIntent.PowerMovePressed(
                                    playerId = state.bottomPlayer.id,
                                    powerMove = PowerMove.PUSH,
                                )
                            )
                        },
                        onMoveStart = { snapshot ->
                            joystickTapDirection(
                                position = snapshot.position,
                                center = bottomJoystickState.center,
                                strength = snapshot.strength,
                                reverse = false,
                            )?.let { direction ->
                                onSubmitRapidTap(state.bottomPlayer.id, direction)
                            }
                        },
                        onMove = { snapshot ->
                            onSubmitInput(InputCommand(
                                playerId = state.bottomPlayer.id,
                                velocityVector = Offset(
                                    x = snapshot.position.x.minus(bottomJoystickState.center.x)
                                        .div(bottomJoystickState.radius)
                                        .times(snapshot.strength * JOYSTICK_INPUT_SCALE),
                                    y = snapshot.position.y.minus(bottomJoystickState.center.y)
                                        .div(bottomJoystickState.radius)
                                        .times(snapshot.strength * JOYSTICK_INPUT_SCALE),
                                ),
                                source = InputSource.JOYSTICK,
                            ))
                        },
                        modifier = modifier,
                    )
                }
            }
        }
        state.tournamentResults?.let { results ->
            TournamentResultsOverlay(
                results = results,
                onNewTournament = { onIntent(GameIntent.NewTournament) },
                onExitToMenu = onExitToMenu,
                safeContentInsets = safeContentInsets,
            )
        }
    }
}

@Preview(name = "New tournament")
@Composable
private fun GameScreenContentPreview() {
    GameScreenPreviewContent(topWins = 0, bottomWins = 0)
}

@Preview(name = "Tournament in progress")
@Composable
private fun GameScreenTournamentPreview() {
    GameScreenPreviewContent(topWins = 2, bottomWins = 2)
}

@Preview(name = "Tournament controls")
@Composable
private fun GameScreenTournamentControlsPreview() {
    GameScreenPreviewContent(topWins = 2, bottomWins = 3, isReady = true)
}

@Preview(
    name = "Small phone - gameplay",
    apiLevel = 36,
    device = "spec:width=360dp,height=640dp,dpi=320",
)
@Composable
private fun GameScreenSmallPhonePreview() {
    GameScreenPreviewContent(
        topWins = 2,
        bottomWins = 2,
        isReady = true,
        safeContentInsets = WindowInsets(top = 24.dp, bottom = 32.dp),
    )
}

@Preview(
    name = "Small phone - fight win",
    apiLevel = 36,
    device = "spec:width=360dp,height=640dp,dpi=320",
)
@Composable
private fun GameScreenFightWinPreview() {
    GameScreenFightWinPreviewContent(WindowInsets(top = 24.dp, bottom = 32.dp))
}

@Preview(name = "Fight win")
@Composable
private fun GameScreenNormalFightWinPreview() {
    GameScreenFightWinPreviewContent()
}

@Composable
private fun GameScreenFightWinPreviewContent(
    safeContentInsets: WindowInsets = WindowInsets.safeContent,
) {
    GameScreenPreviewContent(
        topWins = 1,
        bottomWins = 2,
        gameMode = GameMode.FIRST_TO_THREE,
        winner = Position.BOTTOM,
        safeContentInsets = safeContentInsets,
    )
}

@Preview(
    name = "Small phone - tournament win",
    apiLevel = 36,
    device = "spec:width=360dp,height=640dp,dpi=320",
)
@Composable
private fun GameScreenTournamentWinPreview() {
    GameScreenTournamentWinPreviewContent(WindowInsets(top = 24.dp, bottom = 32.dp))
}

@Preview(name = "Tournament win")
@Composable
private fun GameScreenNormalTournamentWinPreview() {
    GameScreenTournamentWinPreviewContent()
}

@Composable
private fun GameScreenTournamentWinPreviewContent(
    safeContentInsets: WindowInsets = WindowInsets.safeContent,
) {
    GameScreenPreviewContent(
        topWins = 0,
        bottomWins = 3,
        gameMode = GameMode.FIRST_TO_THREE,
        winner = Position.BOTTOM,
        tournamentResults = TournamentResults(
            topFightsWon = 5,
            bottomFightsWon = 6,
            champion = Position.BOTTOM,
            gameMode = GameMode.FIRST_TO_THREE,
        ),
        safeContentInsets = safeContentInsets,
    )
}

@Preview(name = "Single fight")
@Composable
private fun GameScreenSingleFightPreview() {
    GameScreenPreviewContent(topWins = 0, bottomWins = 0, gameMode = GameMode.SINGLE_FIGHT)
}

@Preview(name = "First to three")
@Composable
private fun GameScreenFirstToThreePreview() {
    GameScreenPreviewContent(topWins = 1, bottomWins = 1, gameMode = GameMode.FIRST_TO_THREE)
}

@Composable
private fun GameScreenPreviewContent(
    topWins: Int,
    bottomWins: Int,
    isReady: Boolean = false,
    gameMode: GameMode = GameMode.FIRST_TO_FIVE,
    winner: Position? = null,
    tournamentResults: TournamentResults? = null,
    safeContentInsets: WindowInsets = WindowInsets.safeContent,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val density = LocalDensity.current
        val centre = with(density) {
            Offset((screenWidth - 16.dp).toPx() / 2f, screenWidth.toPx() / 2f)
        }
        val arenaRadius = with(density) { (screenWidth - 16.dp).toPx() * 0.425f }
        val rikishiRadius = with(density) { screenWidth.toPx() * 0.08f }
        val separation = with(density) { (arenaRadius - rikishiRadius - 24.dp.toPx()).coerceAtLeast(0f) }
        val topPlayer = Player(
            id = "top",
            position = Position.TOP,
            health = if (winner == Position.BOTTOM) 0 else 100,
        )
        val bottomPlayer = Player(
            id = "bottom",
            position = Position.BOTTOM,
            health = if (winner == Position.TOP) 0 else 100,
        )
        CompositionLocalProvider(LocalScreen provides Screen(width = screenWidth, height = screenHeight)) {
            GameScreenContent(
                state = GameState(
                    gameId = "preview",
                    topPlayer = topPlayer,
                    bottomPlayer = bottomPlayer,
                    gameOverResult = winner?.let {
                        GameOverResult(if (it == Position.TOP) topPlayer else bottomPlayer)
                    },
                    playState = if (winner == null) PlayState.NEW else PlayState.FINISHED,
                    gameOverAnimationPhase = if (winner == null) {
                        GameOverAnimationPhase.NONE
                    } else {
                        GameOverAnimationPhase.SETTLING
                    },
                    topTournamentWins = topWins,
                    bottomTournamentWins = bottomWins,
                    tournamentResults = tournamentResults,
                    gameMode = gameMode,
                    isTopPlayerReady = isReady,
                    isBottomPlayerReady = isReady,
                    arenaCentre = centre,
                    arenaRadius = arenaRadius,
                    rikishiRadius = rikishiRadius,
                    ui = when (winner) {
                        Position.TOP -> UI(bottomThumbView = ThumbViewState(null, Res.drawable.rikishi_red_fall))
                        Position.BOTTOM -> UI(topThumbView = ThumbViewState(null, Res.drawable.rikishi_blue_fall))
                        null -> UI()
                    },
                    topRikishiPosition = centre - Offset(0f, separation),
                    bottomRikishiPosition = centre + Offset(0f, separation),
                ),
                resetThumbPositions = false,
                topJoystickState = rememberJoystickState(),
                bottomJoystickState = rememberJoystickState(),
                onIntent = {},
                onSubmitInput = {},
                onSubmitRapidTap = { _, _ -> },
                safeContentInsets = safeContentInsets,
            )
        }
    }
}

private fun joystickTapDirection(
    position: Offset,
    center: Offset,
    strength: Float,
    reverse: Boolean,
): Offset? {
    if (strength <= 0f) return null

    val direction = Offset(
        x = position.x - center.x,
        y = position.y - center.y,
    )
    if (direction == Offset.Zero) return null

    return if (reverse) {
        Offset(x = -direction.x, y = -direction.y)
    } else {
        direction
    }
}

private const val JOYSTICK_INPUT_SCALE = 6f
