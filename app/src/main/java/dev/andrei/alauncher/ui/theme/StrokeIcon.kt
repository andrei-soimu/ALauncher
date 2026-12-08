package dev.andrei.alauncher.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Builds a 24×24 outline icon from SVG path data, 1.6 stroke, tinted by Icon(). */
fun strokeIcon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Small UI glyphs (Feather Icons, MIT). */
object UiIcons {
    val Up = strokeIcon("Up", "M18 15l-6-6-6 6")
    val Down = strokeIcon("Down", "M6 9l6 6 6-6")
    val Close = strokeIcon("Close", "M18 6L6 18M6 6l12 12")
    val Plus = strokeIcon("Plus", "M12 5v14M5 12h14")
    val Back = strokeIcon("Back", "M15 18l-6-6 6-6")
    val Search = strokeIcon("Search", "M19 11a8 8 0 1 1-16 0 8 8 0 0 1 16 0z", "M21 21l-4.35-4.35")
}
