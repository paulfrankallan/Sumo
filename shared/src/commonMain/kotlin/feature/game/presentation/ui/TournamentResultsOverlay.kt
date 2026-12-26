package feature.game.presentation.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import feature.common.model.Position
import feature.game.presentation.TournamentResults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.exit_to_menu
import sumo.shared.generated.resources.new_tournament
import sumo.shared.generated.resources.tournament_champion
import sumo.shared.generated.resources.tournament_fights_won
import sumo.shared.generated.resources.tournament_runner_up
import sumo.shared.generated.resources.tournament_win_rate
import sumo.shared.generated.resources.victory_stone_blue_144
import sumo.shared.generated.resources.victory_stone_red_144
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

private val Gold = Color(0xFFFFD978)
private val Bronze = Color(0xFFC29561)

@Composable
internal fun TournamentResultsOverlay(
    results: TournamentResults,
    onNewTournament: () -> Unit,
    onExitToMenu: () -> Unit,
    safeContentInsets: WindowInsets = WindowInsets.safeContent,
) {
    val isPreview = LocalInspectionMode.current
    val dim = remember(results, isPreview) { Animatable(if (isPreview) 0.5f else 0f) }
    val entrance = remember(results, isPreview) { Animatable(if (isPreview) 1f else 0f) }
    val shimmer = remember(results) { Animatable(-1f) }
    val glow = remember(results) { Animatable(0f) }
    var revealed by remember(results, isPreview) { mutableStateOf(isPreview) }
    var settled by remember(results, isPreview) { mutableStateOf(isPreview) }

    LaunchedEffect(results, isPreview) {
        if (isPreview) return@LaunchedEffect
        dim.animateTo(0.5f, tween(500))
        // Audio integration: play a wooden impact or taiko strike when the plaques settle.
        entrance.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        revealed = true
        delay(200.milliseconds)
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
        val safePadding = safeContentInsets.asPaddingValues()
        val plaqueWidth = minOf(maxWidth * 0.86f, maxHeight * 0.96f)
        val availablePlaqueHeight = (
            (maxHeight - safePadding.calculateTopPadding() - safePadding.calculateBottomPadding() -
                (32.dp + 48.dp) * 2 - 24.dp) / 2
            ).coerceAtLeast(0.dp)
        val plaqueHeight = minOf(plaqueWidth * 0.52f, availablePlaqueHeight)
        val separation = plaqueHeight / 2 + 8.dp
        val screenHeight = maxHeight
        val totalFights = results.topFightsWon.toLong() + results.bottomFightsWon
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim.value)))
        ResultsPlaque(
            champion = results.champion == Position.TOP,
            wins = results.topFightsWon,
            totalFights = totalFights,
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
            wins = results.bottomFightsWon,
            totalFights = totalFights,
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
            TournamentActions(
                onNewTournament = onNewTournament,
                onExitToMenu = onExitToMenu,
                modifier = Modifier
                    .padding(top = 32.dp)
                    .align(Alignment.TopCenter)
                    .padding(top = safePadding.calculateTopPadding()).rotate(180f),
            )
            TournamentActions(
                onNewTournament = onNewTournament,
                onExitToMenu = onExitToMenu,
                modifier = Modifier
                    .padding(bottom = 32.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = safePadding.calculateBottomPadding()),
            )
        }
    }
}

@Composable
private fun TournamentActions(
    onNewTournament: () -> Unit,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        TextButton(
            onClick = onNewTournament,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Gold.copy(alpha = 0.65f)),
            colors = ButtonDefaults.textButtonColors(containerColor = Color(0xE52B1A0E)),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            Text(
                stringResource(Res.string.new_tournament),
                color = Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        TextButton(
            onClick = onExitToMenu,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
            colors = ButtonDefaults.textButtonColors(containerColor = Color(0xE51A120D)),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            Text(
                stringResource(Res.string.exit_to_menu),
                color = Gold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ResultsPlaque(
    champion: Boolean,
    wins: Int,
    totalFights: Long,
    revealed: Boolean,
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
        if (plaqueHeight <= 0.dp || maxWidth <= 0.dp) return@BoxWithConstraints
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
            for (x in listOf(h * 0.1f, w - h * 0.1f)) {
                for (y in listOf(h * 0.1f, h * 0.9f)) {
                    drawCircle(metal.copy(alpha = 0.7f), h * 0.012f, Offset(x, y))
                }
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
        Row(
            modifier = Modifier.fillMaxSize().padding(
                horizontal = plaqueHeight * 0.16f,
                vertical = plaqueHeight * 0.13f,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VictoryMarker(
                filled = revealed,
                stone = stone,
                rim = metal,
                shimmer = if (champion) {
                    (1f - abs(shimmer - 0.5f) * 2f).coerceIn(0f, 1f)
                } else {
                    0f
                },
                modifier = Modifier.size(plaqueHeight * 0.46f),
            )
            Spacer(Modifier.width(plaqueHeight * 0.12f))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                val textStyle = TextStyle(
                    color = metal,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    shadow = Shadow(Color.Black, Offset(1.5f, 2f), 2f),
                )
                val winRate = if (totalFights > 0) {
                    ((wins.toLong() * 100 + totalFights / 2) / totalFights).toInt()
                } else {
                    0
                }
                Text(
                    text = if (champion) "優勝" else "準優勝",
                    style = textStyle,
                    fontSize = (plaqueHeight.value * 0.17f).sp,
                    lineHeight = (plaqueHeight.value * 0.19f).sp,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(
                        if (champion) Res.string.tournament_champion else Res.string.tournament_runner_up,
                    ),
                    style = textStyle,
                    fontSize = (plaqueHeight.value * 0.13f).sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (plaqueHeight.value * 0.012f).sp,
                    lineHeight = (plaqueHeight.value * 0.15f).sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(plaqueHeight * 0.03f))
                Box(
                    Modifier.fillMaxWidth(0.9f).height(1.dp)
                        .background(metal.copy(alpha = 0.35f)),
                )
                Spacer(Modifier.height(plaqueHeight * 0.03f))
                Text(
                    text = stringResource(Res.string.tournament_fights_won, wins, totalFights),
                    style = textStyle,
                    fontSize = (plaqueHeight.value * 0.085f).sp,
                    lineHeight = (plaqueHeight.value * 0.10f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.tournament_win_rate, "$winRate%"),
                    style = textStyle.copy(color = metal.copy(alpha = 0.8f)),
                    fontSize = (plaqueHeight.value * 0.08f).sp,
                    lineHeight = (plaqueHeight.value * 0.095f).sp,
                    maxLines = 1,
                )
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
        targetValue = if (filled) 1.1f else 0f,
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
        totalFights = 1,
        revealed = true,
        stone = Res.drawable.victory_stone_red_144,
        shimmer = -1f,
        glow = 0f,
        modifier = Modifier.width(320.dp).height(154.dp),
    )
}

@Preview(name = "First to three result")
@Composable
private fun FirstToThreePlaquePreview() {
    ResultsPlaque(
        champion = true,
        wins = 8,
        totalFights = 15,
        revealed = true,
        stone = Res.drawable.victory_stone_blue_144,
        shimmer = -1f,
        glow = 0f,
        modifier = Modifier.width(320.dp).height(154.dp),
    )
}
