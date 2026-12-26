package feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import feature.game.domain.model.GameMode
import org.jetbrains.compose.resources.stringResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.game_mode
import sumo.shared.generated.resources.game_mode_five
import sumo.shared.generated.resources.game_mode_single
import sumo.shared.generated.resources.game_mode_three

private val ModeGold = Color(0xFFD8B16A)
private val ModeShape = RoundedCornerShape(8.dp)

@Composable
internal fun GameModeSelector(
    selected: GameMode,
    onSelect: (GameMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupLabel = stringResource(Res.string.game_mode)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF56351E), Color(0xFF1F100A))),
                ModeShape,
            )
            .border(1.dp, ModeGold.copy(alpha = 0.8f), ModeShape)
            .padding(3.dp)
            .selectableGroup()
            .semantics { contentDescription = groupLabel },
    ) {
        GameMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val label = when (mode) {
                GameMode.SINGLE_FIGHT -> stringResource(Res.string.game_mode_single)
                GameMode.FIRST_TO_THREE -> stringResource(Res.string.game_mode_three)
                GameMode.FIRST_TO_FIVE -> stringResource(Res.string.game_mode_five)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(mode) },
                    )
                    .padding(2.dp)
                    .background(
                        if (isSelected) Color(0xFF7C5124) else Color.Transparent,
                        ModeShape,
                    )
                    .then(
                        if (isSelected) Modifier.border(1.dp, ModeGold, ModeShape) else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color(0xFFFFE6A3) else ModeGold.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Preview(name = "Game mode selector")
@Composable
private fun GameModeSelectorPreview() {
    GameModeSelector(selected = GameMode.FIRST_TO_THREE, onSelect = {})
}
