package app.fortyseah.ui.model

import app.fortyseah.design.model.Palette
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.EntryType

/**
 * 40seah's own colors, beside the shared [Palette]. Spec, "Color scheme": the three main colours differ in lightness
 * as well as hue. [ContrastTest] checks WCAG AA.
 */
data class StatusColors(
    /** Filled button colors, by entry type. The mikvah's blue is the palette's accent. */
    val sighting: Int,
    val hefsek: Int,
    val mikvah: Int,
    val shailah: Int,
    /** Text on each fill: white, except dark brown on amber, which white would not pass. */
    val onSighting: Int,
    val onHefsek: Int,
    val onMikvah: Int,
    val onShailah: Int,
    /** The round button's face while permitted, a pale wash of the sighting's, and its label, kept 4.5:1 when lit. */
    val quietSighting: Int,
    val onQuietSighting: Int,
    /** Ring segments and their light tracks. */
    val niddahRing: Int,
    val niddahTrack: Int,
    val sevenDaysRing: Int,
    val sevenDaysTrack: Int,
    val onahRing: Int,
    val permittedRing: Int,
    val permittedTrack: Int,
    /** A shailah that keeps her apart until its answer: a neutral slate, neither status's color. */
    val pendingRing: Int,
    /** The status word on the Today screen, one color per tone, each readable on the page. */
    val niddahText: Int,
    val sevenDaysText: Int,
    val onahText: Int,
    val permittedText: Int,
    val pendingText: Int,
    /**
     * Calendar tints: light shades of the entry color that began each stretch, and violet-gray for an onah. Each
     * stands off the page by at least [TINT_CONTRAST]; the wait for a hefsek by its outline, as its fill is paler.
     */
    val niddahTint: Int,
    val awaitingHefsekTint: Int,
    val awaitingHefsekOutline: Int,
    val sevenDaysTint: Int,
    val onahTint: Int,
) {
    companion object {
        /** The least contrast between a calendar tint and the page, so a tint shows in daylight. */
        const val TINT_CONTRAST = 1.3

        val LIGHT =
            StatusColors(
                sighting = 0xB23A48,
                hefsek = 0xC98A1B,
                mikvah = Palette.LIGHT.accent,
                shailah = 0x5B6675,
                onSighting = 0xFFFFFF,
                onHefsek = 0x2B1D05,
                onMikvah = Palette.LIGHT.onAccent,
                onShailah = 0xFFFFFF,
                quietSighting = 0xF0CED2,
                onQuietSighting = 0x8A2833,
                niddahRing = 0xB23A48,
                niddahTrack = 0xEBC4C9,
                sevenDaysRing = 0xC98A1B,
                sevenDaysTrack = 0xEEDDB8,
                onahRing = 0x9A94B0,
                permittedRing = 0x3E8E6A,
                permittedTrack = 0xCFE5DA,
                pendingRing = 0xA3ABB6,
                niddahText = 0xA8323F,
                sevenDaysText = 0x8F5E0A,
                onahText = 0x5F5880,
                permittedText = 0x2C7353,
                pendingText = 0x5B6675,
                niddahTint = 0xEBC4C9,
                awaitingHefsekTint = 0xFEF3F4,
                awaitingHefsekOutline = 0xE4B9BF,
                sevenDaysTint = 0xF0D699,
                onahTint = 0xDAD5E8,
            )

        val DARK =
            StatusColors(
                sighting = 0x9E3542,
                hefsek = 0xB07A18,
                mikvah = Palette.DARK.accent,
                shailah = 0x515B68,
                onSighting = 0xFFFFFF,
                onHefsek = 0x1F1503,
                onMikvah = Palette.DARK.onAccent,
                onShailah = 0xFFFFFF,
                quietSighting = 0x44262C,
                onQuietSighting = 0xF7C4CA,
                niddahRing = 0xC24F5D,
                niddahTrack = 0x4A2A30,
                sevenDaysRing = 0xC99433,
                sevenDaysTrack = 0x4A3C20,
                onahRing = 0x8C86A3,
                permittedRing = 0x4FA07B,
                permittedTrack = 0x223A30,
                pendingRing = 0x6B7582,
                niddahText = 0xE6808C,
                sevenDaysText = 0xE2B354,
                onahText = 0xB4AECB,
                permittedText = 0x6CC79A,
                pendingText = 0xA9B2BE,
                niddahTint = 0x4A2A31,
                awaitingHefsekTint = 0x2C2123,
                awaitingHefsekOutline = 0x5F3C43,
                sevenDaysTint = 0x40341E,
                onahTint = 0x302D3B,
            )
    }
}

/** 40seah's colors that go with a palette: the dark ones with the dark palette. */
val Palette.status: StatusColors get() = if (this == Palette.DARK) StatusColors.DARK else StatusColors.LIGHT

/** An entry type's fill and the text on it: the main types' own colors, white on a quiet gray for the rest. */
fun Palette.fillColors(type: EntryType): FillColors =
    with(status) {
        when (type) {
            EntryType.SIGHTING -> FillColors(sighting, onSighting)
            EntryType.HEFSEK -> FillColors(hefsek, onHefsek)
            EntryType.MIKVAH -> FillColors(mikvah, onMikvah)
            EntryType.SHAILAH -> FillColors(shailah, onShailah)
            else -> FillColors(textMuted, WHITE)
        }
    }

/** Every color that shows [tone]: the ring, its track, the status word and any glow behind the button. */
fun Palette.tone(tone: Tone): ToneColors =
    with(status) {
        when (tone) {
            Tone.NIDDAH -> {
                ToneColors(niddahRing, niddahTrack, niddahText, glow = niddahTint)
            }

            Tone.SEVEN_DAYS -> {
                ToneColors(sevenDaysRing, sevenDaysTrack, sevenDaysText, glow = sevenDaysTint)
            }

            Tone.ONAH -> {
                ToneColors(onahRing, onahRing, onahText, glow = onahTint)
            }

            Tone.PERMITTED -> {
                ToneColors(
                    permittedRing,
                    permittedTrack,
                    permittedText,
                    glow = null,
                    face = FillColors(quietSighting, onQuietSighting),
                )
            }

            Tone.SHAILAH_HELD -> {
                ToneColors(pendingRing, pendingRing, pendingText, glow = null)
            }
        }
    }

/** The colors of one [Tone], so a new tone is added in one place. */
data class ToneColors(
    val ring: Int,
    val track: Int,
    /** The status word. Meets 4.5:1 on the page ([ContrastTest]). */
    val text: Int,
    /**
     * The soft wash behind the round button: the same tint the day has on the calendar. Null when permitted: color
     * around the button means there is something to keep track of, and a plain screen means there is not.
     */
    val glow: Int?,
    /**
     * The round button's face and label in this tone, in place of the next entry's own [fillColors]; null keeps those.
     * Permitted's is quiet: the next entry is a sighting, but nothing is due.
     */
    val face: FillColors? = null,
)

/** A fill and the text on it, which must read at 4.5:1 there (`ContrastTest`). */
data class FillColors(
    val fill: Int,
    val onFill: Int,
)

private const val WHITE = 0xFFFFFF
