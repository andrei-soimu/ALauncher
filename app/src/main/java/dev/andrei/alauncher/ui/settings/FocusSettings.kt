package dev.andrei.alauncher.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.focus.CallRule
import dev.andrei.alauncher.data.focus.FocusCodec
import dev.andrei.alauncher.data.focus.FocusMode
import dev.andrei.alauncher.data.focus.OtherNotifications
import dev.andrei.alauncher.ui.theme.LauncherColors
import dev.andrei.alauncher.ui.theme.LocalAccent
import dev.andrei.alauncher.ui.theme.UiIcons

/** "2 apps · Starred contacts", counting only apps that are still installed. */
internal fun focusSummary(mode: FocusMode, installed: List<AppEntry>): String {
    val count = installed.count { it.packageName in mode.allowedApps }
    val apps = when (count) { 0 -> "No apps"; 1 -> "1 app"; else -> "$count apps" }
    return "$apps · ${mode.calls.label}"
}

/** Full-screen editor for one custom mode. Every change is saved immediately. */
@Composable
internal fun FocusModeDialog(
    mode: FocusMode,
    apps: List<AppEntry>,
    hasListenerAccess: Boolean,
    onChange: ((FocusMode) -> FocusMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = LocalAccent.current
    val context = LocalContext.current
    // Edited locally so typing isn't disturbed by the round trip through DataStore.
    var name by remember(mode.id) { mutableStateOf(mode.name) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(LauncherColors.Background)
                .padding(top = insets.calculateTopPadding()),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = insets.calculateBottomPadding() + 32.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(UiIcons.Back, "Done", tint = LauncherColors.Text) }
                    Text(
                        text = name.ifBlank { mode.name },
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        color = LauncherColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { raw ->
                        name = FocusCodec.cleanName(raw)
                        if (name.isNotBlank()) onChange { it.copy(name = name.trim()) }
                    },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LauncherColors.Outline,
                        focusedLabelColor = accent,
                        cursorColor = accent,
                        focusedTextColor = LauncherColors.Text,
                        unfocusedTextColor = LauncherColors.Text,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }

            item { SectionTitle("Calls from") }
            item {
                ChoiceRow(
                    options = CallRule.entries,
                    selected = mode.calls,
                    label = { it.label },
                    onSelect = { rule -> onChange { it.copy(calls = rule) } },
                )
            }
            if (mode.calls == CallRule.STARRED) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Hint("Star people in your Contacts app.", modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
                            } catch (_: ActivityNotFoundException) {
                            }
                        }) { Text("Open Contacts", color = accent) }
                    }
                }
            }
            if (mode.calls != CallRule.EVERYONE) {
                item {
                    SwitchRow(
                        title = "Repeat callers",
                        subtitle = "A second call from the same number within 15 minutes rings",
                        checked = mode.repeatCallers,
                        onChange = { on -> onChange { it.copy(repeatCallers = on) } },
                    )
                }
            }

            item { SectionTitle("Other apps' notifications") }
            item {
                ChoiceRow(
                    options = OtherNotifications.entries,
                    selected = mode.others,
                    label = { it.label },
                    onSelect = { choice -> onChange { it.copy(others = choice) } },
                )
            }
            item {
                Hint(
                    when (mode.others) {
                        OtherNotifications.SILENT -> "They stay in the notification shade without sound, for later."
                        OtherNotifications.HIDE -> "They are removed as they arrive and can't be seen later."
                    },
                )
            }

            val allowed = apps.count { it.packageName in mode.allowedApps }
            item { SectionTitle("Allowed apps  $allowed") }
            item {
                Hint(
                    if (hasListenerAccess) "Notifications from these apps still make a sound."
                    else "Needs notification access (Settings › Focus modes). Until then these apps are silenced too.",
                )
            }
            items(apps, key = { it.packageName }) { app ->
                val checked = app.packageName in mode.allowedApps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .toggleable(value = checked, role = Role.Checkbox) { on ->
                            onChange { m -> m.copy(allowedApps = if (on) m.allowedApps + app.packageName else m.allowedApps - app.packageName) }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = app.label,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light,
                        color = LauncherColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(16.dp))
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = accent,
                            checkmarkColor = LauncherColors.Background,
                            uncheckedColor = LauncherColors.TextMuted,
                        ),
                    )
                }
            }
        }
    }
}

internal enum class FocusPrompt { GRANT, REVOKE }

/** Explains the permissions when opting in, and how to take them back when opting out. */
@Composable
internal fun FocusPromptDialog(
    prompt: FocusPrompt,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    onOpenListenerSettings: (() -> Unit)? = null,
    dndGranted: Boolean = true,
) {
    val accent = LocalAccent.current
    val (title, text) = when (prompt) {
        FocusPrompt.GRANT -> "Allow Do Not Disturb access" to
            "To silence notifications and calls, ALauncher needs Do Not Disturb access. " +
            "Android will show a list: turn on ALauncher, then come back. " +
            "Notification access, to let your chosen apps through, can be allowed next in settings."
        FocusPrompt.REVOKE -> "Focus modes are off" to
            "ALauncher's modes were removed and it no longer looks at notifications. " +
            "It still has the permissions you gave it; you can turn them off in system settings."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LauncherColors.Surface,
        titleContentColor = LauncherColors.Text,
        textContentColor = LauncherColors.TextSecondary,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (prompt == FocusPrompt.GRANT || dndGranted) {
                    TextButton(onClick = onOpenSettings) {
                        Text(if (prompt == FocusPrompt.GRANT) "Open settings" else "Do Not Disturb access", color = accent)
                    }
                }
                onOpenListenerSettings?.let {
                    TextButton(onClick = it) { Text("Notification access", color = accent) }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (prompt == FocusPrompt.GRANT) "Later" else "Keep", color = LauncherColors.TextSecondary)
                }
            }
        },
    )
}

/** Android 13+ blocks notification access for sideloaded apps until the user allows it. */
@Composable
internal fun RestrictedSettingsHint(onAppInfo: () -> Unit) {
    Column {
        Hint(
            "Notification access lets your allowed apps make a sound. If Android says the setting " +
                "is restricted (apps installed from a download): open App info, tap ⋮ › " +
                "Allow restricted settings, then try again.",
        )
        TextButton(onClick = onAppInfo) { Text("App info", color = LocalAccent.current) }
    }
}
