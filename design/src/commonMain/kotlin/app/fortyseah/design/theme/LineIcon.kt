package app.fortyseah.design.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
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
    COMPASS(circle(12f, 12f, 9f) + "M15.5 8.5l-2 5-5 2 2-5z"),
    CALENDAR(CALENDAR_LEAF),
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
    APP_ICON("M8 4h8a4 4 0 0 1 4 4v8a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4V8a4 4 0 0 1 4-4z" + circle(12f, 12f, 3.5f)),
    PEOPLE(circle(9f, 8f, 3.5f) + "M3 20a6 6 0 0 1 12 0M15.5 4.6a3.5 3.5 0 0 1 0 6.8M18 14.3a6 6 0 0 1 3 5.7"),
    CLOUD("M7 18h10a4 4 0 0 0 0-8 6 6 0 0 0-11.6 1.5A3.5 3.5 0 0 0 7 18z"),
    EXPORT("M12 3v12M8 7l4-4 4 4M5 15v4a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-4"),
    COPY(
        "M10 8h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-9a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2zM5 16a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2",
    ),
    TRASH("M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"),
    INFO(circle(12f, 12f, 9f) + "M12 11v6M12 7.5v0.01"),
    FORWARD("M9 5l7 7-7 7", mirrored = true),
    UP("M6 15l6-6 6 6"),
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

    /** Holidays, on the calendar, and the switch that shows them there; Yom Kippur's open book is [GLOSSARY]. */
    MATZAH(circle(12f, 12f, 9.5f) + "M8.5 8h2M13.5 8h2M6.5 12h2M11 12h2M15.5 12h2M8.5 16h2M13.5 16h2"),
    SHOFAR(
        "M2.5 6.5C4 14 10 19.5 17 19.5h1c1.5-3 2.5-6.5 2.5-11c-3.5 2-8 1.5-11-1.5L6 4.5z" +
            "M20.5 8.5c1.5 3.5 0 9-2.5 11",
    ),
    SUKKAH("M4.5 10v11h15V10M1.5 10h21M5 10L3 4.5M9 10L8 3.5M15 10l1-6.5M19 10l2-5.5M12 10V3M10 21v-6h4v6"),
    TORAH("M6 2v20M18 2v20M6 5.5h12v13H6M10 10h4M10 14h4"),
    LUCHOS(
        "M3.5 21V8a4.25 4.25 0 0 1 8.5 0a4.25 4.25 0 0 1 8.5 0v13zM12 8v13M6.5 11h2.5M6.5 15h2.5M15 11h2.5M15 15h2.5",
    ),
    MENORAH(
        "M12 9v12M8 21h8M4 9v2.5a4 4 0 0 0 4 4h8a4 4 0 0 0 4-4V9M8 9v2a4 4 0 0 0 8 0V9" +
            "M4 4.5v1M8 4.5v1M12 3.5v2M16 4.5v1M20 4.5v1",
    ),
    HAMANTASCH("M12 3L22 20H2zM12 11.5l3 5H9z"),
    CANDLES(
        "M7.5 11v7M16.5 11v7M4.5 21h6M13.5 21h6M7.5 18v3M16.5 18v3M7.5 3c1.8 2 1.8 4.5 0 4.5s-1.8-2.5 0-4.5z" +
            "M16.5 3c1.8 2 1.8 4.5 0 4.5s-1.8-2.5 0-4.5z",
    ),

    /** Beside a time on the calendar: candle lighting, and the stars that end Shabbos or Yom Tov. */
    CANDLE("M12 11v11M8 22h8M12 2c3 3 3 6.5 0 6.5S9 5 12 2z"),
    STARS(
        "M12 3l1.5 3.5L17 8l-3.5 1.5L12 13l-1.5-3.5L7 8l3.5-1.5zM5.5 14l1 2.5L9 17.5l-2.5 1-1 2.5-1-2.5L2 17.5l2.5-1z" +
            "M18.5 14l1 2.5 2.5 1-2.5 1-1 2.5-1-2.5-2.5-1 2.5-1z",
    ),

    /** The parts of a day, on the tiles of its zmanim: [SUNSET] and [STARS] are its end. */
    DAWN("M3 18h18M9 18a3 3 0 0 1 6 0M6 5v4M4 7h4M17 6v0.01M12 11v1"),
    EYE("M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6z" + circle(12f, 12f, 2.5f)),
    SUNRISE("M3 18h18M7 18a5 5 0 0 1 10 0M12 3v6M9.5 5.5L12 3l2.5 2.5"),
    SCROLL(
        "M7 4h10a2 2 0 0 1 2 2v10M7 4a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-2H9v2a2 2 0 0 1-2 2M9 9h6M9 12h6",
    ),
    NOON(
        circle(12f, 12f, 4f) +
            "M12 2.5V5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8",
    ),

    /** The sun on its way down, lower in each. */
    AFTERNOON("M3 19a9 9 0 0 1 10.6-8.9M20.4 15.6a9 9 0 0 1 .6 3.4" + circle(17f, 12.2f, 2.5f)),
    LATE_AFTERNOON("M3 19a9 9 0 0 1 14.6-7M20.9 17.6v1.4" + circle(19.4f, 14.4f, 2.5f)),
    EVENING("M3 19a9 9 0 0 1 16.5-5" + circle(20.4f, 17f, 2.5f)),
    MOON("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"),

    /** Beside the time of a day that comes after today. */
    COMING_DAY(CALENDAR_LEAF + "M9 15.5h6M12.5 13l2.5 2.5-2.5 2.5", mirrored = true),

    /** Something kept in its place, where [PIN] is a place on the map. */
    TACK("M9 4h6l-1 6 3 3H7l3-3-1-6zM12 13v7"),
    ADD("M12 5v14M5 12h14"),
    LIGHT("M9 18h6M10 21h4M9 16c0-1 0-1.6-.6-2.1a6 6 0 1 1 7.2 0c-.6.5-.6 1.1-.6 2.1z"),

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
            .Builder(name.lowercase(), GRID.dp, GRID.dp, GRID, GRID, autoMirror = mirrored)
            .addPath(
                PathParser().parsePathString(path).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = WEIGHT,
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

/** [icon] in [ink] over all of this drawing, for a picture no screen shows; a mirrored one is flipped if it [isRtl]. */
fun DrawScope.drawLineIcon(
    icon: LineIcon,
    ink: Color,
    isRtl: Boolean,
) = scale(if (icon.mirrored && isRtl) -1f else 1f, 1f) {
    scale(size.width / GRID, size.height / GRID, Offset.Zero) {
        val stroke = Stroke(WEIGHT, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(PathParser().parsePathString(icon.path).toPath(), ink, style = stroke)
    }
}

private const val GRID = 24f
private const val WEIGHT = 1.8f

/** A circle as path commands, for icons drawn on the same stroke as the rest. */
private fun circle(
    cx: Float,
    cy: Float,
    r: Float,
): String = "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

/** A leaf of a calendar. */
private const val CALENDAR_LEAF =
    "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4"
