package app.fortyseah.luach.ui.theme

import app.fortyseah.design.model.Palette

/** This app's own colors, blue on white and on a night sky, light and dark. */
internal fun luachPalette(dark: Boolean): Palette = if (dark) DARK else LIGHT

private val LIGHT =
    Palette(
        background = 0xEEF2F8,
        surface = 0xFFFFFF,
        surfaceMuted = 0xE2E9F3,
        border = 0xD8E0EC,
        text = 0x0D1B2E,
        textMuted = 0x46566E,
        textDisabled = 0x76849A,
        accent = 0x1D4ED8,
        onAccent = 0xFFFFFF,
        accentText = 0x1D4ED8,
        warning = 0x9A5B00,
        caution = 0xFFF1DC,
        cautionLine = 0xF2C58C,
        onCaution = 0x7A2E00,
        picture = 0xE7EEFD,
        onPicture = 0x1D4ED8,
        problem = 0xC62828,
        tintedShadows = true,
        sheen = 0.16f,
    )

private val DARK =
    Palette(
        background = 0x070D1C,
        surface = 0x111B33,
        surfaceMuted = 0x1B2745,
        border = 0x24304D,
        text = 0xEAF0FB,
        textMuted = 0xA8B6D1,
        textDisabled = 0x75829D,
        accent = 0x8AB4FF,
        onAccent = 0x070D1C,
        accentText = 0x8AB4FF,
        warning = 0xF2B84B,
        caution = 0x3A2508,
        cautionLine = 0x7A5524,
        onCaution = 0xFFD9A8,
        picture = 0x1A2850,
        onPicture = 0x8AB4FF,
        problem = 0xFF6B60,
        tintedShadows = false,
        sheen = 0f,
    )
