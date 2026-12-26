package feature.game.joystick

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.theme.playerOneColor
import feature.game.joystick.core.control.DirectionType
import feature.game.joystick.ui.scope.draw.shapes.ArcDrawDefaults
import feature.game.joystick.ui.scope.draw.shapes.DrawMode
import feature.game.joystick.ui.scope.draw.shapes.drawArc
import feature.game.joystick.ui.state.JoystickMoveListener
import feature.game.joystick.ui.state.JoystickState
import feature.game.joystick.ui.view.BaseVirtualJoystick
import feature.game.joystick.ui.view.JoystickCanvas
import feature.game.joystick.ui.view.rememberJoystickState
import org.jetbrains.compose.resources.painterResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.controller
import sumo.shared.generated.resources.pull_btn
import sumo.shared.generated.resources.push_btn

/**
 * A joystick composable tailored for controlling a Rikishi in the Sumo game.
 *
 * Uses the controller.png asset as the background, with an Arc drawn on top to
 * indicate joystick direction. The top-player instance is rotated 180° at the call
 * site (see [feature.game.presentation.GameScreen]) so it faces the correct direction.
 * Pull and push controls are positioned on either side of the joystick.
 *
 * @param modifier Modifier applied to the joystick and action controls.
 * @param state The joystick state. Defaults to a new [JoystickState] with [DirectionType.Complete].
 * @param primaryColor The primary (arc) colour, matched to the player's Rikishi / health-bar colour.
 * @param accentColor The accent colour used for the arc gradient highlight.
 * @param isPullPowerMoveEnabled Whether the shared pull power move is available to this player.
 * @param onPull Invoked when this player's enabled pull action is pressed.
 * @param isPushPowerMoveEnabled Whether the shared push power move is available to this player.
 * @param onPush Invoked when this player's enabled push action is pressed.
 * @param onMoveStart Optional callback invoked once when the joystick is first touched.
 * @param onMove Callback invoked while the joystick is moved or held.
 * @param onMoveEnd Optional callback invoked when the joystick is released.
 */
@Composable
fun RikishiJoystick(
    modifier: Modifier = Modifier,
    state: JoystickState = rememberJoystickState(
        directionType = DirectionType.Complete,
    ),
    primaryColor: Color,
    accentColor: Color,
    isPullPowerMoveEnabled: Boolean = false,
    onPull: () -> Unit = {},
    isPushPowerMoveEnabled: Boolean = false,
    onPush: () -> Unit = {},
    onMoveStart: JoystickMoveListener? = null,
    onMove: JoystickMoveListener,
    onMoveEnd: JoystickMoveListener? = null,
) {
    val arcProperties = ArcDrawDefaults.properties(
        brush = { position, radius ->
            if (primaryColor == accentColor) {
                SolidColor(primaryColor)
            } else {
                androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(primaryColor, accentColor),
                    center = position,
                    radius = radius,
                )
            }
        },
        mode = DrawMode.Normal,
    )

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        val availableWidth = maxWidth.coerceAtLeast(0.dp)
        val isSmallScreen = availableWidth <= SMALL_SCREEN_MAX_WIDTH
        val joystickSize = if (isSmallScreen) {
            val widthForJoystick = if (
                availableWidth >= JOYSTICK_ACTION_BUTTON_SIZE * (2f + 1f / MAX_BUTTON_TO_JOYSTICK_RATIO)
            ) {
                availableWidth - JOYSTICK_ACTION_BUTTON_SIZE * 2
            } else {
                availableWidth / (1f + 2f * MAX_BUTTON_TO_JOYSTICK_RATIO)
            }
            minOf(
                maxHeight,
                widthForJoystick,
                (availableWidth - JOYSTICK_ACTION_BUTTON_MIN_TOUCH_SIZE * 2).coerceAtLeast(0.dp),
            )
        } else {
            minOf(maxHeight, availableWidth)
        }
        val actionButtonSize = if (isSmallScreen) {
            minOf(JOYSTICK_ACTION_BUTTON_SIZE, joystickSize * MAX_BUTTON_TO_JOYSTICK_RATIO)
        } else {
            JOYSTICK_ACTION_BUTTON_SIZE
        }

        Row(
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
            ) {
                JoystickActionButton(
                    buttonImage = Res.drawable.pull_btn,
                    enabled = isPullPowerMoveEnabled,
                    onClick = onPull,
                    size = actionButtonSize,
                )
            }
            BaseVirtualJoystick(
                modifier = Modifier.size(joystickSize),
                state = state,
                onMoveStart = onMoveStart,
                onMove = onMove,
                onMoveEnd = onMoveEnd,
            ) {
                Image(
                    painter = painterResource(Res.drawable.controller),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                JoystickCanvas {
                    drawArc(arcProperties)
                }
            }
            Column(
                modifier = Modifier.fillMaxHeight(),
            ) {
                JoystickActionButton(
                    buttonImage = Res.drawable.push_btn,
                    enabled = isPushPowerMoveEnabled,
                    onClick = onPush,
                    size = actionButtonSize,
                )
            }
        }
    }
}

private const val MAX_BUTTON_TO_JOYSTICK_RATIO = 0.6f
private val SMALL_SCREEN_MAX_WIDTH = 380.dp

@Preview
@Composable
private fun RikishiJoystickPreview() {
    RikishiJoystick(
        modifier = Modifier.size(width = 400.dp, height = 220.dp),
        primaryColor = playerOneColor,
        accentColor = playerOneColor,
        onMove = {},
    )
}
