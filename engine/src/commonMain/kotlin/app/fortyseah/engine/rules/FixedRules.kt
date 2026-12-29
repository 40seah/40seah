package app.fortyseah.engine.rules

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The calculator's numbers that no single option owns, valued once in [SHARED] (ADRs 0075 and 0078); a number only
 * some options of one setting use is on those options. Not on the Custom page or stored; each gives its source or none.
 */
data class FixedRules(
    /** The clean days counted after the hefsek (Vayikra 15:28; YD 196). */
    val cleanDays: Int,
    /** The day of onah beinonis, counting the day of the sighting as day 1 (SA 189:1; Bneh Beisecha 8:13). */
    val beinonisDay: Int,
    /**
     * Its second day, kept by [VestosRules.onahBeinonisDays] (BB 8:13), lighter on mikvah night and for its bedikah,
     * and the day long cycles must pass by [LongCycles.AFTER_THREE_LONG].
     */
    val beinonisSecondDay: Int,
    /**
     * The app's own, not a halachic value (ADR 0031): a sighting this many days after a period began, or its clean days
     * ended, with entries missing between, begins a new one and is flagged. Blood then is another flow (ADR 0129).
     */
    val missingEntriesDays: Int,
    /**
     * Times that set a vest kavua (SA 189:2; BB 8:1, 8:7; ADRs 0075 and 0086): periods for a date, its dilug and a sirug,
     * else intervals, so one more period. As many intervals show when she sees ([VestosRules.outsideHerCycles]).
     */
    val kavuaTimes: Int,
    /**
     * Misses that uproot a vest kavua (SA 189:2; Code of Jewish Family Purity, p. 69), or periods not on it, by
     * [KavuaAfterChanges]. As many with no blood on a bedikah before end the onahs kept before vests (inferred: THK 16:8).
     */
    val uprootingMisses: Int,
    /** A sirug's step, no source quoted yet (ADR 0075): the same day that many months on, each one that has it. */
    val sirugMonths: Int,
    /**
     * The app's own, not a halachic value (ADR 0120): how far before nightfall a mikvah may be and still be at it, since
     * one saved at nightfall can fall seconds before it once the zmanim are worked out more exactly.
     */
    val nightfallAllowance: Duration,
) {
    /** Whether [at] is at [nightfall] or after it, by [nightfallAllowance]. */
    fun reaches(
        nightfall: Instant,
        at: Instant,
    ): Boolean = at + nightfallAllowance >= nightfall

    companion object {
        /** The values of every root preset today. */
        val SHARED =
            FixedRules(
                cleanDays = 7,
                beinonisDay = 30,
                beinonisSecondDay = 31,
                missingEntriesDays = 14,
                kavuaTimes = 3,
                uprootingMisses = 3,
                sirugMonths = 2,
                nightfallAllowance = 10.seconds,
            )
    }
}
