package feature.game.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.presentation.HealthBar
import app.theme.playerOneColor
import app.theme.playerTwoColor
import app.theme.sumoSand
import org.jetbrains.compose.resources.painterResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.janome

@Composable
internal fun PlayerHealthHud(
    health: Int,
    playerColor: Color,
    modifier: Modifier = Modifier,
) {
    HealthBar(
        modifier = modifier.fillMaxWidth(0.64f),
        health = health,
        foregroundColor = playerColor,
        backgroundColor = sumoSand,
        height = 16.dp,
    )
}

@Preview(name = "Red - full health")
@Composable
private fun RedHudStartPreview() {
    PlayerHealthHudPreview(health = 100, isBlue = false)
}

@Preview(name = "Blue - full health")
@Composable
private fun BlueHudStartPreview() {
    PlayerHealthHudPreview(health = 100, isBlue = true)
}

@Preview(name = "Red - low health")
@Composable
private fun RedHudInProgressPreview() {
    PlayerHealthHudPreview(health = 30, isBlue = false)
}

@Preview(name = "Blue - partial health")
@Composable
private fun BlueHudInProgressPreview() {
    PlayerHealthHudPreview(health = 60, isBlue = true)
}

@Preview(name = "Red - no health")
@Composable
private fun RedHudCompletePreview() {
    PlayerHealthHudPreview(health = 0, isBlue = false)
}

@Preview(name = "Blue - no health")
@Composable
private fun BlueHudCompletePreview() {
    PlayerHealthHudPreview(health = 0, isBlue = true)
}

@Composable
private fun PlayerHealthHudPreview(health: Int, isBlue: Boolean) {
    Box(
        modifier = Modifier.width(400.dp).height(72.dp).paint(
            painter = painterResource(Res.drawable.janome),
            contentScale = ContentScale.FillBounds,
        ),
        contentAlignment = Alignment.Center,
    ) {
        PlayerHealthHud(
            health = health,
            playerColor = if (isBlue) playerTwoColor else playerOneColor,
            modifier = if (isBlue) Modifier.rotate(180f) else Modifier,
        )
    }
}
