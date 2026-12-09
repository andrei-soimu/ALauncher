package dev.andrei.alauncher.ui.home

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.Alignment
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.andrei.alauncher.data.weather.TemperatureUnit
import dev.andrei.alauncher.data.weather.WeatherUi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.data.prefs.ClockFormatPref
import dev.andrei.alauncher.ui.theme.LocalAccent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.andrei.alauncher.R
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.focus.FocusSettings
import dev.andrei.alauncher.data.focus.FocusSchedule
import dev.andrei.alauncher.ui.settings.use24Hour
import androidx.compose.ui.platform.LocalContext
import java.time.ZonedDateTime
import dev.andrei.alauncher.ui.theme.LauncherColors

@Composable
fun HomeScreen(
    favourites: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onRemoveFavourite: (AppEntry) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    clockFormat: ClockFormatPref,
    weather: WeatherUi,
    showWeather: Boolean,
    temperatureUnit: TemperatureUnit,
    onRefreshWeather: () -> Unit,
    focus: FocusSettings,
    onSelectFocus: (Int) -> Unit,
    onEditFocus: (Int) -> Unit,
    dockActions: List<DockAction>,
    torchOn: Boolean,
    torchAvailable: Boolean,
    onDockAction: (DockAction) -> Unit,
    onOpenSettings: () -> Unit,
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock by rememberClockText(clockFormat)
    val haptics = LocalHapticFeedback.current

    val header: @Composable () -> Unit = {
        Column {
            Text(
                text = clock.time,
                color = LauncherColors.Text,
                fontSize = 76.sp,
                lineHeight = 80.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = (-2).sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                modifier = Modifier
                    .semantics { heading() }
                    .clickable(onClickLabel = "Open alarms", role = Role.Button, onClick = onClockClick),
            )
            Text(
                text = clock.date,
                color = LauncherColors.TextSecondary,
                fontSize = 17.sp,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clickable(onClickLabel = "Open calendar", role = Role.Button, onClick = onDateClick),
            )
            if (showWeather) {
                WeatherRow(
                    ui = weather,
                    unit = temperatureUnit,
                    onRefresh = onRefreshWeather,
                    onSetup = onOpenSettings,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (focus.enabled) {
                val context = LocalContext.current
                // Re-checked every minute along with the clock.
                val until = remember(focus, clock.time, clockFormat) {
                    val active = focus.active ?: return@remember null
                    FocusSchedule.activeAt(focus.modes, ZonedDateTime.now())
                        ?.takeIf { it.modeId == active.id }
                        ?.let { FocusSchedule.formatTime(it.end.toLocalTime(), use24Hour(context, clockFormat)) }
                }
                FocusLine(
                    until = until,
                    focus = focus,
                    onSelect = onSelectFocus,
                    onEdit = onEditFocus,
                    modifier = Modifier.padding(top = if (showWeather) 0.dp else 8.dp),
                )
            }
        }
    }

    // Scrolls only when it doesn't fit (large font, 8 favourites, landscape).
    val favouriteList: @Composable (Modifier) -> Unit = { mod ->
        Column(mod.verticalScroll(rememberScrollState())) {
            favourites.forEach { app -> FavouriteRow(app, onLaunch, onAppInfo, onRemoveFavourite) }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(LauncherColors.Background)
            .safeDrawingPadding()
            // Long-press on empty space opens settings (rows and buttons consume their own presses).
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenSettings()
                })
            },
    ) {
        val landscape = maxWidth > maxHeight && maxHeight < 600.dp
        val short = maxHeight < 640.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 32.dp,
                    end = 32.dp,
                    top = if (landscape) 16.dp else 48.dp,
                    bottom = if (landscape) 12.dp else 32.dp,
                ),
        ) {
            if (landscape) {
                Row(Modifier.weight(1f)) {
                    Box(Modifier.weight(1f)) { header() }
                    favouriteList(Modifier.weight(1f))
                }
            } else {
                header()
                Spacer(Modifier.height(if (short) 24.dp else 56.dp))
                favouriteList(Modifier.weight(1f))
            }

            if (!isDefaultLauncher) {
                TextButton(onClick = onRequestDefault, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.set_default_launcher),
                        color = LocalAccent.current,
                        fontSize = 15.sp,
                    )
                }
            }

            Dock(
                actions = dockActions,
                torchOn = torchOn,
                torchAvailable = torchAvailable,
                onAction = onDockAction,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 420.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouriteRow(
    app: AppEntry,
    onLaunch: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onRemoveFavourite: (AppEntry) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box {
        Text(
            text = app.label,
            color = LauncherColors.Text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .heightIn(min = 52.dp)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = "Open",
                    onClick = { onLaunch(app) },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                    onLongClickLabel = "App options",
                )
                .padding(vertical = 8.dp),
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("Remove from favourites") }, onClick = { menuOpen = false; onRemoveFavourite(app) })
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; onAppInfo(app) })
        }
    }
}
