package dev.andrei.alauncher.ui.pager

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.andrei.alauncher.DefaultLauncher
import dev.andrei.alauncher.SystemIntents
import dev.andrei.alauncher.container
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.data.favourites.DefaultFavourites
import dev.andrei.alauncher.data.prefs.LauncherSettings
import dev.andrei.alauncher.ui.drawer.DrawerScreen
import dev.andrei.alauncher.ui.drawer.DrawerViewModel
import dev.andrei.alauncher.ui.home.HomeScreen
import dev.andrei.alauncher.ui.home.HomeViewModel
import dev.andrei.alauncher.ui.settings.SettingsActivity
import dev.andrei.alauncher.ui.settings.FocusPrompt
import dev.andrei.alauncher.ui.settings.FocusPromptDialog
import dev.andrei.alauncher.data.focus.FocusSettings
import dev.andrei.alauncher.ui.theme.LauncherColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val PAGE_HOME = 0
private const val PAGE_DRAWER = 1

/**
 * Two pages: Home (0) and the app drawer (1). Swiping right-to-left opens the drawer.
 * [homePressed] emits when the Home button is pressed while we are already in front.
 */
@Composable
fun LauncherPager(settings: LauncherSettings, homePressed: Flow<Unit>) {
    val context = LocalContext.current
    val container = context.container
    // Not saveable on purpose: whenever the launcher is (re)created it starts on Home.
    val pager = remember { PagerState(currentPage = PAGE_HOME) { 2 } }
    val scope = rememberCoroutineScope()

    val drawerViewModel: DrawerViewModel = viewModel { DrawerViewModel(container.appRepository, container.settings) }
    val drawerState by drawerViewModel.state.collectAsStateWithLifecycle()
    val favouriteKeys by drawerViewModel.favouriteKeys.collectAsStateWithLifecycle()
    val favouritesOwner by drawerViewModel.favouritesOwner.collectAsStateWithLifecycle()

    val homeViewModel: HomeViewModel = viewModel {
        HomeViewModel(container.appRepository, container.settings) { DefaultFavourites.packages(context) }
    }
    val favourites by homeViewModel.favourites.collectAsStateWithLifecycle()

    val torch = container.torch
    val torchOn by torch.isOn.collectAsStateWithLifecycle()
    val onDockAction: (DockAction) -> Unit = { action ->
        if (action == DockAction.TORCH) {
            if (!torch.toggle()) Toast.makeText(context, "Torch unavailable right now", Toast.LENGTH_SHORT).show()
        } else {
            SystemIntents.open(context, action)
        }
    }

    val weatherRepo = container.weather
    val weather by weatherRepo.state.collectAsStateWithLifecycle()
    // Refresh when the source changes, and (if stale) whenever Home comes back.
    LaunchedEffect(settings.weatherEnabled, settings.weatherSourceKey) { weatherRepo.refresh(settings) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { weatherRepo.refresh(settings) }

    var isDefault by remember { mutableStateOf(DefaultLauncher.isDefault(context)) }
    val requestDefault = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { isDefault = DefaultLauncher.isDefault(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isDefault = DefaultLauncher.isDefault(context) }

    var focusPrompt by remember { mutableStateOf(false) }
    if (focusPrompt) {
        FocusPromptDialog(
            prompt = FocusPrompt.GRANT,
            onOpenSettings = { focusPrompt = false; context.startActivity(container.focus.accessSettingsIntent()) },
            onDismiss = { focusPrompt = false },
        )
    }

    LaunchedEffect(homePressed) {
        homePressed.collect { pager.animateScrollToPage(PAGE_HOME) }
    }
    // Returning to the launcher after opening an app: always land on Home.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { scope.launch { pager.scrollToPage(PAGE_HOME) } }

    // Back from the drawer returns Home; on Home, back does nothing (nowhere to go).
    BackHandler(enabled = true) {
        if (pager.currentPage != PAGE_HOME) scope.launch { pager.animateScrollToPage(PAGE_HOME) }
    }

    HorizontalPager(
        state = pager,
        beyondViewportPageCount = 1,
        modifier = Modifier.background(LauncherColors.Background),
    ) { page ->
        when (page) {
            PAGE_HOME -> HomeScreen(
                favourites = favourites,
                onLaunch = homeViewModel::launch,
                onAppInfo = homeViewModel::openAppInfo,
                onRemoveFavourite = homeViewModel::removeFavourite,
                onClockClick = { SystemIntents.openAlarms(context) },
                onDateClick = { SystemIntents.openCalendar(context) },
                clockFormat = settings.clockFormat,
                weather = weather,
                showWeather = settings.weatherEnabled,
                temperatureUnit = settings.temperatureUnit,
                onRefreshWeather = { weatherRepo.refresh(settings, force = true) },
                focus = settings.focus,
                onSelectFocus = { id ->
                    // Switching to a custom mode needs DND access; Default never does.
                    if (id == FocusSettings.DEFAULT_ID || container.focus.hasAccess()) container.settings.setActiveFocus(id)
                    else focusPrompt = true
                },
                onEditFocus = { id ->
                    context.startActivity(Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_FOCUS_MODE, id))
                },
                dockActions = settings.dock,
                torchOn = torchOn,
                torchAvailable = torch.isAvailable,
                onDockAction = onDockAction,
                onOpenSettings = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
                isDefaultLauncher = isDefault,
                onRequestDefault = { requestDefault.launch(DefaultLauncher.requestIntent(context)) },
            )
            PAGE_DRAWER -> DrawerScreen(
                state = drawerState,
                favouriteKeys = favouriteKeys,
                favouritesOwner = favouritesOwner,
                onToggleFavourite = { app ->
                    if (!drawerViewModel.toggleFavourite(app)) {
                        Toast.makeText(
                            context,
                            "${favouritesOwner?.let { "$it favourites" } ?: "Favourites"} are full (${LauncherSettings.MAX_FAVOURITES})",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onLaunch = drawerViewModel::launch,
                onAppInfo = drawerViewModel::openAppInfo,
                onUninstall = drawerViewModel::uninstall,
            )
        }
    }
}
