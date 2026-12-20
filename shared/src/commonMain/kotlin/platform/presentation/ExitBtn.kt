package platform.presentation

import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.theme.appGold
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.back_arrow
import sumo.shared.generated.resources.exit_app_arrow

@Composable
expect fun ExitArrow(modifier: Modifier = Modifier)

@Composable
fun PlatformExitArrow(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Icon(
        painter = painterResource(resource = Res.drawable.back_arrow),
        tint = appGold,
        contentDescription = stringResource(Res.string.exit_app_arrow),
        modifier = modifier.clickable { onClick() }
    )
}