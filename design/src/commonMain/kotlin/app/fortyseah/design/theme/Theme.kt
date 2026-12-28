package app.fortyseah.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.fortyseah.design.model.Palette

/** The palette in use, light or dark. */
val LocalPalette = staticCompositionLocalOf { Palette.LIGHT }

/** An 0xRRGGBB palette value as an opaque Compose color. */
fun color(rgb: Int): Color = Color(0xFF000000.toInt() or rgb)

/**
 * An app's theme: one typeface (the phone's own sans-serif, which covers Latin and Hebrew script alike), its own colors
 * in light and dark ([palette]), Material components colored to match, and Material's springy motion (ADR 0037).
 */
@Composable
fun FortySeahTheme(
    dark: Boolean = isSystemInDarkTheme(),
    palette: (dark: Boolean) -> Palette = Palette::of,
    content: @Composable () -> Unit,
) {
    val p = palette(dark)
    val scheme =
        (if (dark) darkColorScheme() else lightColorScheme()).copy(
            primary = color(p.accent),
            onPrimary = color(p.onAccent),
            secondary = color(p.text),
            background = color(p.background),
            onBackground = color(p.text),
            surface = color(p.background),
            onSurface = color(p.text),
            surfaceVariant = color(p.surfaceMuted),
            onSurfaceVariant = color(p.textMuted),
            surfaceContainer = color(p.surface),
            surfaceContainerHigh = color(p.surface),
            surfaceContainerHighest = color(p.surfaceMuted),
            outline = color(p.border),
            outlineVariant = color(p.border),
            secondaryContainer = color(p.surfaceMuted),
            onSecondaryContainer = color(p.text),
        )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            typography = typography,
            content = content,
        )
    }
}

/**
 * Text grows past normal at [growth] times the phone's setting, and never past [max] times normal: for fixed-width
 * layouts such as the calendar's seven columns, headings in a short window, and secondary text that must stay smaller.
 */
@Composable
fun CapFontScale(
    max: Float,
    growth: Float = 1f,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val asked = density.fontScale
    val scale = minOf(if (asked > 1f) 1f + (asked - 1f) * growth else asked, max)
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale), content = content)
}

/**
 * The largest a word that shares a phone's width grows with its font size: a tab's name, the most four fit across a
 * phone in each language, Skip, beside the bar of steps, and the date picker's days.
 */
internal const val SHARED_ROW_FONT_SCALE = 1.3f

private val family = FontFamily.Default

/**
 * The one text larger than the theme's: the time on a banner. Not a style of the theme, whose larger ones Material's
 * own time picker takes.
 */
val BannerNumerals: TextStyle by lazy { style(54, FontWeight.SemiBold, 60) }

/** AM or PM beside a large time, as a share of its size, so that it shrinks with it. */
val SmallMark = SpanStyle(fontSize = 0.42.em)

/** What it steps down through before the theme's own sizes, where it does not fit. */
internal val numeralSizes: List<TextUnit> = listOf(54, 48, 42, 36).map { it.sp }

/** Digits of equal width, so times and dates line up in a column and a number does not shift as it changes. */
private const val EQUAL_WIDTH_DIGITS = "tnum"

private fun style(
    size: Int,
    weight: FontWeight,
    line: Int,
) = TextStyle(
    fontFamily = family,
    fontSize = size.sp,
    fontWeight = weight,
    lineHeight = line.sp,
    fontFeatureSettings = EQUAL_WIDTH_DIGITS,
)

/**
 * Nothing below 12 (ADR 0018); 32 is for Today's status word alone (ADR 0020). Screens never set a size of their
 * own.
 */
private val typography =
    Typography(
        displaySmall = style(32, FontWeight.SemiBold, 40),
        headlineMedium = style(24, FontWeight.SemiBold, 30),
        headlineSmall = style(20, FontWeight.SemiBold, 26),
        titleLarge = style(20, FontWeight.Medium, 26),
        titleMedium = style(18, FontWeight.Medium, 24),
        titleSmall = style(16, FontWeight.SemiBold, 22),
        bodyLarge = style(16, FontWeight.Normal, 22),
        bodyMedium = style(16, FontWeight.Medium, 22),
        bodySmall = style(14, FontWeight.Normal, 20),
        labelLarge = style(16, FontWeight.Medium, 22),
        labelMedium = style(14, FontWeight.Medium, 18),
        labelSmall = style(12, FontWeight.Medium, 16),
    )

/** Whether the screen is laid out right to left (Hebrew, Yiddish). */
@Composable
fun layoutIsRtl(): Boolean = LocalLayoutDirection.current == LayoutDirection.Rtl
