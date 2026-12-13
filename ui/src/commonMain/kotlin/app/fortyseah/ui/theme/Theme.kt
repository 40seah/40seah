package app.fortyseah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import app.fortyseah.ui.model.Palette

/** The palette in use, light or dark. */
val LocalPalette = staticCompositionLocalOf { Palette.LIGHT }

/** An 0xRRGGBB palette value as an opaque Compose color. */
fun color(rgb: Int): Color = Color(0xFF000000.toInt() or rgb)

/**
 * The app's theme: one typeface (the phone's own sans-serif, which covers Latin and Hebrew script alike), the
 * spec's colors in light and dark, and Material components colored to match.
 */
@Composable
fun FortySeahTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val p = if (dark) Palette.DARK else Palette.LIGHT
    val scheme =
        (if (dark) darkColorScheme() else lightColorScheme()).copy(
            primary = color(p.mikvah),
            onPrimary = color(p.onMikvah),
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
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/**
 * Draws [content] with the phone's font-size setting slowed and held: text grows past its normal size at [growth]
 * times the rate the setting asks for (a smaller setting is followed as it is), and never past [max] times the normal size. A cap is for the few layouts
 * whose width is fixed, such as seven calendar columns, where larger text would be cut off; a slower growth keeps
 * secondary text, such as a row's value, smaller than the text it goes with. Other text follows the setting all
 * the way.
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
    if (scale == density.fontScale) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, scale), content = content)
    }
}

private val family = FontFamily.Default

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
 * Six sizes for reading: 12, 14, 16, 18, 20 and 24. Nothing on screen is smaller than 12, the least that stays
 * above the size where reading slows down at a phone's distance (ADR 0018). One more, 32, is for the status word
 * on the Today screen alone, the one thing meant to be read at a glance (ADR 0020). Screens take a style from here
 * and never set a size of their own.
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
