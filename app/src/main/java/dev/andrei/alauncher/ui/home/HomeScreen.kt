package dev.andrei.alauncher.ui.home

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
import dev.andrei.alauncher.ui.theme.LauncherColors

@Composable
fun HomeScreen(
    favourites: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    dockShortcuts: List<DockShortcut>,
    torchOn: Boolean,
    torchAvailable: Boolean,
    onShortcut: (DockShortcut) -> Unit,
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock by rememberClockText()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LauncherColors.Background)
            .safeDrawingPadding()
            .padding(start = 32.dp, end = 32.dp, top = 48.dp, bottom = 32.dp),
    ) {
        Text(
            text = clock.time,
            color = LauncherColors.Text,
            fontSize = 76.sp,
            lineHeight = 80.sp,
            fontWeight = FontWeight.ExtraLight,
            letterSpacing = (-2).sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.clickable(onClickLabel = "Open alarms", role = Role.Button, onClick = onClockClick),
        )
        Text(
            text = clock.date,
            color = LauncherColors.TextSecondary,
            fontSize = 17.sp,
            modifier = Modifier
                .padding(top = 6.dp)
                .clickable(onClickLabel = "Open calendar", role = Role.Button, onClick = onDateClick),
        )

        Spacer(Modifier.height(64.dp))

        favourites.forEach { app -> FavouriteRow(app, onLaunch, onAppInfo) }

        Spacer(Modifier.weight(1f))

        if (!isDefaultLauncher) {
            TextButton(onClick = onRequestDefault, modifier = Modifier.padding(bottom = 16.dp)) {
                Text(
                    text = stringResource(R.string.set_default_launcher),
                    color = LauncherColors.Accent,
                    fontSize = 15.sp,
                )
            }
        }

        Dock(
            shortcuts = dockShortcuts,
            torchOn = torchOn,
            torchAvailable = torchAvailable,
            onShortcut = onShortcut,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavouriteRow(
    app: AppEntry,
    onLaunch: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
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
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; onAppInfo(app) })
        }
    }
}
