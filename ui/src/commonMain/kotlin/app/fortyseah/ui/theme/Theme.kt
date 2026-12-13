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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
        if (dark) {
            darkColorScheme(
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
        } else {
            lightColorScheme(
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
        }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

private val family = FontFamily.Default

private fun style(
    size: Int,
    weight: FontWeight,
    line: Int,
) = TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp)

/** Sizes from the mockup: 13 for hints, 15 for the date line, 17 for status, 19 for the button's label. */
private val typography =
    Typography(
        headlineSmall = style(20, FontWeight.SemiBold, 26),
        titleLarge = style(19, FontWeight.Medium, 24),
        titleMedium = style(17, FontWeight.Medium, 22),
        titleSmall = style(16, FontWeight.SemiBold, 21),
        bodyLarge = style(16, FontWeight.Normal, 22),
        bodyMedium = style(15, FontWeight.Medium, 20),
        bodySmall = style(14, FontWeight.Normal, 19),
        labelLarge = style(15, FontWeight.Medium, 20),
        labelMedium = style(13, FontWeight.Medium, 18),
        labelSmall = style(11, FontWeight.Medium, 14),
    )
