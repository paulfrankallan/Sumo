package feature.game.joystick.ui.state

typealias JoystickMoveListener = (JoystickSnapshot) -> Unit

fun JoystickState.toSnapshot(): JoystickSnapshot =
    JoystickSnapshot(direction, position, strength, angle)
