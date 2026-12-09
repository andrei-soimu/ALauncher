package dev.andrei.alauncher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.andrei.alauncher.data.focus.FocusSettings
import dev.andrei.alauncher.ui.theme.LauncherColors
import dev.andrei.alauncher.ui.theme.LocalAccent

/**
 * The active focus mode under the weather (only shown once focus modes are turned on).
 * Tap: pick Default or a custom mode. Long-press: edit the active mode.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusLine(
    focus: FocusSettings,
    onSelect: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** End time of the running scheduled window, e.g. "07:00"; null if switched by hand. */
    until: String? = null,
) {
    val accent = LocalAccent.current
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val active = focus.active

    Box(modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = "Change focus mode",
                    onClick = { menuOpen = true },
                    onLongClickLabel = "Edit focus mode",
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEdit(active?.id ?: focus.modes.first().id)
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(7.dp)
                    .background(if (active != null) accent else LauncherColors.Disabled, CircleShape),
            )
            Text(
                text = active?.let { "${it.name} on" + (until?.let { u -> " · until $u" } ?: "") } ?: "No focus mode",
                fontSize = 15.sp,
                color = if (active != null) LauncherColors.TextSecondary else LauncherColors.TextMuted,
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            val options = listOf(FocusSettings.DEFAULT_ID to "Default") + focus.modes.map { it.id to it.name }
            options.forEach { (id, name) ->
                val isActive = id == (active?.id ?: FocusSettings.DEFAULT_ID)
                DropdownMenuItem(
                    text = { Text(name, color = if (isActive) accent else LauncherColors.Text) },
                    onClick = { menuOpen = false; if (!isActive) onSelect(id) },
                    modifier = Modifier.semantics { selected = isActive },
                )
            }
        }
    }
}
