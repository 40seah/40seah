package app.fortyseah.luach.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.fortyseah.design.theme.color
import app.fortyseah.zmanim.Sky

/** What is written on a sky, and on a chip on it: each a whole color, as Android takes them. */
data class SkyInk(
    val text: Int,
    /** Of what has passed. */
    val muted: Int,
    val chip: Int,
    val onChip: Int,
)

/** The banner's colors at one part of the day, the same on a light phone and a dark one. */
internal class SkyColors(
    val top: Int,
    val foot: Int,
    /** Its text and lines, those of what has passed, and those of a zman that is over by his shita alone. */
    val ink: Int,
    val muted: Int,
    val caution: Int,
) {
    /** The ground of a chip of [ink] on it. */
    val chip: Int = if (ink == PAPER) NIGHT_INK else PAPER

    val ground: List<Color> get() = listOf(color(top), color(foot))

    /** The inks of what is told on it, or of a zman that [isOver] by his shita alone. */
    fun inks(isOver: Boolean = false): SkyInk =
        if (isOver) skyInk(caution, CAUTION_CHIP, ON_CAUTION_CHIP) else skyInk(ink, chip, ink)

    private fun skyInk(
        text: Int,
        chip: Int,
        onChip: Int,
    ) = SkyInk(color(text).toArgb(), color(muted).toArgb(), color(chip).toArgb(), color(onChip).toArgb())
}

private const val PAPER = 0xFFFFFF
private const val NIGHT_INK = 0x0D1B2E
private const val NIGHT_MUTED = 0xD5DAE6
private const val DAY_MUTED = 0x24344A
private const val DAY_CAUTION = 0x4A1B00

private fun light(
    top: Int,
    foot: Int,
) = SkyColors(top, foot, NIGHT_INK, DAY_MUTED, DAY_CAUTION)

private fun dark(
    top: Int,
    foot: Int,
) = SkyColors(top, foot, PAPER, NIGHT_MUTED, luachPalette(dark = true).onCaution)

internal val SKY: Map<Sky, SkyColors> =
    mapOf(
        Sky.NIGHT to dark(0x0B1436, 0x1C2E6B),
        Sky.DAWN to dark(0x27356F, 0x645490),
        Sky.SUNRISE to light(0x7FA8E6, 0xF6C9A8),
        Sky.DAY to light(0x8FC2F3, 0xDFEEFC),
        Sky.SUNSET to light(0x7C9BDD, 0xF4B77E),
        Sky.DUSK to dark(0x3A4A8C, 0x924A36),
    )

/** What is in the sky, and a flame: they shine alike by day and by night. */
internal object SkyLight {
    const val SUN = 0xF7A823
    const val FLAME = 0xFFF6D6
    const val MOON = 0xFFF6D6
    const val MOON_SHADE = 0x0A1230
    const val STAR = 0xFFFFFF
}

/** The chip of a zman that is over by his shita alone, on any sky. */
internal const val CAUTION_CHIP = 0xB45309
internal const val ON_CAUTION_CHIP = 0xFFFFFF
