package feature.game.joystick.ui.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import feature.game.joystick.core.control.DirectionType
import feature.game.joystick.core.geometry.Radius
import feature.game.joystick.extensions.modifier.gestures.joystickMovement
import feature.game.joystick.ui.scope.ControlScope
import feature.game.joystick.ui.scope.rememberControlScope
import feature.game.joystick.ui.state.JoystickMoveListener
import feature.game.joystick.ui.state.JoystickState
import feature.game.joystick.ui.tokens.JoystickDefaults

@Composable
fun rememberJoystickState(
    invalidRadius: Radius = JoystickDefaults.radius,
    directionType: DirectionType = JoystickDefaults.directionType,
): JoystickState = rememberSaveable(
    inputs = arrayOf(invalidRadius, directionType),
    saver = JoystickState.Saver(invalidRadius, directionType)
) {
    JoystickState(invalidRadius, directionType)
}

@Composable
fun BaseVirtualJoystick(
    modifier: Modifier = Modifier,
    state: JoystickState = rememberJoystickState(),
    content: @Composable (ControlScope.() -> Unit),
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .onSizeChanged {
                state.apply {
                    size = it.toSize()
                    reset()
                }
            }
    ) {
        val scope = rememberControlScope(state)
        scope.content()
    }
}

@Composable
fun BaseVirtualJoystick(
    modifier: Modifier = Modifier,
    state: JoystickState = rememberJoystickState(),
    onMove: JoystickMoveListener,
    onMoveStart: JoystickMoveListener? = null,
    onMoveEnd: JoystickMoveListener? = null,
    threshold: Float? = null,
    interval: Long = JoystickDefaults.interval,
    content: @Composable (ControlScope.() -> Unit),
) {
    BaseVirtualJoystick(
        modifier = modifier.joystickMovement(
            state = state,
            onMove = onMove,
            onMoveStart = onMoveStart,
            onMoveEnd = onMoveEnd,
            threshold = threshold,
            interval = interval
        ),
        content = content,
        state = state
    )
}
