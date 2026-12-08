package dev.andrei.alauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.andrei.alauncher.R
import dev.andrei.alauncher.ui.theme.LauncherColors

/** Placeholder home page; clock, weather, favourites and dock arrive in milestones 3–4. */
@Composable
fun HomeScreen(
    isDefaultLauncher: Boolean,
    onRequestDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LauncherColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "ALauncher",
            color = LauncherColors.Text,
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraLight,
        )
        if (!isDefaultLauncher) {
            TextButton(onClick = onRequestDefault) {
                Text(
                    text = stringResource(R.string.set_default_launcher),
                    color = LauncherColors.Accent,
                    fontSize = 16.sp,
                )
            }
        }
    }
}
