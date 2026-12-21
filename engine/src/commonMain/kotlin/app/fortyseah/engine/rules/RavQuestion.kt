package app.fortyseah.engine.rules

/**
 * An open question for the rav whose stricter side is a setting's default until he answers, numbered as in the owner's
 * rulings log (ADR 0086); a [FlagKind.STRICTER_DEFAULT] flag carries it for the shared notice.
 */
enum class RavQuestion(
    val number: Int,
) {
    /** A vest kavua's onah that passes with no bedikah during it does not count toward uprooting it. */
    UPROOTING_WITHOUT_BEDIKAH(8),

    /** A weekday vest is found at three periods (BB 30:1). */
    WEEKDAY_VEST(7),

    /** A vest kavua on the 30th past a month with no 30th is kept only lechumra. */
    KAVUA_PAST_A_SHORT_MONTH(12),

    /** The onah before onah beinonis is kept after a night onset. */
    ONAH_BEFORE_BEINONIS(11),

    /** Dawn is at 19.8°, or 90 minutes before sunrise. */
    EARLY_DAWN(26),

    /** A reminder bedikah is asked for until the end of the second onah after, when that is later than a day. */
    REMINDER_BEDIKAH(30),

    /** An Or Zarua onah on mikvah night keeps her from immersing. */
    OR_ZARUA_ON_MIKVAH_NIGHT(9),

    /** The night of day 31 on mikvah night keeps her from immersing. */
    DAY_31_ON_MIKVAH_NIGHT(10),

    /** A bedikah before sunrise counts for no day of the seven days. */
    BEDIKAH_BEFORE_SUNRISE(15),

    /** Day 1 or 7 of the seven days with no bedikah: she is asked, and a day she missed is added. */
    MISSED_BEDIKAH_DAY(16),

    /** A vest kavua from sightings within the months after a birth is kept lechumra. */
    KAVUA_WITHIN_24_MONTHS(19),

    /** Blood found on a bedikah three times on one date or interval sets a vest kept lechumra. */
    FINDINGS_SET_A_VEST(20),

    /** A mikvah night moved onto Yom Tov night moves past it. */
    MOVED_ONTO_YOM_TOV(17),

    /** Day 31 as her only day of onah beinonis keeps every rule of it. */
    DAY_31_ALONE(24),
}
