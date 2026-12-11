package dev.andrei.alauncher.ui.drawer

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import dev.andrei.alauncher.ui.theme.LocalAccent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.ui.theme.LauncherColors
import kotlinx.coroutines.launch

@Composable
fun DrawerScreen(
    state: DrawerState,
    favouriteKeys: Set<String>,
    onToggleFavourite: (AppEntry) -> Unit,
    /** Focus mode whose favourites are shown, named in the menu; null for Default's. */
    favouritesOwner: String? = null,
    onLaunch: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val insets = WindowInsets.safeDrawing.asPaddingValues()

    // Letter picked on the rail. Sections near the end can't scroll to the top, so the
    // rail's pick wins until the user drags the list themselves.
    var railPick by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) railPick = null }
    }

    // The letter of the section currently at the top of the list.
    val scrolledLetter by remember(state) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex - 1 // minus the "ALL APPS" title
            state.headerIndex.entries.lastOrNull { it.value <= first }?.key
                ?: state.headerIndex.keys.firstOrNull()
        }
    }
    val activeLetter = railPick ?: scrolledLetter

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(LauncherColors.Background),
    ) {
        LazyColumn(
            state = listState,
            // Clip below the status bar so rows don't scroll under the system clock.
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(top = insets.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 32.dp,
                end = 8.dp,
                top = 40.dp,
                bottom = insets.calculateBottomPadding() + 48.dp,
            ),
        ) {
            item(key = "title") {
                Text(
                    text = "ALL APPS",
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .semantics { heading() },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.5.sp,
                    color = LauncherColors.TextMuted,
                )
            }
            items(state.rows, key = { it.key }, contentType = { it::class }) { row ->
                when (row) {
                    is DrawerRow.Header -> SectionHeader(row.letter, row.letter == activeLetter)
                    is DrawerRow.App -> AppRow(
                        app = row.entry,
                        isFavourite = row.entry.key in favouriteKeys,
                        favouritesOwner = favouritesOwner,
                        onToggleFavourite = onToggleFavourite,
                        onLaunch = onLaunch,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall,
                    )
                }
            }
        }

        AlphabetRail(
            available = state.headerIndex.keys,
            active = activeLetter,
            onLetter = { letter ->
                railPick = letter
                // +1 for the "ALL APPS" title item.
                state.headerIndex[letter]?.let { scope.launch { listState.scrollToItem(it + 1) } }
            },
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(
                    top = insets.calculateTopPadding(),
                    bottom = insets.calculateBottomPadding(),
                ),
        )
    }
}

@Composable
private fun SectionHeader(letter: String, active: Boolean) {
    Text(
        text = letter,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (active) LocalAccent.current else LauncherColors.TextMuted,
        modifier = Modifier
            .padding(top = 14.dp, bottom = 2.dp)
            .semantics { heading() },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    app: AppEntry,
    isFavourite: Boolean,
    favouritesOwner: String?,
    onToggleFavourite: (AppEntry) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box {
        Text(
            text = app.label,
            fontSize = 21.sp,
            fontWeight = FontWeight.Light,
            color = LauncherColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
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
                .padding(vertical = 10.dp),
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = {
                    val list = favouritesOwner?.let { "$it favourites" } ?: "favourites"
                    Text(if (isFavourite) "Remove from $list" else "Add to $list")
                },
                onClick = { menuOpen = false; onToggleFavourite(app) },
            )
            DropdownMenuItem(text = { Text("App info") }, onClick = { menuOpen = false; onAppInfo(app) })
            DropdownMenuItem(text = { Text("Uninstall") }, onClick = { menuOpen = false; onUninstall(app) })
        }
    }
}
