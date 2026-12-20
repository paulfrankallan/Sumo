package feature.game.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.zIndex
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.presentation.HealthBar
import app.theme.playerOneColor
import app.theme.playerTwoColor
import com.russhwolf.settings.ExperimentalSettingsApi
import feature.common.model.Position
import feature.common.presentation.Intent
import feature.game.domain.input.InputCommand
import feature.game.domain.input.InputSource
import feature.game.domain.input.PowerMove
import feature.game.joystick.RikishiJoystick
import feature.game.joystick.ui.state.JoystickState
import feature.game.joystick.ui.view.rememberJoystickState
import feature.game.presentation.model.Player
import feature.game.presentation.ui.Janome
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import feature.settings.data.PrefsRepository
import platform.presentation.KeepScreenOn
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.game_bg

@OptIn(ExperimentalSettingsApi::class)
@Composable
fun GameScreen(
    onBoutCompleted: () -> Unit,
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
                    viewModel.onIntent(GameIntent.StopGame)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopCrowdAmbient()
            viewModel.onIntent(GameIntent.StopGame)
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
                val insets = WindowInsets.safeContent.asPaddingValues()
                val symmetricPadding =
                    max(
                        insets.calculateTopPadding(),
                        insets.calculateBottomPadding()
                    )
                padding(vertical = symmetricPadding)
            }
        ) {
            ReadyOrJoystick(
                isReady = state.isTopPlayerReady,
                resultBadge = state.resultBadgeFor(Position.TOP),
                showResultBadge = state.gameOverAnimationPhase.showsResults,
                isGameOverAnimationActive = state.gameOverAnimationPhase.isActive,
                onReady = {
                    onIntent(GameIntent.PlayerReady(state.topPlayer.id))
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 8.dp)
                    .rotate(180f)
                    .zIndex(if (state.gameOverAnimationPhase.isActive) 1f else 0f)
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
            HealthBar(
                health = state.topPlayer.health,
                foregroundColor = playerTwoColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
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
            )
            HealthBar(
                health = state.bottomPlayer.health,
                foregroundColor = playerOneColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
            ReadyOrJoystick(
                isReady = state.isBottomPlayerReady,
                resultBadge = state.resultBadgeFor(Position.BOTTOM),
                showResultBadge = state.gameOverAnimationPhase.showsResults,
                isGameOverAnimationActive = state.gameOverAnimationPhase.isActive,
                onReady = {
                    onIntent(GameIntent.PlayerReady(state.bottomPlayer.id))
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 8.dp)
                    .zIndex(if (state.gameOverAnimationPhase.isActive) 1f else 0f)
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
}

@Preview
@Composable
private fun GameScreenContentPreview() {
    GameScreenContent(
        state = GameState(
            gameId = "preview",
            topPlayer = Player(id = "top", position = Position.TOP),
            bottomPlayer = Player(id = "bottom", position = Position.BOTTOM),
        ),
        resetThumbPositions = false,
        topJoystickState = rememberJoystickState(),
        bottomJoystickState = rememberJoystickState(),
        onIntent = {},
        onSubmitInput = {},
        onSubmitRapidTap = { _, _ -> },
    )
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
