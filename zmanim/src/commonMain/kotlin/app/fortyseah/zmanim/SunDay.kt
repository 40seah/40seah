package app.fortyseah.zmanim

/** What the sun does on a day at a place, and what the day goes by there (ADR 0127). */
enum class SunKind {
    /** It sets, and nightfall comes. */
    ORDINARY,

    /** It sets, but never goes down as far as a nightfall or havdalah in degrees, which is then at midnight. */
    NEVER_DARK,

    /** Its sunset is the Ben Ish Chai's, when it is due west, and nightfall is at midnight. */
    NEVER_SETS,

    /** It stays below the horizon, but there is light. Nightfall is by degrees alone. */
    NEVER_RISES,

    /** It is past nightfall all day, and no time is given: no accepted opinion was found for such a day. */
    ALWAYS_DARK,
}

/** A day by its [kind], with the [times] to go by there, null where there is none. */
data class SunDay(
    val kind: SunKind,
    val times: DayZmanim,
    /** The [times] the sun does not reach that day, with another in their place if any: chatzos halaylah for tzeis. */
    private val unreached: Set<Zman> = emptySet(),
) {
    /** Whether the time of [zman] is found by its measure, and not another's in its place. */
    fun reaches(zman: Zman): Boolean = zman !in unreached

    /** Whether a list of the day has a time for [zman]: where the sun never sets, only for Shabbos's own two. */
    fun gives(zman: Zman): Boolean = kind != SunKind.NEVER_SETS || zman == Zman.CANDLE_LIGHTING || zman == Zman.HAVDALAH

    /** The same of the luach's times: in a day that stays dark, only for chatzos and chatzos halaylah. */
    internal fun gives(zman: LuachZman): Boolean =
        kind != SunKind.ALWAYS_DARK || zman == LuachZman.MIDDAY || zman == LuachZman.MIDNIGHT
}
