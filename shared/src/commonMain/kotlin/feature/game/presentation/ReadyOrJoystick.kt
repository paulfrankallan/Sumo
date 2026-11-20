package feature.game.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.theme.playerOneColor
import feature.common.model.Position
import feature.game.joystick.RikishiJoystick
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.badge_defeat
import sumo.shared.generated.resources.badge_victory
import sumo.shared.generated.resources.ready_btn
import sumo.shared.generated.resources.ready_btn_rip

@Composable
internal fun ReadyOrJoystick(
    isReady: Boolean,
    resultBadge: ResultBadgeVisual?,
    showResultBadge: Boolean,
    isGameOverAnimationActive: Boolean,
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
    joystick: @Composable (Modifier) -> Unit,
) {
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = !isGameOverAnimationActive && !isReady,
            enter = fadeIn(tween(READY_BUTTON_TRANSITION_DURATION_MILLIS)),
            exit = fadeOut(tween(READY_BUTTON_TRANSITION_DURATION_MILLIS)),
            modifier = Modifier.fillMaxSize(),
        ) {
            ReadyButton(
                onReady = onReady,
                modifier = Modifier.fillMaxSize(),
            )
        }
        AnimatedVisibility(
            visible = !isGameOverAnimationActive && isReady,
            enter = fadeIn(tween(READY_BUTTON_TRANSITION_DURATION_MILLIS)),
            exit = fadeOut(tween(READY_BUTTON_TRANSITION_DURATION_MILLIS)),
            modifier = Modifier.fillMaxSize(),
        ) {
            joystick(Modifier.fillMaxSize())
        }
        AnimatedVisibility(
            visible = showResultBadge && resultBadge != null,
            enter = fadeIn(
                animationSpec = tween(
                    durationMillis = GameCeremonyTimings.GAME_OVER_BADGE_ENTRANCE_DURATION_MILLIS,
                ),
            ) + scaleIn(
                initialScale = 0.9f,
                animationSpec = if (resultBadge?.isVictory == true) {
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                } else {
                    tween(
                        durationMillis = GameCeremonyTimings.GAME_OVER_BADGE_ENTRANCE_DURATION_MILLIS,
                    )
                },
            ),
            exit = fadeOut(
                animationSpec = tween(
                    durationMillis = GameCeremonyTimings.GAME_OVER_RETURN_FADE_DURATION_MILLIS,
                ),
            ) + scaleOut(
                targetScale = 0.9f,
                animationSpec = tween(
                    durationMillis = GameCeremonyTimings.GAME_OVER_RETURN_FADE_DURATION_MILLIS,
                ),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            resultBadge?.let { badge ->
                Image(
                    painter = painterResource(badge.resource),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

internal data class ResultBadgeVisual(
    val resource: DrawableResource,
    val isVictory: Boolean,
)

internal fun GameState.resultBadgeFor(position: Position): ResultBadgeVisual? {
    val winner = gameOverResult?.winner ?: return null
    val player = when (position) {
        Position.TOP -> topPlayer
        Position.BOTTOM -> bottomPlayer
    }
    val isVictory = winner.id == player.id
    return ResultBadgeVisual(
        resource = if (isVictory) {
            Res.drawable.badge_victory
        } else {
            Res.drawable.badge_defeat
        },
        isVictory = isVictory,
    )
}

@Composable
private fun ReadyButton(
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Image(
        painter = painterResource(
            if (isPressed) Res.drawable.ready_btn_rip else Res.drawable.ready_btn,
        ),
        contentDescription = null,
        modifier = modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onReady,
        ),
        contentScale = ContentScale.Fit,
    )
}

@Preview(name = "Ready")
@Composable
private fun ReadyOrJoystickReadyPreview() {
    ReadyOrJoystickPreview(isReady = false)
}

@Preview(name = "Joystick")
@Composable
private fun ReadyOrJoystickActivePreview() {
    ReadyOrJoystickPreview(isReady = true)
}

@Composable
private fun ReadyOrJoystickPreview(isReady: Boolean) {
    ReadyOrJoystick(
        isReady = isReady,
        resultBadge = null,
        showResultBadge = false,
        isGameOverAnimationActive = false,
        onReady = {},
        modifier = Modifier.size(width = 400.dp, height = 220.dp),
    ) { modifier ->
        RikishiJoystick(
            modifier = modifier,
            primaryColor = playerOneColor,
            accentColor = playerOneColor,
            onMove = {},
        )
    }
}
