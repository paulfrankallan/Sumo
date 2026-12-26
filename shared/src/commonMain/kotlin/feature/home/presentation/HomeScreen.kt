package feature.home.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.rememberNavController
import app.nav.NavController
import app.presentation.DialogWrapper
import feature.common.events.DialogEvent
import feature.common.presentation.Intent
import feature.game.nav.navigateToPlayGame
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import sumo.shared.generated.resources.Res
import sumo.shared.generated.resources.home_bg
import sumo.shared.generated.resources.home_sumo_hero
import sumo.shared.generated.resources.play
import sumo.shared.generated.resources.start_btn
import sumo.shared.generated.resources.start_btn_rip
import sumo.shared.generated.resources.sumo_title

@Composable
fun HomeScreen() {
    val viewModel: HomeViewModel = koinInject()
    val state by viewModel.state.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onIntent(HomeIntent.StopMusic)
                }

                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onIntent(HomeIntent.StartMusic)
                }

                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    state.events.filterIsInstance<DialogEvent>().firstOrNull()?.let { dialogEvent ->
        DialogWrapper(dialogEvent) {
            viewModel.onEventComplete(dialogEvent.id)
        }
    }
    HomeContent(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun HomeContent(
    state: HomeState,
    onIntent: (Intent) -> Unit,
) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            HomeTopBar(
                musicOn = state.musicOn,
                toggleMusic = { onIntent(HomeIntent.ToggleMusic) }
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .paint(
                painter = painterResource(Res.drawable.home_bg),
                contentScale = ContentScale.FillBounds
            )
    ) { innerPadding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(innerPadding)) {
            val contentHeight = maxHeight
            val logoHeight = (contentHeight * 0.50f).coerceIn(70.dp, 130.dp)
            val buttonHeight = (contentHeight * 0.50f).coerceIn(100.dp, 250.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = contentHeight)
                    .padding(top = 16.dp)
                    .padding(bottom = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                BoxWithConstraints(
                    modifier = Modifier.height(logoHeight).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val logoWidth = minOf(250.dp, maxWidth * 0.7f, maxHeight / 0.6f)
                    Column(Modifier.width(logoWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(Res.drawable.home_sumo_hero),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.Fit,
                        )
                        Image(
                            painter = painterResource(Res.drawable.sumo_title),
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth(),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }
                SumoLaunchBtn(modifier = Modifier.height(buttonHeight).fillMaxWidth())
                GameModeSelector(
                    selected = state.gameMode,
                    onSelect = { onIntent(HomeIntent.SelectGameMode(it)) },
                )
            }
        }
    }
}

@Composable
fun SumoLaunchBtn(
    modifier: Modifier = Modifier,
) {
    val navigator = NavController.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val onClick = {
        navigator.navigateToPlayGame()
    }
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        val buttonSize = minOf(240.dp, maxWidth * 0.5f, maxHeight * 1f)
        Image(
            painter = painterResource(
                if (isPressed) {
                    Res.drawable.start_btn_rip
                } else {
                    Res.drawable.start_btn
                }
            ),
            contentDescription = stringResource(Res.string.play),
            modifier = Modifier
                .size(buttonSize)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentScale = ContentScale.Fit,
        )
    }
}

@Preview(name = "Home")
@Composable
private fun HomeScreenPreview() {
    CompositionLocalProvider(NavController provides rememberNavController()) {
        HomeContent(
            state = HomeState(musicOn = true),
            onIntent = {},
        )
    }
}

@Preview(name = "Home small", widthDp = 320, heightDp = 568)
@Composable
private fun HomeScreenSmallPreview() {
    CompositionLocalProvider(NavController provides rememberNavController()) {
        HomeContent(
            state = HomeState(musicOn = true),
            onIntent = {},
        )
    }

}

@Preview(name = "Home with banner", widthDp = 320, heightDp = 568)
@Composable
private fun HomeScreenBannerPreview() {
    CompositionLocalProvider(NavController provides rememberNavController()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                HomeContent(state = HomeState(musicOn = true), onIntent = {})
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(100.dp).background(Color.DarkGray),
                contentAlignment = Alignment.Center,
            ) {
                Text("Banner ad", color = Color.White)
            }
        }
    }
}
