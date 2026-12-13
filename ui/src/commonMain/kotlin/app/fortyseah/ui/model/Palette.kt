package app.fortyseah.ui.model

import app.fortyseah.engine.rules.EntryType
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * The app's colors as 0xRRGGBB values, light and dark (spec, "Color scheme"). Each entry color hints at its
 * meaning, and the three main ones differ in lightness as well as hue. Dark mode keeps the hues at lower
 * lightness. [ContrastTest] checks every text pair against WCAG AA.
 */
data class Palette(
    val background: Int,
    val surface: Int,
    val surfaceMuted: Int,
    val border: Int,
    val text: Int,
    /** Secondary text. Dark enough to read on the page and on every calendar tint. */
    val textMuted: Int,
    /** Text of a control that cannot be used now. A color of its own, never [textMuted] made see-through. */
    val textDisabled: Int,
    /** Filled button colors, by entry type. */
    val sighting: Int,
    val hefsek: Int,
    val mikvah: Int,
    val shailah: Int,
    /** Text on each fill: white, except dark brown on amber, which white would not pass. */
    val onSighting: Int,
    val onHefsek: Int,
    val onMikvah: Int,
    val onShailah: Int,
    /** Ring segments and their light tracks. */
    val niddahRing: Int,
    val niddahTrack: Int,
    val sevenDaysRing: Int,
    val sevenDaysTrack: Int,
    val onahRing: Int,
    val permittedRing: Int,
    val permittedTrack: Int,
    /** The status word on the Today screen, one color per tone, each readable on the page. */
    val niddahText: Int,
    val sevenDaysText: Int,
    val onahText: Int,
    val permittedText: Int,
    /**
     * Calendar tints: light shades of the entry color that began each stretch, and violet-gray for an onah. Each
     * stands off the page by at least [TINT_CONTRAST].
     */
    val niddahTint: Int,
    val sevenDaysTint: Int,
    val onahTint: Int,
    /** The Undo bar. */
    val snackbar: Int,
    val onSnackbar: Int,
    val snackbarAction: Int,
) {
    fun fill(action: Action): Int =
        when (action) {
            Action.SIGHTING -> sighting
            Action.HEFSEK -> hefsek
            Action.MIKVAH -> mikvah
            Action.SHAILAH -> shailah
        }

    fun onFill(action: Action): Int =
        when (action) {
            Action.SIGHTING -> onSighting
            Action.HEFSEK -> onHefsek
            Action.MIKVAH -> onMikvah
            Action.SHAILAH -> onShailah
        }

    /** The fill for an entry type: the main types' own colors, a quiet gray for the rest (bedikah, birth…). */
    fun fill(type: EntryType): Int = actionFor(type)?.let { fill(it) } ?: textMuted

    /** Text on [fill] for an entry type: white on the quiet gray. */
    fun onFill(type: EntryType): Int = actionFor(type)?.let { onFill(it) } ?: WHITE

    private fun actionFor(type: EntryType): Action? = Action.entries.firstOrNull { it.type == type }

    /** Every color that shows [tone]: the ring, its track, the status word and any glow behind the button. */
    fun tone(tone: Tone): ToneColors =
        when (tone) {
            Tone.NIDDAH -> ToneColors(niddahRing, niddahTrack, niddahText, glow = niddahTint)
            Tone.SEVEN_DAYS -> ToneColors(sevenDaysRing, sevenDaysTrack, sevenDaysText, glow = sevenDaysTint)
            Tone.ONAH -> ToneColors(onahRing, onahRing, onahText, glow = onahTint)
            Tone.PERMITTED -> ToneColors(permittedRing, permittedTrack, permittedText, glow = null)
        }

    /** The calendar's three tints. */
    val tints: List<Int> get() = listOf(niddahTint, sevenDaysTint, onahTint)

    companion object {
        /** The least contrast between a calendar tint and the page, so a tint shows in daylight. */
        const val TINT_CONTRAST = 1.3

        val LIGHT =
            Palette(
                background = 0xF7F5F2,
                surface = 0xFFFFFF,
                surfaceMuted = 0xECE9E4,
                border = 0xE2DED8,
                text = 0x1F1D24,
                textMuted = 0x55525C,
                textDisabled = 0x85818B,
                sighting = 0xB23A48,
                hefsek = 0xC98A1B,
                mikvah = 0x2F6FB3,
                shailah = 0x5B6675,
                onSighting = 0xFFFFFF,
                onHefsek = 0x2B1D05,
                onMikvah = 0xFFFFFF,
                onShailah = 0xFFFFFF,
                niddahRing = 0xB23A48,
                niddahTrack = 0xEBC4C9,
                sevenDaysRing = 0xC98A1B,
                sevenDaysTrack = 0xEEDDB8,
                onahRing = 0x9A94B0,
                permittedRing = 0x3E8E6A,
                permittedTrack = 0xCFE5DA,
                niddahText = 0xA8323F,
                sevenDaysText = 0x8F5E0A,
                onahText = 0x5F5880,
                permittedText = 0x2C7353,
                niddahTint = 0xEBC4C9,
                sevenDaysTint = 0xF0D699,
                onahTint = 0xDAD5E8,
                snackbar = 0x1F1D24,
                onSnackbar = 0xFFFFFF,
                snackbarAction = 0x9FD6D6,
            )

        val DARK =
            Palette(
                background = 0x141317,
                surface = 0x1E1C22,
                surfaceMuted = 0x2A2830,
                border = 0x34313A,
                text = 0xECE9F0,
                textMuted = 0xA7A3AE,
                textDisabled = 0x77737F,
                sighting = 0x9E3542,
                hefsek = 0xB07A18,
                mikvah = 0x2B629E,
                shailah = 0x515B68,
                onSighting = 0xFFFFFF,
                onHefsek = 0x1F1503,
                onMikvah = 0xFFFFFF,
                onShailah = 0xFFFFFF,
                niddahRing = 0xC24F5D,
                niddahTrack = 0x4A2A30,
                sevenDaysRing = 0xC99433,
                sevenDaysTrack = 0x4A3C20,
                onahRing = 0x8C86A3,
                permittedRing = 0x4FA07B,
                permittedTrack = 0x223A30,
                niddahText = 0xE6808C,
                sevenDaysText = 0xE2B354,
                onahText = 0xB4AECB,
                permittedText = 0x6CC79A,
                niddahTint = 0x4A2A31,
                sevenDaysTint = 0x40341E,
                onahTint = 0x302D3B,
                snackbar = 0xECE9F0,
                onSnackbar = 0x1F1D24,
                snackbarAction = 0x1F6F6F,
            )

        /** WCAG relative luminance of an 0xRRGGBB color. */
        fun luminance(rgb: Int): Double {
            fun channel(c: Int): Double {
                val s = c / 255.0
                return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(rgb shr 16 and 0xFF) + 0.7152 * channel(rgb shr 8 and 0xFF) +
                0.0722 * channel(rgb and 0xFF)
        }

        /** WCAG contrast ratio between two colors, 1 to 21. */
        fun contrast(
            a: Int,
            b: Int,
        ): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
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
)

private const val WHITE = 0xFFFFFF
