package dev.andrei.alauncher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.ui.theme.LauncherColors
import dev.andrei.alauncher.ui.theme.LocalAccent

/** The three bottom shortcuts. An empty slot keeps its space so the others don't shift. */
@Composable
fun Dock(
    actions: List<DockAction>,
    torchOn: Boolean,
    torchAvailable: Boolean,
    onAction: (DockAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            val icon = DockIcons.of(action)
            if (icon == null) {
                Spacer(Modifier.size(56.dp))
                return@forEach
            }
            val isTorch = action == DockAction.TORCH
            val active = isTorch && torchOn
            OutlinedIconButton(
                onClick = { onAction(action) },
                enabled = !isTorch || torchAvailable,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (active) accent else LauncherColors.Outline),
                colors = IconButtonDefaults.outlinedIconButtonColors(
                    containerColor = if (active) accent else LauncherColors.Background,
                    contentColor = if (active) LauncherColors.Background else LauncherColors.Text,
                    disabledContentColor = LauncherColors.Disabled,
                ),
                modifier = Modifier
                    .size(56.dp)
                    .semantics { if (isTorch) stateDescription = if (torchOn) "On" else "Off" },
            ) {
                Icon(icon, contentDescription = action.label, modifier = Modifier.size(22.dp))
            }
        }
    }
}
