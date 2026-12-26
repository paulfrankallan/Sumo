package feature.game.presentation.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import feature.common.model.Position
import feature.game.presentation.TournamentResults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.victory_stone_blue_144
import sumo.shared.generated.resources.victory_stone_red_144
import kotlin.math.abs

private val Gold = Color(0xFFFFD978)
private val Bronze = Color(0xFFC29561)

@Composable
internal fun TournamentResultsOverlay(
    results: TournamentResults,
    onNewTournament: () -> Unit,
) {
    val dim = remember(results) { Animatable(0f) }
    val entrance = remember(results) { Animatable(0f) }
    val shimmer = remember(results) { Animatable(-1f) }
    val glow = remember(results) { Animatable(0f) }
    var revealed by remember(results) { mutableIntStateOf(0) }
    var settled by remember(results) { mutableStateOf(false) }

    LaunchedEffect(results) {
        dim.animateTo(0.5f, tween(500))
        // Audio integration: play a wooden impact or taiko strike when the plaques settle.
        entrance.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        val stoneCount = maxOf(results.topWins, results.bottomWins)
            .coerceIn(0, results.gameMode.stoneCount)
        repeat(stoneCount) { index ->
            revealed = index + 1
            // Audio integration: play a stone impact for each newly filled socket.
            if (index < stoneCount - 1) delay(200)
        }
        // Audio integration: trigger championship celebration when the final stone appears.
        launch {
            glow.animateTo(1f, tween(350))
            glow.animateTo(0f, tween(900))
        }
        shimmer.animateTo(2f, tween(1000))
        settled = true
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        val plaqueWidth = minOf(maxWidth * 0.86f, maxHeight * 0.96f)
        val plaqueHeight = plaqueWidth * 0.39f
        val separation = plaqueHeight * 0.56f
        val screenHeight = maxHeight
        val safePadding = WindowInsets.safeContent.asPaddingValues()
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim.value)))
        ResultsPlaque(
            champion = results.champion == Position.TOP,
            wins = results.topWins,
            stoneCount = results.gameMode.stoneCount,
            revealed = revealed,
            stone = Res.drawable.victory_stone_blue_144,
            shimmer = shimmer.value,
            glow = glow.value,
            modifier = Modifier
                .offset(y = -separation)
                .width(plaqueWidth)
                .height(plaqueHeight)
                .graphicsLayer {
                    translationY = -(1f - entrance.value) * (screenHeight.toPx() / 2f + size.height)
                }
                .rotate(180f),
        )
        ResultsPlaque(
            champion = results.champion == Position.BOTTOM,
            wins = results.bottomWins,
            stoneCount = results.gameMode.stoneCount,
            revealed = revealed,
            stone = Res.drawable.victory_stone_red_144,
            shimmer = shimmer.value,
            glow = glow.value,
            modifier = Modifier
                .offset(y = separation)
                .width(plaqueWidth)
                .height(plaqueHeight)
                .graphicsLayer {
                    translationY = (1f - entrance.value) * (screenHeight.toPx() / 2f + size.height)
                },
        )
        if (settled) {
            NewTournamentButton(
                onClick = onNewTournament,
                modifier = Modifier.align(Alignment.TopCenter)
                    .padding(top = safePadding.calculateTopPadding()).rotate(180f),
            )
            NewTournamentButton(
                onClick = onNewTournament,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = safePadding.calculateBottomPadding()),
            )
        }
    }
}

@Composable
private fun NewTournamentButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.padding(8.dp)) {
        Text("NEW TOURNAMENT", color = Gold, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun ResultsPlaque(
    champion: Boolean,
    wins: Int,
    stoneCount: Int,
    revealed: Int,
    stone: DrawableResource,
    shimmer: Float,
    glow: Float,
    modifier: Modifier = Modifier,
) {
    val metal = if (champion) Gold else Bronze
    BoxWithConstraints(
        modifier = modifier.shadow(12.dp, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val plaqueHeight = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val corner = CornerRadius(h * 0.09f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF774521), Color(0xFF2D160D), Color(0xFF593018), Color(0xFF21110C)),
                ),
                cornerRadius = corner,
            )
            for (i in 0..15) {
                val y = h * (0.08f + i * 0.055f)
                drawLine(
                    color = Color(0xFFB77C45).copy(alpha = if (i % 3 == 0) 0.12f else 0.06f),
                    start = Offset(w * 0.04f, y),
                    end = Offset(w * 0.96f, y + h * 0.012f),
                    strokeWidth = h * 0.008f,
                )
            }
            drawRoundRect(
                color = metal.copy(alpha = 0.8f),
                topLeft = Offset(h * 0.045f, h * 0.045f),
                size = Size(w - h * 0.09f, h - h * 0.09f),
                cornerRadius = corner,
                style = Stroke(h * 0.025f),
            )
            val ropeRadius = h * 0.017f
            val step = h * 0.045f
            val count = (w / step).toInt()
            for (i in 2 until count - 1) {
                val x = i * step
                val color = if (i % 2 == 0) metal else Color(0xFF70451F)
                drawCircle(color, ropeRadius, Offset(x, h * 0.09f))
                drawCircle(color, ropeRadius, Offset(x, h * 0.91f))
            }
            val sideCount = (h / step).toInt()
            for (i in 3 until sideCount - 2) {
                val color = if (i % 2 == 0) metal else Color(0xFF70451F)
                drawCircle(color, ropeRadius, Offset(h * 0.09f, i * step))
                drawCircle(color, ropeRadius, Offset(w - h * 0.09f, i * step))
            }
            if (champion && glow > 0f) {
                drawRoundRect(
                    color = Gold.copy(alpha = glow * 0.16f),
                    cornerRadius = corner,
                )
                for (i in 0..7) {
                    val x = w * (0.12f + i * 0.105f)
                    val y = h * if (i % 2 == 0) 0.18f else 0.82f
                    drawCircle(Gold.copy(alpha = glow * 0.8f), h * 0.012f, Offset(x, y))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(vertical = plaqueHeight * 0.10f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            val textStyle = TextStyle(
                color = metal,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                shadow = Shadow(Color.Black, Offset(1.5f, 2f), 2f),
            )
            Text(
                text = if (champion) "優勝" else "準優勝",
                style = textStyle,
                fontSize = (plaqueHeight.value * 0.25f).sp,
                lineHeight = (plaqueHeight.value * 0.29f).sp,
            )
            Text(
                text = if (champion) "CHAMPION" else "RUNNER-UP",
                style = textStyle,
                fontSize = (plaqueHeight.value * 0.105f).sp,
                letterSpacing = (plaqueHeight.value * 0.012f).sp,
                lineHeight = (plaqueHeight.value * 0.13f).sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(0.64f),
                horizontalArrangement = if (stoneCount == 1) Arrangement.Center else Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(stoneCount) { index ->
                    VictoryMarker(
                        filled = index < wins && index < revealed,
                        stone = stone,
                        rim = metal,
                        shimmer = if (champion) {
                            (1f - abs(shimmer - index.toFloat() / (stoneCount - 1).coerceAtLeast(1)) * 5f)
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        },
                        modifier = Modifier.size(plaqueHeight * 0.17f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun VictoryMarker(
    filled: Boolean,
    stone: DrawableResource,
    rim: Color,
    shimmer: Float,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (filled) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "Stone settling",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(Color(0xFF160B08), r)
            drawCircle(rim.copy(alpha = 0.8f), r * 0.94f, style = Stroke(r * 0.11f))
        }
        Image(
            painter = painterResource(stone),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        )
        if (shimmer > 0f && scale > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Gold.copy(alpha = shimmer * 0.5f), size.minDimension * 0.35f * scale)
            }
        }

    }
}

@Preview(name = "Single fight result")
@Composable
private fun SingleFightPlaquePreview() {
    ResultsPlaque(
        champion = true,
        wins = 1,
        stoneCount = 1,
        revealed = 1,
        stone = Res.drawable.victory_stone_red_144,
        shimmer = -1f,
        glow = 0f,
        modifier = Modifier.width(320.dp).height(125.dp),
    )
}

@Preview(name = "First to three result")
@Composable
private fun FirstToThreePlaquePreview() {
    ResultsPlaque(
        champion = true,
        wins = 3,
        stoneCount = 3,
        revealed = 3,
        stone = Res.drawable.victory_stone_blue_144,
        shimmer = -1f,
        glow = 0f,
        modifier = Modifier.width(320.dp).height(125.dp),
    )
}
