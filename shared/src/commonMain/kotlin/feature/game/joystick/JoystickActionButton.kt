package feature.game.joystick

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.golden_overlay
import sumo.shared.generated.resources.pull_btn
import sumo.shared.generated.resources.push_btn

@Composable
internal fun JoystickActionButton(
    buttonImage: DrawableResource,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
    size: Dp = JOYSTICK_ACTION_BUTTON_SIZE,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .size(maxOf(size, JOYSTICK_ACTION_BUTTON_MIN_TOUCH_SIZE))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Image(
            painter = painterResource(buttonImage),
            contentDescription = null,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Fit,
        )
        if (!enabled) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = DISABLED_OVERLAY_ALPHA)),
            )
        } else if (isPressed) {
            Image(
                painter = painterResource(Res.drawable.golden_overlay),
                contentDescription = null,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

internal val JOYSTICK_ACTION_BUTTON_SIZE = 64.dp
internal val JOYSTICK_ACTION_BUTTON_MIN_TOUCH_SIZE = 48.dp
private const val DISABLED_OVERLAY_ALPHA = 0.50f

@Preview
@Composable
private fun JoystickActionButtonPreview() {
    Row {
        JoystickActionButton(buttonImage = Res.drawable.pull_btn)
        JoystickActionButton(
            buttonImage = Res.drawable.push_btn,
            enabled = false,
        )
    }
}
