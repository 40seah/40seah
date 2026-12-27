package app.fortyseah.design.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * One stroke on a 24-unit grid, so every icon has the same weight; [mirrored] ones flip right to left. None says
 * what the app is for.
 */
enum class LineIcon(
    val path: String,
    val mirrored: Boolean = false,
) {
    GLOBE(circle(12f, 12f, 9f) + "M3 12h18M12 3c3.2 3 3.2 15 0 18M12 3c-3.2 3-3.2 15 0 18"),
    CALENDAR("M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4"),
    TIMER(circle(12f, 13f, 8f) + "M12 9v4l2 2M9 2h6"),
    BOOK("M5 4h12a2 2 0 0 1 2 2v14H7a2 2 0 0 1-2-2zM5 18a2 2 0 0 1 2-2h12"),
    GLOSSARY("M3 5h6a3 3 0 0 1 3 3v12a2 2 0 0 0-2-2H3zM21 5h-6a3 3 0 0 0-3 3v12a2 2 0 0 1 2-2h7z"),
    REPEAT("M17 2l3 3-3 3M4 11V9a4 4 0 0 1 4-4h12M7 22l-3-3 3-3M20 13v2a4 4 0 0 1-4 4H4"),
    SYNC("M20 4v5h-5M4 20v-5h5M4.8 9.5a7.6 7.6 0 0 1 12.6-2.9L20 9M19.2 14.5a7.6 7.6 0 0 1-12.6 2.9L4 15"),
    HISTORY("M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3 2"),
    PIN("M12 21s-6-6-6-11a6 6 0 0 1 12 0c0 5-6 11-6 11z" + circle(12f, 10f, 2f)),
    BELL("M6 16v-5a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0"),
    SUNSET("M3 18h18M7 18a5 5 0 0 1 10 0M12 5v4M5 10l2 1.2M19 10l-2 1.2"),
    EYE_OFF(
        "M3 3l18 18M10.6 6.1A9 9 0 0 1 12 6c5 0 9 6 9 6a15 15 0 0 1-3 3.6M6.6 6.6C4.2 8.2 3 12 3 12s4 6 9 6" +
            "a8.6 8.6 0 0 0 3.4-0.7",
    ),
    LOCK("M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2zM8 11V8a4 4 0 0 1 8 0v3"),
    PEOPLE(circle(9f, 8f, 3.5f) + "M3 20a6 6 0 0 1 12 0M15.5 4.6a3.5 3.5 0 0 1 0 6.8M18 14.3a6 6 0 0 1 3 5.7"),
    CLOUD("M7 18h10a4 4 0 0 0 0-8 6 6 0 0 0-11.6 1.5A3.5 3.5 0 0 0 7 18z"),
    EXPORT("M12 3v12M8 7l4-4 4 4M5 15v4a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-4"),
    COPY(
        "M10 8h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-9a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2zM5 16a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2",
    ),
    TRASH("M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"),
    INFO(circle(12f, 12f, 9f) + "M12 11v6M12 7.5v0.01"),
    FORWARD("M9 5l7 7-7 7", mirrored = true),
    BACK("M19 12H5M11 6l-6 6 6 6", mirrored = true),
    CLOSE("M6 6l12 12M18 6L6 18"),
    SEARCH(circle(10.5f, 10.5f, 6.5f) + "M15.5 15.5L21 21"),
    CHECK(circle(12f, 12f, 9f) + "M8 12.5l3 3 5-6"),

    /** Something still to check off. */
    OPEN(circle(12f, 12f, 9f)),

    /** Something she has to act on. */
    WARNING("M12 4L2.5 20h19zM12 10v4.5M12 17v0.01"),
    QUESTION(circle(12f, 12f, 9f) + "M9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .8-1 1.5v.7M12 17v0.01"),

    PLAY(circle(12f, 12f, 9f) + "M10 8.5l6 3.5-6 3.5z"),
    PAUSE(circle(12f, 12f, 9f) + "M10 9v6M14 9v6"),

    /** The tabs. */
    TODAY(circle(12f, 12f, 8f) + circle(12f, 12f, 2.5f)),
    CLOCK(circle(12f, 12f, 8.5f) + "M12 7v5l3 2"),
    SETTINGS(
        circle(12f, 12f, 3f) +
            "M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1",
    ),
    ;

    /** The icon as a vector, stroked in the current color. */
    val vector: ImageVector by lazy {
        ImageVector
            .Builder(name.lowercase(), 24.dp, 24.dp, 24f, 24f, autoMirror = mirrored)
            .addPath(
                PathParser().parsePathString(path).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()
    }
}

/** [icon] in [tint], decorative: the row or button it sits in carries the words. */
@Composable
fun LineIconView(
    icon: LineIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.Icon,
) {
    Icon(icon.vector, contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** A circle as path commands, for icons drawn on the same stroke as the rest. */
private fun circle(
    cx: Float,
    cy: Float,
    r: Float,
): String = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"
