package app.fortyseah.design.model

/** The colors every screen is built from: 40seah's, light and dark, unless an app's theme has its own ([of]). */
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
    /** The theme's main color, which Material's own controls take, and the text on it. */
    val accent: Int,
    val onAccent: Int,
    /** The accent as text on the page or a card, such as an offer's action: lighter on the dark page, so it reads. */
    val accentText: Int,
    /** The triangle beside the title of a window she has to act on. */
    val warning: Int,
    /** The ground of a card with something to act on, its outline and its text. */
    val caution: Int,
    val cautionLine: Int,
    val onCaution: Int,
    /** A step's picture and the parts of its bar still to come, and what is drawn on it and the parts done. */
    val picture: Int,
    val onPicture: Int,
    /** The dot on an icon when something is wrong, such as a phone that does not sync. */
    val problem: Int,
    /** Whether a shadow takes the color of what casts it; on the dark page color would glow, so it stays black. */
    val tintedShadows: Boolean,
    /** How much lighter a calendar tint is at its top. None on the dark page, where it would dim the muted dates. */
    val sheen: Float,
) {
    /** The color of the shadow under [fill]. */
    fun shadowUnder(fill: Int): Int = if (tintedShadows) fill else BLACK

    companion object {
        /** 40seah's. */
        fun of(dark: Boolean): Palette = if (dark) DARK else LIGHT

        /**
         * The app icon's ring and its tile, the same on both pages, as in androidApp's res/values/colors.xml and
         * res/drawable/ic_launcher_foreground.xml; `LauncherIconTest` keeps them in step.
         */
        const val MARK = 0x6E6A86
        const val MARK_BACKGROUND = 0xF7F4F1

        val LIGHT =
            Palette(
                background = 0xF7F5F2,
                surface = 0xFFFFFF,
                surfaceMuted = 0xECE9E4,
                border = 0xE2DED8,
                text = 0x1F1D24,
                textMuted = 0x55525C,
                textDisabled = 0x85818B,
                accent = 0x2F6FB3,
                onAccent = 0xFFFFFF,
                accentText = 0x2F6FB3,
                warning = 0x9A5B00,
                caution = 0xFFF1DC,
                cautionLine = 0xF2C58C,
                onCaution = 0x7A2E00,
                picture = 0xE5E2EC,
                onPicture = MARK,
                problem = 0xC62828,
                tintedShadows = true,
                sheen = 0.16f,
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
                accent = 0x2B629E,
                onAccent = 0xFFFFFF,
                accentText = 0x6AA3E4,
                warning = 0xF2B84B,
                caution = 0x3A2508,
                cautionLine = 0x7A5524,
                onCaution = 0xFFD9A8,
                picture = 0x2F2C3A,
                onPicture = 0xA9A4C2,
                problem = 0xFF6B60,
                tintedShadows = false,
                sheen = 0f,
            )
    }
}

private const val BLACK = 0x000000
