package dev.andrei.alauncher.ui.home

import dev.andrei.alauncher.data.prefs.ClockFormatPref
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import dev.andrei.alauncher.data.time.ClockFormat
import java.time.LocalDateTime

data class ClockText(val time: String, val date: String)

private fun snapshot(context: Context, format: ClockFormatPref): ClockText {
    val now = LocalDateTime.now()
    val is24 = when (format) {
        ClockFormatPref.SYSTEM -> DateFormat.is24HourFormat(context)
        ClockFormatPref.H12 -> false
        ClockFormatPref.H24 -> true
    }
    return ClockText(
        time = ClockFormat.time(now, is24),
        date = ClockFormat.date(now),
    )
}

/**
 * Current time and date, updated by the system's minute tick and on time / timezone /
 * 12-24h changes. No polling timer.
 */
@Composable
fun rememberClockText(format: ClockFormatPref): State<ClockText> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(snapshot(context, format)) }
    DisposableEffect(context, format) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                state.value = snapshot(context, format)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        // Catch up immediately (e.g. coming back after the screen was off).
        state.value = snapshot(context, format)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}
