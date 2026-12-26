package app.nav

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.russhwolf.settings.ExperimentalSettingsApi
import feature.ads.ShowInterstitialAd
import feature.feedback.UserFeedbackScreen
import feature.feedback.nav.USER_FEEDBACK_SCREEN_ROUTE
import feature.game.nav.PLAY_GAME_ROUTE
import feature.game.presentation.GameScreen
import feature.home.nav.HOME_SCREEN_ROUTE
import feature.home.presentation.HomeScreen
import feature.instructions.nav.INSTRUCTIONS_SCREEN_ROUTE
import feature.instructions.presentation.InstructionsScreen
import feature.settings.nav.SETTINGS_SCREEN_ROUTE
import feature.settings.presentation.SettingsScreen
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.koin.compose.koinInject

val NavController = compositionLocalOf<NavHostController> { error("No NavController found!") }

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalSettingsApi::class, ExperimentalResourceApi::class
)
@Composable
fun AppNav(
    bannerHeight: Int = 0,
    showInterstitialAd: ShowInterstitialAd,
    showBannerAd: (Boolean) -> Unit,
    privacyOptionsRequired: Boolean,
    showPrivacyOptions: () -> Unit,
) {
    val viewModel: AppNavViewModel = koinInject()
    val navigator = NavController.current
    val backStackEntry by navigator.currentBackStackEntryAsState()
    val configRevision by viewModel.configRevision.collectAsState()
    val isBannerAdVisible = remember { mutableStateOf(false) }
    LaunchedEffect(backStackEntry?.destination?.route) {
        viewModel.onIntent(AppNavIntent.ScreenView(backStackEntry?.destination?.route))
    }
    LaunchedEffect(backStackEntry?.destination?.route, configRevision) {
        isBannerAdVisible.value = viewModel.isBannerAdVisibleForRoute(backStackEntry)
        showBannerAd(isBannerAdVisible.value)
    }
    NavHost(
        navController = navigator,
        startDestination = HOME_SCREEN_ROUTE,
        modifier = Modifier
            .padding(bottom = if(isBannerAdVisible.value) bannerHeight.dp else 0.dp)
            .fillMaxSize()
    ) {
        composable(route = HOME_SCREEN_ROUTE) {
            HomeScreen()
        }
        composable(
            route = PLAY_GAME_ROUTE,
            arguments = listOf(),
        ) { backStackEntry ->
            GameScreen(
                onBoutCompleted = { viewModel.onBoutCompleted(showInterstitialAd) },
                onExitToMenu = {
                    if (!navigator.popBackStack(HOME_SCREEN_ROUTE, inclusive = false)) {
                        navigator.navigate(HOME_SCREEN_ROUTE)
                    }
                },
            )
        }
        composable(route = SETTINGS_SCREEN_ROUTE) {
            SettingsScreen(
                privacyOptionsRequired = privacyOptionsRequired,
                showPrivacyOptions = showPrivacyOptions,
            )
        }
        composable(
            route = INSTRUCTIONS_SCREEN_ROUTE
        ) {
            InstructionsScreen()
        }
        composable(route = USER_FEEDBACK_SCREEN_ROUTE) {
            UserFeedbackScreen()
        }
    }
}
