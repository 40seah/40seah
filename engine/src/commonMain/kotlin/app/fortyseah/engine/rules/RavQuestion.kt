package app.fortyseah.engine.rules

/**
 * What a cell of [PresetTable] may leave to her rav: what her minhag's own sefer does not settle (ADR 0147), or where
 * the app does not follow it yet (ADR 0154).
 */
sealed interface LeftToRav {
    val name: String
}

/** What only a line sends her to her rav for, as it depends on what happened to her: it has no answer to save. */
enum class RavLine : LeftToRav {
    /** Whether a hefsek made after sunset counts for the day that ended. */
    HEFSEK_AFTER_SUNSET,

    /** Whether the night of day 30, after a period that began by day, moves mikvah night (BB 18 n. טו). */
    DAY_30_AFTER_A_DAY_ONSET,

    /** Whether seven clean days that a trip made shorter are enough. */
    SEVEN_DAYS_END_SOONER,

    /** Which place's times an onah has that a trip made begin sooner. */
    ONAH_BEGINS_SOONER,

    /** Whether a pattern that moves by steps, or comes every second month, is a vest kavua. */
    STEPPING_PATTERNS,
}

/**
 * A question a minhag may leave to her rav, its stricter side kept until he answers (ADRs 0086, 0087 and 0147). Its
 * name is the stored key of his answer: never rename a released one, nor drop one a phone may hold an answer to.
 */
enum class RavQuestion : LeftToRav {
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

/** The questions [answers] settle: all but those he is to be asked each time, which are raised again. */
fun settled(answers: Map<RavQuestion, String>): Set<RavQuestion> = answers.filterValues { it != RAV_EACH_TIME }.keys

/** What is open for her rav now: what her base leaves to him, until he settles it, and what he is asked each time. */
val HalachicSettings.openForRav: Set<LeftToRav>
    get() = leftToRav + ravAnswers.keys - settled(ravAnswers)
