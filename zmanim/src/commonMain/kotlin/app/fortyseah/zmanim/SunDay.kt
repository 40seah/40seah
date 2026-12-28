package app.fortyseah.zmanim

/** What the sun does on a day at a place, and what the day goes by there (ADR 0127). */
enum class SunKind {
    /** It sets, and nightfall comes. */
    ORDINARY,

    /** It sets, but never goes down as far as a nightfall in degrees, which is at midnight instead. */
    NEVER_DARK,

    /** Its sunset is the Ben Ish Chai's, when it is due west, and nightfall is at midnight. */
    NEVER_SETS,

    /** It stays below the horizon, but there is light. Nightfall is by degrees alone. */
    NEVER_RISES,

    /** It stays so low that it is past nightfall all day. No accepted opinion was found for such a day. */
    ALWAYS_DARK,
}

/** A day by its [kind], with the [times] to go by there, null where there is none. */
data class SunDay(
    val kind: SunKind,
    val times: DayZmanim,
)
