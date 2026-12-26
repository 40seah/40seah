package app.fortyseah.ui.model

import androidx.compose.ui.graphics.luminance
import app.fortyseah.design.theme.color
import kotlin.test.assertTrue

/** WCAG relative luminance of a color, alpha left out: Compose's own. */
internal fun luminance(rgb: Int) = color(rgb and 0xFFFFFF).luminance()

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
