package app.fortyseah.engine.rules

import app.fortyseah.zmanim.Onah
import kotlin.time.Instant

/** The kinds of vest kavua the engine looks for (Shulchan Aruch YD 189). */
enum class KavuaKind(
    /** Counted as an interval from the last period, rather than as dates on the calendar. */
    val byInterval: Boolean = false,
    /**
     * A fixed interval or date: set whatever vest kavua its first period came on, and brought back by one period on it
     * (Code of Jewish Family Purity, p. 81).
     */
    val simple: Boolean = false,
    /** Each period a step on from the one before (dilug), so its days depend on its first. */
    val steps: Boolean = false,
    /** Kept only lechumra in every minhag that keeps it, with no question for her rav. */
    val lechumra: Boolean = false,
) {
    /** The same interval between periods (189:2). */
    HAFLAGAH(byInterval = true, simple = true),

    /** The same number of onahs from one period to the next, by day and by night in turn ([VestosRules.equalOnahs]). */
    EQUAL_ONAHS(byInterval = true, simple = true, lechumra = true),

    /** The same day of the Hebrew month, in each month that has it (ADR 0076). */
    YOM_HACHODESH(simple = true),

    /** Rosh Chodesh, on the 30th in one month and on the 1st in another ([VestosRules.roshChodeshVest]). */
    ROSH_CHODESH(simple = true),

    /** The same day of the week, a fixed number of weeks apart (189:6). */
    DAY_OF_WEEK,

    /** The same day of the month every second month, counting the months that have it (sirug, 189:12; ADR 0076). */
    SIRUG,

    /** Intervals that grow or shrink by a fixed step (dilug, 189:5 and 7 to 11). */
    DILUG_HAFLAGAH(byInterval = true, steps = true),

    /** A day of the month that moves by a fixed step each month (dilug, 189:7). */
    DILUG_YOM_HACHODESH(steps = true),
}

/** Periods that came by one rule enough times to be a vest kavua, which the app keeps by itself (ADR 0152). */
data class KavuaPattern(
    val kind: KavuaKind,
    /** Its onah, or of [KavuaKind.EQUAL_ONAHS] the one that set it. */
    val onah: Onah,
    /**
     * The first match's interval in days, or for [KavuaKind.EQUAL_ONAHS] in onahs; the weeks apart
     * ([KavuaKind.DAY_OF_WEEK]); its day of the month, for the rest; or 0 for [KavuaKind.ROSH_CHODESH].
     */
    val value: Int,
    /** For dilug, the step each time; for sirug, the months apart; otherwise 0. */
    val step: Int,
    /** The sightings that set it, oldest first. */
    val sightingIds: List<String>,
    /** An interval counted in onahs from the hefsek ([HaflagahCount.ONAHS_FROM_END_OF_FLOW]), not in days. */
    val inOnahs: Boolean,
    /**
     * The question for her rav by which it is kept only lechumra, if one is: its onahs are kept, it cancels no other
     * vest, and three misses uproot it (BB 10:9 n. יא).
     */
    val lechumraBy: RavQuestion? = null,
    /**
     * Kept so only lechumra as poskim differ, with nothing to ask: on whether its first period counts, until one more on it
     * sets it in full, or on whether a step goes on past the end of a month ([VestosRules.stepPastTheMonth]).
     */
    val fromDoubt: Boolean = false,
    /** Set by blood found on bedikahs, not by sightings (BB 10:7; TH 1, 8:37). */
    val fromFindings: Boolean = false,
    /** Its onahs are not kept, and ask only for a bedikah in them ([FindingsSetAVest.BEDIKAH_THAT_DAY]). */
    val bedikahAlone: Boolean = false,
) {
    val lechumra: Boolean get() = kind.lechumra || lechumraBy != null || fromDoubt
}

/** A vest kavua in effect, or one that was and has been uprooted. */
data class Kavua(
    val pattern: KavuaPattern,
    /** The sighting that completed the pattern. */
    val setAt: Instant,
    /**
     * When it was set aside: by passes with no sighting, by changes ([KavuaAfterChanges]), for another vest kavua, or as
     * a step came to its end; null while in effect. It can be after the last entry: the onah that would be its last miss.
     */
    val uprootedFrom: Instant?,
)
