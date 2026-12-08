package dev.andrei.alauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

object LauncherColors {
    val Background = Color(0xFF000000)
    val Text = Color(0xFFEDEDED)
    val TextSecondary = Color(0xFFA8A8A8)
    val TextMuted = Color(0xFF8A8A8A)
    val TextRail = Color(0xFFBDBDBD)
    val Disabled = Color(0xFF4A4A4A)
    val Outline = Color(0xFF2E2E2E)
    val Surface = Color(0xFF141414)
    val DefaultAccent = Color(0xFFE8B04B)
}

/** The user-chosen accent colour. Read with `LocalAccent.current`. */
val LocalAccent = staticCompositionLocalOf { LauncherColors.DefaultAccent }

@Composable
fun ALauncherTheme(accent: Color = LauncherColors.DefaultAccent, content: @Composable () -> Unit) {
    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = LauncherColors.Background,
        background = LauncherColors.Background,
        onBackground = LauncherColors.Text,
        surface = LauncherColors.Background,
        onSurface = LauncherColors.Text,
        surfaceContainer = LauncherColors.Surface,
        surfaceContainerHigh = LauncherColors.Surface,
        onSurfaceVariant = LauncherColors.TextSecondary,
        outline = LauncherColors.Outline,
    )
    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography(), content = content)
    }
}
