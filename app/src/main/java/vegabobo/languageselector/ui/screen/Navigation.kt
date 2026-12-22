package vegabobo.languageselector.ui.screen

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import vegabobo.languageselector.R
import vegabobo.languageselector.service.UserServiceProvider
import vegabobo.languageselector.backup.LanguageBackup
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import vegabobo.languageselector.ui.screen.main.MainScreenVm
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import vegabobo.languageselector.ui.screen.Destinations.ABOUT
import vegabobo.languageselector.ui.screen.Destinations.APP_INFO
import vegabobo.languageselector.ui.screen.Destinations.HOME
import vegabobo.languageselector.ui.screen.about.AboutScreen
import vegabobo.languageselector.ui.screen.appinfo.AppInfoScreen
import vegabobo.languageselector.ui.screen.main.MainScreen
import dev.chrisbanes.haze.rememberHazeState
import vegabobo.languageselector.ui.components.Defaults
import vegabobo.languageselector.ui.components.LocalBackdropHaze
import vegabobo.languageselector.ui.components.sharedAxisZEnter
import vegabobo.languageselector.ui.components.sharedAxisZExit
import vegabobo.languageselector.ui.components.FloatingPillBar
import vegabobo.languageselector.ui.components.FloatingPillClearance
import vegabobo.languageselector.ui.components.FloatingPillItem
import vegabobo.languageselector.ui.theme.Appearance

object Destinations {
    const val HOME = "home"
    const val APP_INFO = "app_info"
    const val ABOUT = "about"
}

@Composable
fun Navigation(appearance: Appearance, onAppearanceChange: (Appearance) -> Unit) {
    val currentAppearance by rememberUpdatedState(appearance)
    val updateAppearance by rememberUpdatedState(onAppearanceChange)
    val navController = rememberNavController()
    val context = LocalContext.current
    val service by UserServiceProvider.connection.binder.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(service, lifecycle) {
        val connected = service ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { LanguageBackup.autoIfDue(context, connected) }
    }
    Box(Modifier.fillMaxSize()) {
        NavHost(
            modifier = Modifier.fillMaxSize(),
            navController = navController,
            startDestination = HOME,
            enterTransition = { sharedAxisZEnter(true) },
            exitTransition = { sharedAxisZExit(true) },
            popEnterTransition = { sharedAxisZEnter(false) },
            popExitTransition = { sharedAxisZExit(false) }
        ) {
            composable(
                route = HOME
            ) {
                val vm: MainScreenVm = hiltViewModel()
                HomePages(
                    vm = vm,
                    appearance = currentAppearance,
                    onAppearanceChange = updateAppearance,
                    navigateToAppScreen = { navController.navigate("$APP_INFO/$it") },
                    navigateToAbout = { navController.navigate(ABOUT) }
                )
            }

            composable(
                route = "$APP_INFO/{app_id}",
                arguments = listOf(navArgument("app_id") { type = NavType.StringType })
            ) { backStackEntry ->
                val appId = backStackEntry.arguments?.getString("app_id") ?: return@composable
                AppInfoScreen(appId = appId, navigateBack = { navController.navigateUp() })
            }

            composable(route = ABOUT) {
                AboutScreen(navigateBack = { navController.navigateUp() })
            }
        }
    }
}

@Composable
private fun HomePages(vm: MainScreenVm, appearance: Appearance, onAppearanceChange: (Appearance) -> Unit,
                      navigateToAppScreen: (String) -> Unit, navigateToAbout: () -> Unit) {
    val pager = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val showTabs by remember(ime, density) { derivedStateOf { ime.getBottom(density) == 0 } }
    val tabClearance = if (showTabs) FloatingPillClearance + Defaults.SpaceMedium else 0.dp
    fun goTo(page: Int) { scope.launch { pager.animateScrollToPage(page, animationSpec = spring(stiffness = 400f, dampingRatio = .85f)) } }
    BackHandler(enabled = pager.currentPage != 0) { goTo(0) }
    val haze = rememberHazeState()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), userScrollEnabled = showTabs,
            beyondViewportPageCount = 1) { page ->
            if (page == 0) MainScreen(tabClearance, mainScreenVm = vm, navigateToAppScreen = navigateToAppScreen,
                navigateToSettings = { goTo(1) }, backdropHaze = haze)
            else SettingsScreen(tabClearance, appearance, onAppearanceChange, onRestored = vm::fillListOfApps, about = navigateToAbout,
                backdropHaze = haze)
        }
        CompositionLocalProvider(LocalBackdropHaze provides haze) { if (showTabs) {
            val appLabel = "App"
            val settingsLabel = stringResource(R.string.neo_settings)
            FloatingPillBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                items = listOf(
                    FloatingPillItem(Icons.Default.Apps, appLabel, pager.currentPage == 0) { goTo(0) },
                    FloatingPillItem(Icons.Default.Settings, settingsLabel, pager.currentPage == 1) { goTo(1) },
                ),
            )
        } }
    }
}
