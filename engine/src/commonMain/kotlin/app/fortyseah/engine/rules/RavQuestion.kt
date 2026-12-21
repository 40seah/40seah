package app.fortyseah.engine.rules

/**
 * An open question for the rav whose stricter side is a default until he answers (ADRs 0086, 0087), with its number
 * in the owner's rulings log. Its name is the stored key of his answer: never rename one once released.
 */
enum class RavQuestion {
    /** 7: a weekday vest is found at three periods, kept lechumra until the fourth (BB 30:1). */
    WEEKDAY_VEST,

    /** 8: a vest kavua's onah that passes with no bedikah does not count toward uprooting it. */
    UPROOTING_WITHOUT_BEDIKAH,

    /** 9: an Or Zarua onah on mikvah night keeps her from immersing. */
    OR_ZARUA_ON_MIKVAH_NIGHT,

    /** 10: the night of day 31 on mikvah night keeps her from immersing. */
    DAY_31_ON_MIKVAH_NIGHT,

    /** 11: the onah before onah beinonis is kept after a night onset. */
    ONAH_BEFORE_BEINONIS,

    /** 12: a vest kavua through a month with no 30th is kept only lechumra. */
    THIRTIETH_PAST_A_SHORT_MONTH,

    /** 12, its second part: the next 30th is kept past more than one month with no 30th. */
    NEXT_THIRTIETH,

    /** 13: a sighting after sunset counts for the later day, for the days before the hefsek. */
    SIGHTING_AFTER_SUNSET,

    /** 15: a bedikah before sunrise counts for no day of the seven days. */
    BEDIKAH_BEFORE_SUNRISE,

    /** 16: day 1 or 7 of the seven days with no bedikah: she is asked, and a day she missed adds a day, or recounts. */
    MISSED_BEDIKAH_DAY,

    /** 17: a mikvah night moved onto Yom Tov night moves past it. */
    MOVED_ONTO_YOM_TOV,

    /** 18: a Tisha B'Av put off from Shabbos to Sunday moves mikvah night. */
    TISHA_BAV_PUT_OFF,

    /** 19: a vest kavua from sightings within the months after a birth is kept lechumra. */
    KAVUA_WITHIN_24_MONTHS,

    /** 20: blood found on a bedikah three times on one date or interval sets a vest kept lechumra. */
    FINDINGS_SET_A_VEST,

    /** 24: day 31 as her only day of onah beinonis keeps every rule of it. */
    DAY_31_ALONE,

    /** 25: exemption from onah beinonis for long cycles is lost across a pregnancy, birth or miscarriage. */
    LONG_CYCLES_AFTER_A_PAUSE,

    /** 26: dawn is at 19.8°; where the sun never gets so low, the earlier of 16.1° and 90 minutes before sunrise. */
    EARLY_DAWN,

    /** 28: the months after a birth are Hebrew months, a leap month counted, from its Hebrew date. */
    MONTHS_AFTER_A_BIRTH,

    /** 29: Yom Tov near mikvah night is kept where she is, when it differs from where she was in Israel or abroad. */
    YOM_TOV_FOR_A_VISITOR,

    /** 30: a reminder bedikah is asked for until the end of the second onah after, when that is later than a day. */
    REMINDER_BEDIKAH,
}

/** Her rav's answer to a question with no rule of its own: she asked, and the app's way stands. */
const val RAV_NOTED = "noted"

/** Her rav's answer that he is to be asked each time: the stricter side stands and the question is raised again. */
const val RAV_EACH_TIME = "each-time"

/** The questions [answers] settle: all but those he is to be asked each time, which are raised again. */
fun settled(answers: Map<RavQuestion, String>): Set<RavQuestion> = answers.filterValues { it != RAV_EACH_TIME }.keys

/** Whether these settings leave [question] to the rav: one with no rule always, one with a rule where its cell does. */
fun HalachicSettings.leavesToRav(question: RavQuestion): Boolean =
    SettingsCodec.ruleFor(question) == null || question in awaitingRav
