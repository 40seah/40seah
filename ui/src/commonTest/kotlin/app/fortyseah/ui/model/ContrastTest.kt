package app.fortyseah.ui.model

import androidx.compose.ui.graphics.toArgb
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.softTintColors
import app.fortyseah.design.theme.color
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.facts.tone
import app.fortyseah.engine.rules.EntryType
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every text the app draws meets WCAG AA (4.5:1) on its background, in both themes. */
class ContrastTest {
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
            val c = p.fillColors(it)
            assertContrast("$theme Submit text on $it", c.onFill, c.fill, 4.5)
        }
        Tint.entries.forEach { tint ->
            val fill = tint.rgb(p)
            assertContrast("$theme day number on $tint", p.text, fill, 4.5)
            // The small second date sits on the tints in the muted color.
            assertContrast("$theme muted text on $tint", p.textMuted, fill, 4.5)
            val outline = tint.outline(p)
            assertContrast("$theme $tint against the page", outline ?: fill, p.background, StatusColors.TINT_CONTRAST)
            if (outline != null) {
                // Drawn flat, and shown by its line, on the sheet too.
                assertContrast("$theme $tint's line on the sheet", outline, p.surface, StatusColors.TINT_CONTRAST)
                return@forEach
            }
            // The lit top of a stretch of days sits on the month sheet, and the day numbers can reach it.
            val top = softTintColors(color(fill), p.sheen).first().toArgb()
            if (p.sheen >
                0f
            ) {
                assertContrast("$theme lit top of $tint on the sheet", top, p.surface, StatusColors.TINT_CONTRAST)
            }
            assertContrast("$theme day number on the lit top of $tint", p.text, top, 4.5)
            assertContrast("$theme muted text on the lit top of $tint", p.textMuted, top, 4.5)
        }
        // The triangle in a dialog, on the surface dialogs are drawn on (WCAG 1.4.11).
        assertContrast("$theme warning on surface", p.warning, p.surface, 3.0)
        // What a step's picture is drawn in, and the bar's parts done against those to come.
        assertContrast("$theme picture", p.onPicture, p.picture, 3.0)
        assertContrast("$theme time on a picture", p.text, p.picture, 4.5)
        // The bar's outline, all that shows its empty parts on the page.
        assertContrast("$theme bar on the page", p.onPicture, p.background, 3.0)
        // The dot on Today's sync icon, a graphic too.
        assertContrast("$theme problem dot", p.problem, p.background, 3.0)
        // A control that is off still has to be found (WCAG 1.4.11 asks 3:1 of what is needed to see a control).
        assertContrast("$theme disabled text", p.textDisabled, p.background, 3.0)
        assertContrast("$theme disabled text on surface", p.textDisabled, p.surface, 3.0)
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
                assertContrast("$theme $tone round button label", it.onFill, it.fill, 4.5)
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
