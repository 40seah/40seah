package app.fortyseah.engine.rules

import app.fortyseah.engine.time.Onah
import kotlin.time.Instant

/** The kinds of vest kavua the engine looks for (Shulchan Aruch YD 189). */
enum class KavuaKind(
    val key: String,
    /** Counted as an interval from the last period, rather than as dates on the calendar. */
    val byInterval: Boolean = false,
    /**
     * A fixed interval or day of the month: set by itself under [KavuaActivation.AUTOMATIC_SIMPLE], and brought back
     * after one period on it ([VestosRules.kavuaReturnsAfterOne]).
     */
    val simple: Boolean = false,
) {
    /** The same interval between periods (189:2). */
    HAFLAGAH("haflagah", byInterval = true, simple = true),

    /** The same day of the Hebrew month, month after month. */
    YOM_HACHODESH("hachodesh", simple = true),

    /** The same day of the week, a fixed number of weeks apart (189:6). */
    DAY_OF_WEEK("weekday"),

    /** The same day of the month every second month (sirug, 189:12). */
    SIRUG("sirug"),

    /** Intervals that grow or shrink by a fixed step (dilug, 189:5 and 7 to 11). */
    DILUG_HAFLAGAH("dilug-haflagah", byInterval = true),

    /** A day of the month that moves by a fixed step each month (dilug, 189:7). */
    DILUG_YOM_HACHODESH("dilug-hachodesh"),
}

/**
 * A pattern in the sightings that looks like a veses kavua. Whether it is one is for the user and her rav: the
 * engine suggests it, and keeps it only once accepted (or, for the simple kinds under
 * [KavuaActivation.AUTOMATIC_SIMPLE], by itself unless ignored).
 */
data class KavuaPattern(
    val kind: KavuaKind,
    val onah: Onah,
    /**
     * The interval of the first match ([KavuaKind.HAFLAGAH], [KavuaKind.DILUG_HAFLAGAH]: days, or onahs when
     * [inOnahs]); the weeks apart ([KavuaKind.DAY_OF_WEEK]); or the day of the month of the first match.
     */
    val value: Int,
    /** For dilug, the step each time; for sirug, the months apart; otherwise 0. */
    val step: Int,
    /** Intervals counted in onahs from the hefsek ([HaflagahCount.ONAHS_HEFSEK_TO_ONSET]). */
    val inOnahs: Boolean,
    /** The sightings that set it, oldest first. The first one never changes, so [key] stays the same. */
    val sightingIds: List<String>,
) {
    /** Names this pattern in a stored [KavuaDecision]. Never changes meaning once released. */
    val key: String
        get() =
            listOf(
                kind.key,
                "$value",
                "$step",
                onah.name.lowercase(),
                if (inOnahs) "onahs" else "days",
                sightingIds.first(),
            ).joinToString(":")
}

/** The user's answer to a suggested pattern. */
enum class KavuaChoice {
    ACCEPTED,
    IGNORED,
}

/**
 * The user's decision on one pattern, stored with the settings so it backs up and syncs. [cancelsOnahBeinonis]
 * null takes the starting value from [VestosRules.onahBeinonisWithKavua].
 */
data class KavuaDecision(
    val key: String,
    val choice: KavuaChoice,
    val cancelsOnahBeinonis: Boolean? = null,
)

/** A veses kavua in effect, or one that was and has been uprooted. */
data class Kavua(
    val pattern: KavuaPattern,
    /** Set by itself, with no decision from the user. */
    val automatic: Boolean,
    /** While it is in effect, onah beinonis is not kept. */
    val cancelsOnahBeinonis: Boolean,
    /** The sighting that completed the pattern. */
    val setAt: Instant,
    /**
     * When it was set aside, having passed enough times with no sighting; null while in effect. It can be later than
     * the last entry: the onah that would be its last miss, if no period is entered.
     */
    val uprootedFrom: Instant?,
) {
    /** Whether it no longer applies at [now]. */
    fun uprootedBy(now: Instant): Boolean = uprootedFrom.let { it != null && it <= now }
}
