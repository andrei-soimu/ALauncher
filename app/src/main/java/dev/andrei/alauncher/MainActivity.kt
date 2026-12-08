package dev.andrei.alauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.andrei.alauncher.ui.theme.ALauncherTheme
import dev.andrei.alauncher.ui.theme.LauncherColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            ALauncherTheme {
                LauncherRoot()
            }
        }
    }
}

@Composable
private fun LauncherRoot() {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(DefaultLauncher.isDefault(context)) }
    val requestDefault = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { isDefault = DefaultLauncher.isDefault(context) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isDefault = DefaultLauncher.isDefault(context)
    }

    // A home screen has nowhere to go back to.
    BackHandler(enabled = true) {}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LauncherColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Placeholder until the Home screen lands in milestone 3.
        Text(
            text = "ALauncher",
            color = LauncherColors.Text,
            fontSize = 40.sp,
            fontWeight = FontWeight.ExtraLight,
        )
        if (!isDefault) {
            TextButton(onClick = { requestDefault.launch(DefaultLauncher.requestIntent(context)) }) {
                Text(
                    text = stringResource(R.string.set_default_launcher),
                    color = LauncherColors.Accent,
                    fontSize = 16.sp,
                )
            }
        }
    }
}
