package app.fortyseah.luach.ui.theme

import app.fortyseah.design.parts.TileColors
import app.fortyseah.zmanim.Sky

/** The banner's colors at one part of the day, the same on a light phone and a dark one. */
internal class SkyColors(
    val top: Int,
    val foot: Int,
    /** Its text and lines, and those of a zman that is over by his shita alone. */
    val ink: Int,
    val caution: Int,
) {
    /** The ground of a chip of [ink] on it. */
    val chip: Int = if (ink == PAPER) NIGHT_INK else PAPER
}

private const val PAPER = 0xFFFFFF
private const val NIGHT_INK = 0x0D1B2E
private const val DAY_CAUTION = 0x4A1B00
private const val NIGHT_CAUTION = 0xFFD9A8

private fun light(
    top: Int,
    foot: Int,
) = SkyColors(top, foot, NIGHT_INK, DAY_CAUTION)

private fun dark(
    top: Int,
    foot: Int,
) = SkyColors(top, foot, PAPER, NIGHT_CAUTION)

internal val SKY: Map<Sky, SkyColors> =
    mapOf(
        Sky.NIGHT to dark(0x0B1436, 0x1C2E6B),
        Sky.DAWN to dark(0x27356F, 0x6B5B95),
        Sky.SUNRISE to light(0x7FA8E6, 0xF6C9A8),
        Sky.DAY to light(0x8FC2F3, 0xDFEEFC),
        Sky.SUNSET to light(0x7C9BDD, 0xF4B77E),
        Sky.DUSK to dark(0x3A4A8C, 0xA3573F),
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

/** Such a zman's tile. */
internal fun cautionTile(dark: Boolean): TileColors =
    if (dark) TileColors(0x3A2508, 0x7A5524, 0xFFD9A8) else TileColors(0xFFF1DC, 0xF2C58C, 0x7A2E00)
