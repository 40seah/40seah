package app.fortyseah.ui.model

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.parts.softTintColors
import app.fortyseah.ui.theme.color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every text the app draws meets WCAG AA (4.5:1) on its background, in both themes. */
class ContrastTest {
    /** WCAG relative luminance of a palette value: Compose's own. */
    private fun luminance(rgb: Int) = color(rgb).luminance()

    private fun assertContrast(
        name: String,
        fg: Int,
        bg: Int,
        min: Double,
    ) {
        val (darker, lighter) = listOf(luminance(fg), luminance(bg)).sorted()
        val ratio = (lighter + 0.05) / (darker + 0.05)
        assertTrue(ratio >= min, "$name: ${(ratio * 100).toInt() / 100.0}:1 is below $min:1")
    }

    private fun check(
        theme: String,
        p: Palette,
    ) {
        assertContrast("$theme text", p.text, p.background, 4.5)
        assertContrast("$theme text on surface", p.text, p.surface, 4.5)
        assertContrast("$theme muted text", p.textMuted, p.background, 4.5)
        assertContrast("$theme muted text on surface", p.textMuted, p.surface, 4.5)
        assertContrast("$theme accent text", p.accentText, p.background, 4.5)
        assertContrast("$theme accent text on surface", p.accentText, p.surface, 4.5)
        (Action.entries.map { it.type } + EntryType.SHAILAH).forEach {
            assertContrast("$theme Submit text on $it", p.onFill(it), p.fill(it), 4.5)
        }
        Tint.entries.map { it.rgb(p) }.forEach {
            val tint = "tint #${it.toString(16)}"
            assertContrast("$theme day number on $tint", p.text, it, 4.5)
            // The small second date sits on the tints in the muted color.
            assertContrast("$theme muted text on $tint", p.textMuted, it, 4.5)
            assertContrast("$theme $tint against the page", it, p.background, StatusColors.TINT_CONTRAST)
            // The lit top of a stretch of days sits on the month sheet, and the day numbers can reach it.
            val top = softTintColors(color(it), p.sheen).first().toArgb()
            if (p.sheen >
                0f
            ) {
                assertContrast("$theme lit top of $tint on the sheet", top, p.surface, StatusColors.TINT_CONTRAST)
            }
            assertContrast("$theme day number on the lit top of $tint", p.text, top, 4.5)
            assertContrast("$theme muted text on the lit top of $tint", p.textMuted, top, 4.5)
        }
        // A control that is off still has to be found (WCAG 1.4.11 asks 3:1 of what is needed to see a control).
        assertContrast("$theme disabled text", p.textDisabled, p.background, 3.0)
        assertContrast("$theme disabled text on surface", p.textDisabled, p.surface, 3.0)
        assertContrast("$theme Undo bar", p.onSnackbar, p.snackbar, 4.5)
        assertContrast("$theme Undo action", p.snackbarAction, p.snackbar, 4.5)
        // Ring segments carry meaning, so the filled color must stand apart from its track (WCAG 1.4.11).
        listOf(Tone.NIDDAH, Tone.SEVEN_DAYS, Tone.PERMITTED).forEach { tone ->
            val c = p.tone(tone)
            assertContrast("$theme $tone ring against its track", c.ring, c.track, 2.0)
        }
        Tone.entries.forEach { tone ->
            val c = p.tone(tone)
            assertContrast("$theme $tone status word", c.text, p.background, 4.5)
            // The word sits above the glow's faded edge; it must read on the glow at full strength too.
            c.glow?.let { assertContrast("$theme $tone status word on its glow", c.text, it, 3.0) }
            c.face?.let {
                assertContrast("$theme $tone round button label", it.label, it.fill, 4.5)
                assertContrast(
                    "$theme $tone round button against the page",
                    it.fill,
                    p.background,
                    StatusColors.TINT_CONTRAST,
                )
            }
        }
    }

    /** The app's mark on Welcome is a graphic, so 3:1 (WCAG 1.4.11); it is the same on both pages. */
    @Test
    fun theAppMarksRingStandsOutOnItsTile() =
        assertContrast("app icon's ring on its tile", Palette.MARK, Palette.MARK_BACKGROUND, 3.0)

    @Test
    fun lightThemeMeetsAa() = check("light", Palette.LIGHT)

    @Test
    fun darkThemeMeetsAa() = check("dark", Palette.DARK)

    @Test
    fun theThreeMainColorsDifferInLightness() {
        listOf(Palette.LIGHT, Palette.DARK).forEach { p ->
            val l = listOf(p.status.sighting, p.status.hefsek, p.status.mikvah).map(::luminance)
            assertTrue(l.zipWithNext().all { (a, b) -> abs(a - b) > 0.02 }, "lightness $l")
        }
    }
}
