package app.fortyseah.engine.rules

/**
 * What a cell of [PresetTable] may leave to her rav: a line of the app's sends her to him, with no answer to save. Each
 * is of a trip, where the app does not follow her minhag's own sefer yet (ADR 0154).
 */
enum class RavLine {
    /** Whether seven clean days that a trip made shorter are enough. */
    SEVEN_DAYS_END_SOONER,

    /** Which place's times an onah has that a trip made begin sooner. */
    ONAH_BEGINS_SOONER,
}

/**
 * A question an earlier version left to her rav (ADRs 0087 and 0156): his answer that a phone holds stays in force. Its
 * name is the stored key of that answer: never rename a released one, nor drop one.
 */
enum class RavQuestion {
    /** Whether three periods on one weekday set a vest (TK 24:77 to 78). */
    WEEKDAY_VEST,

    /** A vest kavua's onah that passes with no bedikah does not count toward uprooting it. */
    UPROOTING_WITHOUT_BEDIKAH,

    /** An Or Zarua onah on mikvah night keeps her from immersing. */
    OR_ZARUA_ON_MIKVAH_NIGHT,

    /** The night of day 31 on mikvah night keeps her from immersing. */
    DAY_31_ON_MIKVAH_NIGHT,

    /** The onah before onah beinonis is kept after a night onset. */
    ONAH_BEFORE_BEINONIS,

    /** A vest kavua through a month with no 30th is kept only lechumra. */
    THIRTIETH_PAST_A_SHORT_MONTH,

    /** The next 30th is kept past more than one month with no 30th. */
    NEXT_THIRTIETH,

    /** A sighting after sunset counts for the later day, for the days before the hefsek. */
    SIGHTING_AFTER_SUNSET,

    /** A bedikah before sunrise counts for no day of the seven days. */
    BEDIKAH_BEFORE_SUNRISE,

    /** Day 1 or 7 of the seven days with no bedikah: she is asked, and a day she missed adds a day, or recounts. */
    MISSED_BEDIKAH_DAY,

    /** A mikvah night moved onto Yom Tov night moves past it. */
    MOVED_ONTO_YOM_TOV,

    /** A Tisha B'Av put off from Shabbos to Sunday moves mikvah night. */
    TISHA_BAV_PUT_OFF,

    /** A vest kavua from sightings within the months after a birth is kept lechumra. */
    KAVUA_WITHIN_24_MONTHS,

    /** Blood found on a bedikah three times on one date or interval sets a vest kept lechumra. */
    FINDINGS_SET_A_VEST,

    /** Exemption from onah beinonis for long cycles is lost across a pregnancy, birth or miscarriage. */
    LONG_CYCLES_AFTER_A_PAUSE,

    /** Dawn is at 19.8°; where the sun never gets so low, the earlier of 16.1° and 90 minutes before sunrise. */
    EARLY_DAWN,

    /** A leap month in the 24 (Hebrew) months after a birth is counted. */
    MONTHS_AFTER_A_BIRTH,

    /** Yom Tov near mikvah night is kept where she is, when it differs from where she was in Israel or abroad. */
    YOM_TOV_FOR_A_VISITOR,

    /** A reminder bedikah is asked for until the end of the second onah after, when that is later than a day. */
    REMINDER_BEDIKAH,
}

/** Her rav's answer to a question that has no rule of its own, or had none then: she asked, and the app's way stands. */
const val RAV_NOTED = "noted"

/** Her rav's answer that he is asked each time: the question is raised again, and its stricter side, if any, stands. */
const val RAV_EACH_TIME = "each-time"

/** What is raised again each time, by his answer; no other question is raised (ADR 0156). */
val HalachicSettings.askedEachTime: Set<RavQuestion>
    get() = ravAnswers.filterValues { it == RAV_EACH_TIME }.keys
