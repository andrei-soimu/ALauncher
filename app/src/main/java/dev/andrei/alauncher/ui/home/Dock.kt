package dev.andrei.alauncher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.andrei.alauncher.ui.theme.LauncherColors

/** The three bottom shortcuts. Which ones appear becomes configurable in milestone 5. */
enum class DockShortcut(val label: String, val icon: ImageVector) {
    PHONE("Phone", DockIcons.Phone),
    TORCH("Torch", DockIcons.Torch),
    CAMERA("Camera", DockIcons.Camera),
}

@Composable
fun Dock(
    shortcuts: List<DockShortcut>,
    torchOn: Boolean,
    torchAvailable: Boolean,
    onShortcut: (DockShortcut) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shortcuts.forEach { shortcut ->
            val isTorch = shortcut == DockShortcut.TORCH
            val active = isTorch && torchOn
            val enabled = !isTorch || torchAvailable
            OutlinedIconButton(
                onClick = { onShortcut(shortcut) },
                enabled = enabled,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (active) LauncherColors.Accent else LauncherColors.Outline),
                colors = IconButtonDefaults.outlinedIconButtonColors(
                    containerColor = if (active) LauncherColors.Accent else LauncherColors.Background,
                    contentColor = if (active) LauncherColors.Background else LauncherColors.Text,
                    disabledContentColor = LauncherColors.Disabled,
                ),
                modifier = Modifier
                    .size(56.dp)
                    .semantics { if (isTorch) stateDescription = if (torchOn) "On" else "Off" },
            ) {
                Icon(shortcut.icon, contentDescription = shortcut.label, modifier = Modifier.size(22.dp))
            }
        }
    }
}
