package dev.andrei.alauncher.ui.drawer

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import dev.andrei.alauncher.ui.theme.LocalAccent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.andrei.alauncher.data.apps.AppSections
import dev.andrei.alauncher.ui.theme.LauncherColors

/**
 * Vertical "# A … Z" index. Tap a letter or drag along the rail to jump.
 * Letters with no apps are dimmed and skipped.
 */
@Composable
fun AlphabetRail(
    available: Set<String>,
    active: String?,
    onLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val letters = AppSections.ALPHABET
    val haptics = LocalHapticFeedback.current
    val accent = LocalAccent.current
    var railHeight by remember { mutableIntStateOf(1) }
    val currentAvailable by rememberUpdatedState(available)
    val currentOnLetter by rememberUpdatedState(onLetter)
    var lastPicked by remember { mutableIntStateOf(-1) }

    fun pickAt(y: Float) {
        val i = (y / railHeight * letters.size).toInt().coerceIn(0, letters.lastIndex)
        if (i == lastPicked) return
        // Snap to the nearest letter that has apps.
        val target = letters.indices
            .filter { letters[it] in currentAvailable }
            .minByOrNull { kotlin.math.abs(it - i) } ?: return
        lastPicked = i
        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        currentOnLetter(letters[target])
    }

    // 22dp per letter when there's room; shrink to fit short screens (landscape).
    BoxWithConstraints(modifier) {
        val letterHeight = minOf(22.dp, maxHeight / letters.size)
        val letterFont = with(LocalDensity.current) { (letterHeight * 0.7f).toSp() }.let { if (it.value > 12f) 12.sp else it }
        Column(
            modifier = Modifier
                .width(44.dp)
                .onSizeChanged { railHeight = it.height.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures(onPress = { lastPicked = -1; pickAt(it.y) })
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { lastPicked = -1; pickAt(it.y) },
                        onVerticalDrag = { change, _ -> change.consume(); pickAt(change.position.y) },
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { letter ->
                val has = letter in available
                val isActive = letter == active
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(letterHeight)
                        .semantics {
                            if (has) {
                                role = Role.Button
                                contentDescription = "Jump to $letter"
                                onClick { onLetter(letter); true }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = letter,
                        fontSize = letterFont,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isActive -> accent
                            has -> LauncherColors.TextRail
                            else -> LauncherColors.Disabled
                        },
                    )
                }
            }
        }
    }
}
