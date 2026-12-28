package app.fortyseah.screenkit

import androidx.compose.ui.graphics.luminance
import app.fortyseah.design.model.Palette
import app.fortyseah.design.theme.color
import kotlin.test.assertTrue

/** WCAG relative luminance of a color, alpha left out: Compose's own. */
fun luminance(rgb: Int) = color(rgb and 0xFFFFFF).luminance()

/** The WCAG contrast ratio of two colors. */
private fun contrast(
    fg: Int,
    bg: Int,
): Double {
    val (darker, lighter) = listOf(luminance(fg), luminance(bg)).sorted()
    return (lighter + 0.05) / (darker + 0.05)
}

/** Fails unless [fg] on [bg] reaches [min]:1, naming the pair as [name]. */
fun assertContrast(
    name: String,
    fg: Int,
    bg: Int,
    min: Double,
) {
    val ratio = contrast(fg, bg)
    assertTrue(ratio >= min, "$name: ${(ratio * 100).toInt() / 100.0}:1 is below $min:1")
}

/** Fails unless all that the shared pieces draw in an app's palette [p] meets WCAG AA, naming it as [theme]. */
fun assertReads(
    theme: String,
    p: Palette,
) {
    listOf("page" to p.background, "surface" to p.surface).forEach { (where, on) ->
        assertContrast("$theme text on the $where", p.text, on, 4.5)
        assertContrast("$theme muted text on the $where", p.textMuted, on, 4.5)
        assertContrast("$theme accent text on the $where", p.accentText, on, 4.5)
        // A control that is off still has to be found (WCAG 1.4.11 asks 3:1 of what is needed to see a control).
        assertContrast("$theme disabled text on the $where", p.textDisabled, on, 3.0)
    }
    assertContrast("$theme text on the accent", p.onAccent, p.accent, 4.5)
    // The triangle in a dialog, on the surface dialogs are drawn on (WCAG 1.4.11).
    assertContrast("$theme warning on surface", p.warning, p.surface, 3.0)
    assertContrast("$theme text on a caution", p.onCaution, p.caution, 4.5)
    // What a step's picture is drawn in, and the bar's parts done against those to come.
    assertContrast("$theme picture", p.onPicture, p.picture, 3.0)
    // The bar's outline, all that shows its empty parts on the page.
    assertContrast("$theme bar on the page", p.onPicture, p.background, 3.0)
    // The dot on an icon, a graphic too.
    assertContrast("$theme problem dot", p.problem, p.background, 3.0)
}
