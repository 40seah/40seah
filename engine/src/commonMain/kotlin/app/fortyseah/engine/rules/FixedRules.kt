package app.fortyseah.engine.rules

/**
 * The calculator's numbers that every option counts by, valued once in [SHARED] (ADR 0075); a number only some
 * options use is on those options. Not on the Custom page and not stored; each says its source, or that it has none.
 */
data class FixedRules(
    /** The clean days counted after the hefsek (Vayikra 15:28; YD 196). */
    val cleanDays: Int,
    /**
     * The app's own, not a halachic value (ADR 0031): a sighting this many days after a period began with no hefsek
     * or mikvah between, or after the clean days with no mikvah, starts a new period flagged as missing entries.
     */
    val missingEntriesDays: Int,
    /**
     * Times that set a vest kavua (SA 189:2; BB 8:1, 8:7): intervals for a haflagah, its dilug and a weekday, so one
     * more period; periods for a date, its dilug and a sirug. For a dilug and a weekday BB differs: ADR 0075.
     */
    val kavuaTimes: Int,
    /**
     * Misses that uproot a vest kavua (SA 189:2; Code of Jewish Family Purity, p. 69). As many periods in a row with no
     * blood on a bedikah before them end the onahs kept before each vest (inferred: THK 16:8 with SA 189:2).
     */
    val uprootingMisses: Int,
    /** A sirug's step, no source quoted yet (ADR 0075): the same day that many months on, each one that has it. */
    val sirugMonths: Int,
) {
    companion object {
        /** The values of every root preset today. */
        val SHARED =
            FixedRules(
                cleanDays = 7,
                missingEntriesDays = 14,
                kavuaTimes = 3,
                uprootingMisses = 3,
                sirugMonths = 2,
            )
    }
}
