package feature.game.presentation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import feature.game.domain.model.GameMode
import org.jetbrains.compose.resources.painterResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.victory_stone_blue_36
import sumo.shared.generated.resources.victory_stone_red_36

private val PanelGold = Color(0xFFD8B16A)
private val GemBrightening = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            1.15f, 0f, 0f, 0f, 12f,
            0f, 1.15f, 0f, 0f, 12f,
            0f, 0f, 1.15f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

@Composable
internal fun TournamentWinsPanel(
    topStones: Int,
    bottomStones: Int,
    modifier: Modifier = Modifier,
    stoneCount: Int = GameMode.FIRST_TO_FIVE.stoneCount,
) {
    val blue = topStones.coerceIn(0, stoneCount)
    val red = bottomStones.coerceIn(0, stoneCount - blue)
    BoxWithConstraints(
        modifier = modifier.width(16.dp).semantics {
            contentDescription = "Blue: $blue stones, red: $red stones"
        },
        contentAlignment = Alignment.Center,
    ) {
        val stoneSize = minOf(maxWidth * 0.7f, ((maxHeight - 20.dp) / stoneCount) * 0.8f, 12.dp)
            .coerceAtLeast(0.dp)
        Canvas(Modifier.fillMaxSize()) {
            val corner = CornerRadius(size.width * 0.3f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF704426), Color(0xFF29160F), Color(0xFF4A291A)),
                ),
                cornerRadius = corner,
            )
            val inset = size.width * 0.0f
            drawRoundRect(
                color = PanelGold,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = corner,
                style = Stroke(size.width * 0.06f),
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WinsSymbol(Modifier.rotate(180f))
            repeat(stoneCount) { index ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(stoneSize), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(Color(0xFF170D09))
                            drawCircle(
                                color = PanelGold.copy(alpha = 0.85f),
                                radius = size.minDimension * 0.50f,
                                style = Stroke(size.minDimension * 0.06f),
                            )
                        }
                        val stone = when {
                            index < blue -> Res.drawable.victory_stone_blue_36
                            index >= stoneCount - red -> Res.drawable.victory_stone_red_36
                            else -> null
                        }
                        if (stone != null) {
                            Image(
                                painter = painterResource(stone),
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(0.dp),
                                colorFilter = GemBrightening,
                            )
                            Canvas(Modifier.fillMaxSize()) {
                                val glint = Offset(size.width * 0.15f, size.height * 0.3f)
                                val radius = size.minDimension * 0.17f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.75f),
                                            Color.White.copy(alpha = 0f),
                                        ),
                                        center = glint,
                                        radius = radius,
                                    ),
                                    radius = radius,
                                    center = glint,
                                )
                            }
                        }
                    }
                }
            }
            WinsSymbol()
        }
    }
}

@Composable
private fun WinsSymbol(modifier: Modifier = Modifier) {
    Text(
        text = "勝",
        modifier = modifier,
        color = PanelGold,
        fontSize = 12.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        style = TextStyle(shadow = Shadow(Color.Black, Offset(1f, 1f), 1f)),
    )
}

@Preview(name = "Empty")
@Composable
private fun EmptyWinsPanelPreview() {
    TournamentWinsPanel(topStones = 0, bottomStones = 0, modifier = Modifier.size(20.dp, 240.dp))
}

@Preview(name = "Contested")
@Composable
private fun ContestedWinsPanelPreview() {
    TournamentWinsPanel(topStones = 2, bottomStones = 3, modifier = Modifier.size(20.dp, 240.dp))
}
