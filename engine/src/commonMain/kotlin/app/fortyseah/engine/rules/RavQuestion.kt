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

    /** A vest kavua through a month with no 30th is kept only lechumra. */
    THIRTIETH_PAST_A_SHORT_MONTH(12),

    /** The next 30th is kept past more than one month with no 30th. */
    NEXT_THIRTIETH(12),

    /** A sighting after sunset counts for the later day, for the days before the hefsek. */
    SIGHTING_AFTER_SUNSET(13),

    /** A Tisha B'Av put off from Shabbos to Sunday moves mikvah night. */
    TISHA_BAV_PUT_OFF(18),

    /** Exemption from onah beinonis for long cycles is lost across a pregnancy, birth or miscarriage. */
    LONG_CYCLES_AFTER_A_PAUSE(25),

    /** The months after a birth are Hebrew months, a leap month counted, from its Hebrew date. */
    MONTHS_AFTER_A_BIRTH(28),

    /** Yom Tov near mikvah night is kept where she is, though it differs in Israel and abroad. */
    YOM_TOV_FOR_A_VISITOR(29),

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

/** Her rav's answer to a question with no rule of its own: she asked, and the app's way stands. */
const val RAV_NOTED = "noted"
