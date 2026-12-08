package dev.andrei.alauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object LauncherColors {
    val Background = Color(0xFF000000)
    val Text = Color(0xFFEDEDED)
    val TextSecondary = Color(0xFFA8A8A8)
    val TextMuted = Color(0xFF8A8A8A)
    val TextRail = Color(0xFFBDBDBD)
    val Disabled = Color(0xFF4A4A4A)
    val Outline = Color(0xFF2E2E2E)
    val Accent = Color(0xFFE8B04B)
}

private val colorScheme = darkColorScheme(
    primary = LauncherColors.Accent,
    onPrimary = LauncherColors.Background,
    background = LauncherColors.Background,
    onBackground = LauncherColors.Text,
    surface = LauncherColors.Background,
    onSurface = LauncherColors.Text,
    onSurfaceVariant = LauncherColors.TextSecondary,
    outline = LauncherColors.Outline,
)

@Composable
fun ALauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content,
    )
}
