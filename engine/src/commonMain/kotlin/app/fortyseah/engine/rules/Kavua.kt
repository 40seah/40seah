package app.fortyseah.engine.rules

import app.fortyseah.zmanim.Onah
import kotlin.time.Instant

/** The kinds of vest kavua the engine looks for (Shulchan Aruch YD 189). */
enum class KavuaKind(
    val key: String,
    /** Counted as an interval from the last period, rather than as dates on the calendar. */
    val byInterval: Boolean = false,
    /**
     * A fixed interval or day of the month: set by itself under [KavuaActivation.AUTOMATIC_SIMPLE], and brought back
     * after one period on it (Code of Jewish Family Purity, p. 81).
     */
    val simple: Boolean = false,
    /** Kept only lechumra in every minhag that keeps it, with no question for her rav. */
    val lechumra: Boolean = false,
) {
    /** The same interval between periods (189:2). */
    HAFLAGAH("haflagah", byInterval = true, simple = true),

    /** The same number of onahs from one period to the next, by day and by night in turn ([VestosRules.equalOnahs]). */
    EQUAL_ONAHS("equal-onahs", byInterval = true, simple = true, lechumra = true),

    /** The same day of the Hebrew month, in each month that has it (ADR 0076). */
    YOM_HACHODESH("hachodesh", simple = true),

    /** Rosh Chodesh, on the 30th in one month and on the 1st in another ([VestosRules.roshChodeshVest]). */
    ROSH_CHODESH("rosh-chodesh", simple = true),

    /** The same day of the week, a fixed number of weeks apart (189:6). */
    DAY_OF_WEEK("weekday"),

    /** The same day of the month every second month, counting the months that have it (sirug, 189:12; ADR 0076). */
    SIRUG("sirug"),

    /** Intervals that grow or shrink by a fixed step (dilug, 189:5 and 7 to 11). */
    DILUG_HAFLAGAH("dilug-haflagah", byInterval = true),

    /** A day of the month that moves by a fixed step each month (dilug, 189:7). */
    DILUG_YOM_HACHODESH("dilug-hachodesh"),
}

/**
 * Whether it is a vest kavua is for her and her rav: kept once accepted, or for simple kinds under
 * [KavuaActivation.AUTOMATIC_SIMPLE], unless ignored.
 */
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
    /** The sightings that set it, oldest first. The first one never changes, so [key] stays the same. */
    val sightingIds: List<String>,
    /** An interval counted in onahs from the hefsek ([HaflagahCount.ONAHS_FROM_END_OF_FLOW]), not in days. */
    val inOnahs: Boolean,
    /**
     * The question for her rav by which it is kept only lechumra, if one is: its onahs are kept, it cancels no other
     * vest, and three misses uproot it (BB 10:9 n. יא).
     */
    val lechumraBy: RavQuestion? = null,
    /** Set by blood found on bedikahs, not by sightings (BB 10:7; TH 1, 8:37). */
    val fromFindings: Boolean = false,
    /** Its onahs are not kept, and ask only for a bedikah in them ([FindingsSetAVest.BEDIKAH_THAT_DAY]). */
    val bedikahAlone: Boolean = false,
) {
    val lechumra: Boolean get() = kind.lechumra || lechumraBy != null

    /** Names this pattern in a stored [KavuaDecision]. Never changes meaning once released. */
    val key: String
        get() =
            listOf(
                kind.key,
                "$value",
                "$step",
                onah.name.lowercase(),
                sightingIds.first(),
            ).joinToString(":") + (if (inOnahs) ":onahs" else "") + if (lechumra) ":lechumra" else ""
}

/** The user's answer to a suggested pattern. */
enum class KavuaChoice {
    ACCEPTED,
    IGNORED,
}

/**
 * The user's decision on one pattern, backed up and synced. [cancelsOnahBeinonis] null means yes: onah beinonis is not
 * kept with a vest kavua (Code of Jewish Family Purity, p. 79), but as far as [BesideKavua] keeps it all the same.
 */
data class KavuaDecision(
    val key: String,
    val choice: KavuaChoice,
    val cancelsOnahBeinonis: Boolean? = null,
)

/** A vest kavua in effect, or one that was and has been uprooted. */
data class Kavua(
    val pattern: KavuaPattern,
    /** Set by itself, with no decision from the user. */
    val automatic: Boolean,
    /** While it is in effect, onah beinonis is not kept, but as far as [BesideKavua] keeps it all the same. */
    val cancelsOnahBeinonis: Boolean,
    /** The sighting that completed the pattern. */
    val setAt: Instant,
    /**
     * When it was set aside, having passed enough times with no sighting or, by [KavuaAfterChanges], after enough
     * periods not on it; null while in effect. It can be later than the last entry: the onah that would be its last miss.
     */
    val uprootedFrom: Instant?,
    /** A pass with no bedikah since its last period on it leaves it in doubt: onah beinonis is kept too. */
    val inDoubt: Boolean = false,
    /** It gave way to another vest kavua of the same days, not to passes with no period. */
    val gaveWay: Boolean = false,
) {
    /** Whether it no longer applies at [now]. */
    fun uprootedBy(now: Instant): Boolean = uprootedFrom.let { it != null && it <= now }
}
