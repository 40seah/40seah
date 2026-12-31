package app.fortyseah.engine.rules

import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import app.fortyseah.zmanim.plusHebrewYears
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.hours

/**
 * Every rule the engine counts by, with no defaults: the rules where poskim differ, each preset's value
 * read from [PresetTable], and in [fixed] the numbers no single option owns.
 */
data class HalachicSettings(
    val preset: PresetId,
    /** The named preset Custom was started from, shown on its page; a named preset is its own base. */
    val base: PresetId = if (preset == PresetId.CUSTOM) PresetId.UNSTORED else preset,
    val time: TimeRules,
    val separation: SeparationRules,
    val vestos: VestosRules,
    val onahTimes: OnahTimes,
    /** The values no preset differs on yet, kept off the Custom page and not stored. */
    val fixed: FixedRules,
    /**
     * Her rav's answers to the questions once left to him, each one of [SettingsCodec.answersTo]: hers, not
     * the preset's, so kept whatever the preset, and applied over it by [SettingsCodec.withRavAnswers].
     */
    val ravAnswers: Map<RavQuestion, String> = emptyMap(),
    /** The bedikos of the seven clean days she is reminded of. Hers, like [ravAnswers]; none until she asks. */
    val bedikos: BedikahPlan = BedikahPlan.NONE,
) {
    init {
        require(base != PresetId.CUSTOM) { "Custom starts from a named preset" }
    }

    /** Only Custom can be edited; a named preset is fixed so that it means the same on every phone. */
    val isEditable: Boolean get() = preset == PresetId.CUSTOM
}

/**
 * The presets the user can choose, in the order they are listed under their [group]s. More (Belz) are added as columns
 * of [PresetTable] with their tests; each new one is listed as a preset and as a base for Custom with no other change.
 */
enum class PresetId(
    val key: String,
    /** The group it is listed under, its general preset first; null for Custom, which is in none. */
    val group: MinhagGroup?,
    /** The root preset whose cells a child takes where it has none of its own; null for a root. */
    val root: PresetId? = null,
) {
    GENERAL_ASHKENAZI("general-ashkenazi", MinhagGroup.ASHKENAZI),
    MORDECHAI_WILLIG("mordechai-willig", MinhagGroup.ASHKENAZI, GENERAL_ASHKENAZI),
    CHASSIDISH("chassidish", MinhagGroup.CHASSIDISH),
    CHABAD("chabad", MinhagGroup.CHASSIDISH),
    SHULCHAN_ARUCH("shulchan-aruch", MinhagGroup.SEPHARDI),
    OVADIA_YOSEF("ovadia-yosef", MinhagGroup.SEPHARDI, SHULCHAN_ARUCH),
    MORDECHAI_ELIYAHU("mordechai-eliyahu", MinhagGroup.SEPHARDI, SHULCHAN_ARUCH),
    CUSTOM("custom", group = null),
    ;

    companion object {
        /** The preset a new phone starts on, kept there as older than any pick. */
        val NEW_PHONE = GENERAL_ASHKENAZI

        /** What stored settings with no preset, or a Custom with no base, mean: the preset such phones counted by. */
        val UNSTORED = CHASSIDISH

        /** The named presets, which Custom can start from. */
        val bases: List<PresetId> get() = entries - CUSTOM

        /** The presets listed under [group], its general one first. */
        fun under(group: MinhagGroup): List<PresetId> = entries.filter { it.group == group }

        /** The preset Chassidish replaced. Phones, backups and exports may still hold its key. */
        private const val STANDARD_ASHKENAZI = "standard-ashkenazi"

        /** The preset stored as [key], or null for one this version does not know. */
        fun ofOrNull(key: String): PresetId? =
            if (key == STANDARD_ASHKENAZI) CHASSIDISH else entries.firstOrNull { it.key == key }

        fun of(key: String): PresetId = ofOrNull(key) ?: throw IllegalArgumentException("Unknown preset: $key")
    }
}

/** The named presets, their rules read from [PresetTable], and Custom, which starts from one of them. */
object Presets {
    /** Set true once a rav has reviewed the presets: the testing notice then disappears everywhere. */
    const val REVIEWED_BY_RAV = false

    /** Every preset's rulings, with their sources: docs/presets/presets.md. */
    val table: PresetTable by lazy { PresetTable.parse(PRESET_TABLE) }

    private val named: Map<PresetId, HalachicSettings> by lazy {
        PresetId.bases.associateWith { id ->
            val time = if (id == PresetId.CHABAD) BAAL_HATANYA else unset.time
            SettingsCodec.withValues(unset.copy(preset = id, base = id, time = time), table.values(id)::get)
        }
    }

    /** Chabad's nightfall and end of Shabbos, fixed here until they become settings, as their row says. */
    private val BAAL_HATANYA =
        with(ZmanimPreset.BAAL_HATANYA.rules) {
            TimeRules(nightfall = nightfall.inDegrees(), havdalah = havdalahRule.inDegrees())
        }

    /** A shita's twilight as the degrees it is measured by, which is how her settings have and store one. */
    private fun TwilightRule.inDegrees() = TwilightRule.DegreesBelowHorizon((measure as Measure.Degrees).degrees)

    /** Custom starts as a copy of the named preset [base] with every value open. */
    fun custom(base: PresetId = PresetId.UNSTORED): HalachicSettings =
        of(base).copy(preset = PresetId.CUSTOM, base = base)

    /** The fixed values of a named preset; Custom has none of its own and starts from its base. */
    fun of(id: PresetId): HalachicSettings = if (id == PresetId.CUSTOM) custom() else named.getValue(id)

    /** A start that [named] sets every rule on: a root has a cell for every rule, so no value here is ever kept. */
    private val unset =
        HalachicSettings(
            preset = PresetId.UNSTORED,
            time = TimeRules(dawn = first()),
            separation =
                SeparationRules(
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                ),
            vestos =
                VestosRules(
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                    first(),
                ),
            onahTimes = OnahTimes(first(), first()),
            fixed = FixedRules.SHARED,
        )

    private inline fun <reified E : Enum<E>> first(): E = enumValues<E>().first()
}

/** Whether a rule that some keep and others do not is kept. */
enum class Kept {
    KEPT,
    NOT_KEPT,
}

/** Which three Rosh Chodesh in a row, on the 30th and on the 1st, set a vest kavua of Rosh Chodesh, on both its days. */
enum class RoshChodeshVest {
    EITHER_DAY,

    /** Only the 1st, the 30th and the 1st: otherwise the 1st alone can be the cause. */
    BETWEEN_TWO_FIRSTS,
    NOT_KEPT,
}

/** Three equal intervals in onahs, by day and by night in turn, so not equal in days. */
enum class EqualOnahs {
    LECHUMRA,
    NOT_KEPT,
}

/** The night of day 31 on mikvah night, when day 31 is the second day of onah beinonis. */
enum class Day31OnMikvahNight {
    /** Kept like day 30: on mikvah night it goes by [SeparationRules.vestOnahOnMikvahNight]. */
    KEPT,

    /** Kept so after a sighting by night, and set aside after one by day (SSH 189:1:5). */
    KEPT_AFTER_NIGHT_ONSET,

    /** Mikvah night stays, with a note to ask a rav. */
    ASK_RAV,
    WAIVED,
}

/**
 * Bein hashmashos, three quarters of a mil, in seasonal minutes (TH 2, p. רפז): what KosherKotlin's
 * `tzais13Point5MinutesZmanis` is after sunset, but it has none for the hour of [BedikahAfterSunset.COUNTS_FOR_AN_HOUR].
 */
private const val THREE_QUARTERS_OF_A_MIL = 13.5

/** The day a hefsek made after sunset counts for, by how many [seasonalMinutes] after it. */
enum class HefsekAfterSunset(
    val seasonalMinutes: Double?,
) {
    /** The day that begins then. */
    LATER_DAY(seasonalMinutes = null),

    /** The day that ended, after the fact, within 13.5 seasonal minutes after its sunset (TH 2, p. רפז). */
    EARLIER_DAY_13_AND_A_HALF_MINUTES(seasonalMinutes = THREE_QUARTERS_OF_A_MIL),
}

/** A mikvah night moved for an onah or a fast onto Yom Tov night: not in its time (BB 18 n. יב). */
enum class MovedOntoYomTov {
    /** It moves past Yom Tov. */
    MOVES,

    /** She immerses on Yom Tov night. */
    STAYS,
}

/** How many periods on one weekday, a fixed number of weeks apart, find a weekday vest. */
enum class WeekdayVest(
    /** The equal intervals between them, one fewer than the periods; null for as many as a fixed interval needs. */
    val intervals: Int?,
    /** Those set it like any other vest kavua; if not, it is kept only lechumra until a fixed interval's periods. */
    val inFull: Boolean,
) {
    /** Three periods, kept lechumra until the fourth, from which it is a fixed interval instead (TK 24:77 to 78). */
    THREE_PERIODS(intervals = 2, inFull = false),

    /** Three set it in full, and from the fourth it is a fixed interval instead (BB 30:1 to 2; SSH 189:6:2 to 3). */
    THREE_PERIODS_IN_FULL(intervals = 2, inFull = true),

    /** Four, as a fixed interval needs ([FixedRules.kavuaTimes]). */
    FOUR_PERIODS(intervals = null, inFull = true),
}

/** How three periods on one date, every second month, are kept (sirug, SA 189:9 and 12). */
enum class SirugVest(
    /** Like any other vest kavua; if not, only lechumra until a fourth. */
    val inFull: Boolean,
) {
    /** "קבעה ווסת הסירוג רק לחומרא", as the first of them skipped nothing (TK 24:77). */
    THREE_PERIODS(inFull = false),

    /** All agree that the first counts too (SA 189:9; Shach 189:22; BB 29:6; SSH 189:12:1; DT p. עח). */
    THREE_PERIODS_IN_FULL(inFull = true),
}

/** A vest kavua on the 30th whose periods skip a month that has no 30th. */
enum class KavuaPastShortMonth {
    /** Kept only lechumra: its onahs, cancelling nothing (BB 10:9 n. יא). */
    LECHUMRA,

    /** A vest kavua like any other (NG 94:5). */
    FULL,

    /** None: only months in a row, each with a 30th, set one (TK 24:35 to 36). */
    MONTHS_IN_A_ROW,
}

/** A vest kavua of a date that moves by a step each month, once it comes to the end of the month (dilug). */
enum class StepPastTheMonth {
    /** It goes on in the next month, kept only lechumra (BB 29:5, "וטוב לחוש לאלו הימים לחומרא"; SSH 189:7:3). */
    LECHUMRA,

    /** It ends with the last day of a month, or going back with a 1st: "נפקע ממנה כליל חשש זה" (TK 24:91). */
    ENDS,
}

/** A vest kavua from sightings within the months after a birth, while they are exempt from vestos. */
enum class KavuaWithin24Months {
    /** Kept lechumra, with three misses to uproot it (BB 22 s.k. יב, "ראוי להחמיר"). */
    LECHUMRA,

    /** No vest kavua is set within them (BB 22:6). */
    NO_KAVUA,
}

/** Blood found on a bedikah three times on one date or interval (BB 10:7). */
enum class FindingsSetAVest {
    /** It sets a vest kavua kept lechumra. */
    LECHUMRA,

    /** It sets a vest kavua like any other (TH 1, 8:37; THK 16:7). */
    FULL,

    /** It asks for a bedikah on its day and no more: when that is clean she is permitted (DT p. כח). */
    BEDIKAH_THAT_DAY,

    /** It sets no vest. */
    NO_VEST,
}

/** What a vest kavua's onah passing with no period needs, to count toward uprooting it. */
enum class KavuaUprooting(
    /** A pass with no bedikah leaves in doubt whether the vest still stands, so what it holds back is kept too. */
    val leavesDoubt: Boolean,
) {
    /** A bedikah during the onah; a pass with none does not count (BB 11:9 n. יח). */
    NEEDS_BEDIKAH(leavesDoubt = true),

    /** The same, and after a pass with none the vest stands as it did, kept alone (THK 16:9 and 16:11; TH 1, 2:6 note). */
    STANDS_WITH_NO_BEDIKAH(leavesDoubt = false),

    /** Nothing more: the onah passing is enough. */
    BY_ITSELF(leavesDoubt = false),
}

/**
 * What becomes of a vest kavua once [FixedRules.uprootingMisses] periods in a row, not flows, were not on it, with no
 * other vest kavua set.
 */
enum class KavuaAfterChanges {
    /** One period on it brings back an interval or a date (SA 189:15), and sooner ones do not uproot it (BB 8:25). */
    COMES_BACK,

    /** It is gone, also when they all came sooner or with no bedikah on its day (Am Mordechai 24, pp. 126-129). */
    GONE,
}

/** What becomes of a vest kavua of a fixed interval when [FixedRules.uprootingMisses] of them pass with no period. */
enum class KavuaWithNoPeriod {
    /** It is uprooted, as by as many passes, until a period comes on it again (SA 189:15; Shach; BB 8:12). */
    UPROOTED_AFTER_THREE_INTERVALS,

    /** She keeps the day of each, counted from the one before, and only then is it uprooted (Beis Yosef; YT letter 28). */
    THREE_KEPT_THEN_UPROOTED,

    /** They are one pass, and it is kept again from her next period (Maharshal, in Taz 189:31). */
    KEPT_FROM_THE_NEXT_PERIOD,
}

/** Day 31 when it is her onah beinonis without day 30 before it (the options with day 31 alone). */
enum class Day31Alone {
    /** It keeps every rule of onah beinonis, as day 30 would. */
    FULL_RULES,

    /** It keeps a second day's lighter rules: mikvah night by the setting, and no bedikah when day 30 needs one. */
    LIKE_A_SECOND_DAY,
}

/** What happens when mikvah night is the night after Shabbos or Yom Tov. */
enum class MikvahNightAfterRestDay {
    /** It stays, and she prepares on the eve of Shabbos or Yom Tov, in daylight. */
    PREPARE_BEFORE,

    /** It stays, and she washes and combs that night, after Shabbos or Yom Tov. */
    PREPARE_THAT_NIGHT,

    /** Some communities move it to the next night, with a note on the day. */
    NEXT_NIGHT,
}

/** Which Yom Tov she prepares for mikvah night by, when it is kept in Israel or abroad only and she is a visitor. */
enum class YomTovForAVisitor {
    /** The one of where she is. */
    WHERE_SHE_IS,

    /** From Israel, she prepares abroad on the second night itself, at home and in private (YT 200 n. כז). */
    SECOND_NIGHT_AT_HOME,
}

/** When mikvah night falls in a vest's own onah, or on the night of day 30. */
enum class VestOnahOnMikvahNight(
    val note: FlagKind,
    val kavuaOnly: Boolean = false,
    val moves: Boolean = false,
) {
    /** It moves to the next night without one, with a note. */
    MOVES(FlagKind.VEST_ON_MIKVAH_NIGHT, moves = true),

    /** As [MOVES], but one night only: where that is Friday night or would move it again, as [STAYS_APART] (TK 24:109). */
    MOVES_ONE_NIGHT(FlagKind.VEST_ON_MIKVAH_NIGHT, moves = true),

    /** She immerses, and they stay apart that night. */
    STAYS_APART(FlagKind.VEST_ON_MIKVAH_NIGHT),

    /** On a vest kavua she immerses and they stay apart; on any other vest and on day 30 it stays as usual. */
    KAVUA_APART_OTHERS_STAY(FlagKind.VEST_ON_MIKVAH_NIGHT, kavuaOnly = true),

    /** It stays, with a note to ask a rav. */
    ASK_RAV(FlagKind.VEST_ON_MIKVAH_NIGHT_ASK_RAV),
}

/** The earliest day of the hefsek, counting the day of the onset as day 1. */
enum class HefsekEarliestDay(
    val day: Int,
) {
    /** The hefsek on day 5, the seven days from day 6. */
    DAY_5(5),

    /** The hefsek on day 4, the seven days from day 5. */
    DAY_4(4),
}

/** From when a bedikah counts for its day of the seven days; one at night counts for none (SA 196:4). */
enum class BedikahFrom {
    /** From sunrise: one before it counts for no day. */
    SUNRISE,

    /** From dawn. */
    DAWN,
}

/** Whether a bedikah after sunset still counts for the day that ended, up to so many [seasonalMinutes] after it. */
enum class BedikahAfterSunset(
    val seasonalMinutes: Double?,
    /** The same for one of day 1. */
    val dayOneMinutes: Double?,
) {
    /** It counts for no day (SA 196:4). */
    TOO_LATE(seasonalMinutes = null, dayOneMinutes = null),

    /**
     * After the fact it counts in bein hashmashos, of day 7 (Pischei Taharah 196:5, p. תפ) and of the days between, but
     * not of day 1 (Toras Hataharah, p. רנה).
     */
    COUNTS_FROM_DAY_2_FOR_13_AND_A_HALF_MINUTES(seasonalMinutes = THREE_QUARTERS_OF_A_MIL, dayOneMinutes = null),

    /** After the fact it counts for about an hour, whichever day it is of (THK 13:37). */
    COUNTS_FOR_AN_HOUR(seasonalMinutes = 60.0, dayOneMinutes = 60.0),
}

/** Day 1 or 7 of the seven days with no bedikah recorded. */
enum class MissedBedikahDay(
    /** She is asked whether she checked; until she answers it is taken as done. */
    val asksHer: Boolean = true,
    /** With a bedikah at most so many days before the night after the last day, one after it makes up for it ([madeUpFor]). */
    val withinDays: Int?,
    /** The most days in a row with none, from one bedikah to the next, for them to join into one count. */
    val daysBetween: Int?,
    /** What missing the last day does hangs on the bedikos of other days. */
    val byOtherDays: Boolean = withinDays != null || daysBetween != null,
) {
    /** If she missed it, a day is added. */
    ADD_A_DAY(withinDays = null, daysBetween = null),

    /** As [ADD_A_DAY], but day 7 only with a bedikah on a day between; if not, as [RECOUNT] (SSH 196:4:5 to 7). */
    ADD_A_DAY_IF_CHECKED_BETWEEN(withinDays = null, daysBetween = null, byOtherDays = true),

    /**
     * As [ADD_A_DAY], but the last day only while no more than [daysBetween] pass from bedikah to bedikah; if more, as
     * [RECOUNT] (BB 16, Shaar Habayis s.k. ד*; TK 17:12; THK 13:40).
     */
    ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN(withinDays = null, daysBetween = 5),

    /** If she missed it, the seven days start again after it (SA 196:4). */
    RECOUNT(withinDays = null, daysBetween = null),

    /**
     * As [RECOUNT], but for day 7 [withinDays] of a bedikah, where one that night, before the mikvah, or the next
     * day makes up for it (DTH 14 n. א).
     */
    RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS(withinDays = 5, daysBetween = null),

    /** A note to ask a rav. */
    ASK_RAV(asksHer = false, withinDays = null, daysBetween = null),
}

/** A bedikah of a day of the seven clean days, by the [number] its check-off is saved under. */
enum class BedikahTime(
    val number: Int,
) {
    MORNING(1),

    /** One after sunset is too late, but for the while [BedikahAfterSunset] gives it. */
    BEFORE_SUNSET(2),
    ;

    companion object {
        /** The time saved under [number]; null for one this version does not know. */
        fun of(number: Int): BedikahTime? = entries.firstOrNull { it.number == number }
    }
}

/**
 * The bedikos of the seven clean days the app reminds her of, as she ticked them: the [times] of each
 * day, by its number. With none it reminds of and asks about nothing; they never change a count.
 */
data class BedikahPlan(
    val times: Map<Int, Set<BedikahTime>>,
) {
    init {
        require(
            times.all { (day, kept) ->
                day in DAYS && kept.isNotEmpty()
            },
        ) { "Days 1 to 7, each with a time: $times" }
    }

    val keepsNone: Boolean get() = times.isEmpty()

    /** The times she keeps on day [day] of the seven, in the day's order. */
    fun on(day: Int): List<BedikahTime> = times[day].orEmpty().sorted()

    /** This plan with [time] of day [day] [kept] or not. */
    fun keeping(
        day: Int,
        time: BedikahTime,
        kept: Boolean,
    ): BedikahPlan = of(times + (day to times[day].orEmpty().let { if (kept) it + time else it - time }))

    /** Whether going on to [next] leaves day 1 or day 7 with none, while others are kept: she is told both need one. */
    fun leavesOutARequiredDay(next: BedikahPlan): Boolean =
        !next.keepsNone && REQUIRED_DAYS.any { it in times && it !in next.times }

    companion object {
        val DAYS = 1..FixedRules.SHARED.cleanDays

        /** Every preset's posek asks for a bedikah on these at least (SA YD 196:4). */
        private val REQUIRED_DAYS = listOf(DAYS.first, DAYS.last)

        /** The plan of [times], leaving out a day with none and a number that is no day of the seven. */
        fun of(times: Map<Int, Set<BedikahTime>>): BedikahPlan =
            BedikahPlan(times.filter { (day, kept) -> day in DAYS && kept.isNotEmpty() })

        /** What reminders start with when she turns them on: day 1 and day 7, twice each. */
        val START = BedikahPlan(REQUIRED_DAYS.associateWith { BedikahTime.entries.toSet() })

        val NONE = BedikahPlan(emptyMap())
    }
}

/** The day a sighting after sunset counts as for the days before the hefsek; vestos count it as night. */
enum class SightingAfterSunset {
    /** The day before, until Rabbeinu Tam's bein hashmashos; in it, the day after. */
    EARLIER_DAY,

    /** The day after. */
    LATER_DAY,
}

/** Mikvah night on the night of a Tisha B'Av put off from Shabbos to Sunday. */
enum class TishaBavPutOff {
    /** It moves to the next night, as on any Tisha B'Av. */
    MOVES,

    /** It stays, with a note to ask a rav. */
    ASK_RAV,
}

/** Rules for the niddah days, the hefsek, the seven days and the mikvah that the poskim differ on. */
data class SeparationRules(
    val mikvahNightAfterRestDay: MikvahNightAfterRestDay,
    val yomTovForAVisitor: YomTovForAVisitor,
    val vestOnahOnMikvahNight: VestOnahOnMikvahNight,
    /** The night of day 31 on mikvah night. */
    val day31OnMikvahNight: Day31OnMikvahNight,
    val tishaBavPutOff: TishaBavPutOff,
    val hefsekEarliestDay: HefsekEarliestDay,
    val hefsekAfterSunset: HefsekAfterSunset,
    val sightingAfterSunset: SightingAfterSunset,
    val movedOntoYomTov: MovedOntoYomTov,
    val bedikahFrom: BedikahFrom,
    val bedikahAfterSunset: BedikahAfterSunset,
    val missedBedikahDay: MissedBedikahDay,
)

/** What yom hachodesh does when next month has no such date (a sighting on the 30th, then a 29-day month). */
enum class MissingMonthDay {
    /** The 29th and the 1st after it, and the 30th of the next month that has one, even after another period. */
    BOTH_AND_NEXT_30TH,

    /** Both the 29th and the 1st. */
    BOTH,

    /** The 1st of the following month (the day after the 29th), which is Rosh Chodesh. */
    FIRST_OF_FOLLOWING_MONTH,

    /** The 29th, the last day of that month. */
    LAST_OF_MONTH,

    /** No yom hachodesh that month. */
    SKIP,
}

/** The days of onah beinonis, counting the day of the sighting as the first. */
enum class BeinonisDays {
    DAYS_30_AND_31,
    DAY_30,
    DAY_31,

    /** Day 31, and day 30 too when the sighting's Hebrew month has 29 days. */
    DAY_31_AND_30_AFTER_SHORT_MONTH,

    /** The same date next month only. */
    DATE_ONLY,
    DAY_30_AND_DATE,
}

/** How much of a vest's day is kept. */
enum class VestSpan {
    /** Both onahs of the day, from sunset to sunset, whatever the onset. */
    NIGHT_AND_DAY,

    /** The onah of the sighting. */
    SIGHTING_ONAH,
}

/** Until when a reminder bedikah after an onah of haflagah or yom hachodesh is asked for. */
enum class ReminderBedikahUntil(
    /** The onah after it, counted from 1, whose end is awaited too if it is later than a day; null for a day only. */
    val onahsAfter: Int?,
) {
    /** The later of a day after the onah and the end of the second onah after it. */
    SECOND_ONAH_OR_A_DAY(2),

    /** A day after the onah. */
    A_DAY(null),

    /** None is asked for: a vest that is not kavua needs no bedikah (Am Mordechai 24, pp. 122-123). */
    NOT_ASKED(null),
}

/** Whether the onah before onah beinonis is kept too: the day of day 29 when the night of day 30 is kept. */
enum class OrZaruaBeforeBeinonis {
    NEVER,
    AFTER_NIGHT_ONSET,
    ALWAYS,
}

/** When a woman whose cycles are long, or short, stops keeping onah beinonis. */
enum class LongCycles(
    /** The latest cycles in a row it looks at; null when nothing sets onah beinonis aside. */
    val cycles: Int?,
    /** The least days from day 30 that each of them began, all on one side; null where a day they pass decides. */
    val daysAway: Int?,
    /** Held as a vest kavua is: by whole cycles from one period to the next, and it waits while vestos are stopped. */
    val asAVestKavua: Boolean = false,
) {
    /** Always kept; only a vest kavua exempts. */
    ALWAYS_KEPT(cycles = null, daysAway = null),

    /** After three periods in a row that began after day 31, until three in a row begin on day 31 or earlier. */
    AFTER_THREE_LONG(cycles = IN_A_ROW, daysAway = null),

    /** After three periods in a row that began on day 31 or later, until three in a row begin by day 30. */
    AFTER_THREE_PAST_30(cycles = IN_A_ROW, daysAway = null),

    /** So too after three by day 29, until three begin later (Am Mordechai 24, pp. 129-130). */
    AFTER_THREE_PAST_30_OR_BY_29(cycles = IN_A_ROW, daysAway = null, asAVestKavua = true),

    /** When her last three periods all began two or more days away from day 30, on the same side. */
    TWO_DAYS_AWAY(cycles = IN_A_ROW, daysAway = DAYS_FROM_DAY_30),

    /** As [TWO_DAYS_AWAY], over three cycles, and yom hachodesh is not kept either: only the haflagah. */
    THREE_AWAY_HAFLAGAH_ONLY(cycles = IN_A_ROW, daysAway = DAYS_FROM_DAY_30),
}

/** Three cycles in a row, for [LongCycles] (Igros Moshe YD 3:46; YT 189:1; DT p. סז). */
private const val IN_A_ROW = 3

/** Two days or more from day 30, for [LongCycles] (DT p. סז). */
private const val DAYS_FROM_DAY_30 = 2

/** Whether what [LongCycles] set aside stays so across a pregnancy, a birth or a miscarriage. */
enum class LongCyclesAfterAPause {
    /** Onah beinonis is kept again, until her cycles set it aside anew. */
    KEPT_AGAIN,

    /** Onah beinonis stays set aside (DTH 7:95, Q&A 34; Am Mordechai 24, p. 130). */
    STAYS_SET_ASIDE,
}

/** Which days of onah beinonis need a bedikah. */
enum class BeinonisBedikahDays(
    /** What a second day of it asks for; null for nothing. */
    val onSecondDay: BedikahOnOnah?,
    /** Day 30's is asked for only from the next day's day onah on, though one made sooner is enough. */
    val bestTheNextDay: Boolean = false,
) {
    DAYS_30_AND_31(BedikahOnOnah.REQUIRED),

    /** Day 30's is needed; day 31's is asked for, and she is permitted without it (SSH 184:9:8). */
    DAY_30_AND_ASK_ON_31(BedikahOnOnah.REMINDER_ONLY),
    DAY_30(null),

    /** One, best by day on day 31, or sooner to be permitted sooner (Am Mordechai 24, p. 123). */
    DAY_30_BEST_ON_31(null, bestTheNextDay = true),
}

/** When the bedikah on a day of onah beinonis is done. */
enum class BeinonisBedikah(
    /** How many bedikos the onah needs before she is permitted. */
    val count: Int,
) {
    /** Once on each day kept, from its day onah on; best after sunset at its end (Bneh Beisecha 11 n. 10). */
    ONCE_IN_DAY_ONAH(count = ONE_BEDIKAH),
    EACH_ONAH(count = ONE_BEDIKAH),

    /** Once, near the end of the onah kept. */
    ONCE_NEAR_END(count = ONE_BEDIKAH),

    /** Twice, at the start and at the end of the onah kept. */
    START_AND_END(count = 2),
}

/** One bedikah after an onah that needs one (SA 184:9), and after onah beinonis unless [BeinonisBedikah] asks more. */
const val ONE_BEDIKAH = 1

/** For which vestos, other than onah beinonis ([OrZaruaBeforeBeinonis]), the onah before is kept too. */
enum class OrZaruaFor {
    EVERY_VEST,
    KAVUA_ONLY,
    NONE,
}

/** An Or Zarua onah, alone, on mikvah night. */
enum class OrZaruaOnMikvahNight {
    ASK_RAV,

    /** Kept like the vest itself: mikvah night goes by [SeparationRules.vestOnahOnMikvahNight]. */
    KEPT,
    WAIVED,

    /** Waived, with a bedikah before. */
    WAIVED_AFTER_BEDIKAH,
}

/** Which onahs a sighting between sunset and nightfall sets vestos from. */
enum class BeinHashmashosSighting {
    NIGHT_ONLY,
    BOTH_ONAHS,
}

/** How a haflagah interval is counted. */
enum class HaflagahCount {
    /** Days from the day one period began to the day the next began, both counted. */
    DAYS_ONSET_TO_ONSET,

    /** Onahs from the night after the hefsek through the onah the next period began, both counted. */
    ONAHS_FROM_END_OF_FLOW,
}

/** Which earlier, longer haflagah intervals stay in effect. */
enum class HaflagahKept(
    /** The shorter intervals after it that end a longer one; null when their number does not. */
    val shorter: Int?,
) {
    /** Each until a later interval is as long or longer. */
    UNTIL_PASSED(shorter = null),

    /** Each until three shorter intervals have come after it (Bneh Beisecha 8:10). */
    AT_MOST_THREE_SHORTER(shorter = 3),

    /** Only the latest interval. */
    UPROOTED(shorter = null),
}

/** What an onah forbids beside relations; it changes only the help card. */
enum class OnahRestriction {
    /** Relations alone are forbidden: not one bed, light talk or other closeness. */
    RELATIONS_ONLY,
    AFFECTION_A_STRINGENCY,
    AFFECTION_FORBIDDEN,
    AFFECTION_PERMITTED,
}

/** When vestos stop for a pregnancy. */
enum class PregnancyStops(
    /** The day vestos stop from, by the day of the last mikvah night, or the entry if later; null from the entry. */
    val from: ((LocalDate) -> LocalDate)?,
) {
    /** From three Hebrew months after the last mikvah (Code of Jewish Family Purity, p. 75). */
    AT_THREE_MONTHS({ it.plusHebrewMonths(3) }),

    /** After ninety full days from the last mikvah night (SSH 189:33:1; DT p. פד). */
    AFTER_90_DAYS({ it.plusDays(90) }),
    WHEN_ENTERED(null),
}

/** Whether an onah of a vest kavua that passes in a pregnancy, before [PregnancyStops], counts toward uprooting it. */
enum class KavuaMissedInPregnancy {
    /** As at any other time, since she keeps it (BB 22:8 n. יח; TK 24:97). */
    COUNTS,

    /** It does not, lechumra: women do not usually see then (SSH 189:33, p. קנא; Toras Hataharah p. כב). */
    DOES_NOT_COUNT,
}

/** Vestos after a birth. */
enum class AfterBirth(
    /** A sighting in its months counts as an irregular period, and sets no vest kavua. */
    val exempt: Boolean = false,
    /** It keeps the [MonthsAfterBirth] apart from other times. */
    val hasMonths: Boolean = true,
) {
    /** No full vest kavua for 24 months, a sighting then irregular; see [KavuaWithin24Months] for one kept lechumra. */
    EXEMPT_24_MONTHS(exempt = true),

    /** They resume with the first period after the birth. */
    RESUME_WITH_FIRST_PERIOD(hasMonths = false),

    /** As [EXEMPT_24_MONTHS] while she nurses; from a "stopped nursing" entry, ordinary vestos. */
    WHILE_NURSING(exempt = true),

    /** For 24 months a vest kavua can be set that holds only within them; then her vest from before returns. */
    KAVUA_WITHIN_24_MONTHS,
}

/** The months of nursing after a birth, for [AfterBirth] (SA 189:33). */
enum class MonthsAfterBirth(
    /** The day they end, by the day of the birth. */
    val end: (LocalDate) -> LocalDate,
) {
    /** 24 Hebrew months, a leap month one of them (NG Niddah 109:6; SAH 184 s.k. 24). */
    LEAP_MONTH_COUNTED({ it.plusHebrewMonths(24) }),

    /** Two full years, so 25 months where one of them is a leap month (Shach 184:18; SSH pp. 38 to 39). */
    LEAP_MONTH_ADDED({ it.plusHebrewYears(2) }),
}

/** What of vestos she keeps after a miscarriage, until her next period. */
enum class AfterMiscarriage(
    /** After this many days, from the night of her last period's mikvah as day 1, it is like a birth ([AfterBirth]). */
    private val likeABirthAfterDays: Int?,
) {
    /** One of a date or a weekday from before it, at once: she soon sees again (SSH p. 38; Heichalei Deah pp. 60 to 61). */
    KAVUA_AT_ONCE(null),

    /** The same, but after forty days it is like a birth (NG Niddah 112:5; TK 24:101). */
    LIKE_A_BIRTH_AFTER_40_DAYS(40),
    ;

    /** Whether one on day [day] of the pregnancy is like a birth; not one on a day that is not known. */
    fun isLikeABirth(day: Int?): Boolean = day != null && likeABirthAfterDays != null && day > likeABirthAfterDays
}

/** The date of an earlier flow, once a new flow has come. */
enum class YomHachodeshAfterNewFlow {
    /** It is still kept, once. */
    KEPT_ONCE,

    /** Only the latest flow's date is kept. */
    LATEST_ONLY,
}

/** Whether a vest kavua is kept at all. */
enum class VestKavua {
    KAVUA_KEPT,

    /** None is set, by periods or by blood found on bedikos, and no other rule of [RuleGroup.KAVUA] has an effect. */
    KAVUA_NOT_KEPT,
}

/** A flow off a vest kavua, while the kavua stands. */
enum class BesideKavua {
    /** Its date and haflagah are kept beside the kavua; onah beinonis is not. */
    STRAY_KEPT,

    /**
     * As [STRAY_KEPT], and onah beinonis too: from a flow off the kavua, and from one on it when the kavua's next onah
     * is before day 30, so that it passed (SSH 184:2:11; 189:1:3; 189:15:3).
     */
    STRAY_AND_BEINONIS_KEPT,

    /** Only the kavua is kept until it is uprooted. */
    KAVUA_ONLY,
}

/** Blood found on a bedikah: a shailah about a bedikah answered niddah. */
enum class BedikahBlood(
    /** It sets vestos of its own. */
    val setsVestos: Boolean = false,
    /** Periods in a row with blood on a bedikah up to [leadOnahs] before that keep those onahs before each vest. */
    val leadPeriods: Int?,
    /** The most onahs before a flow that such a bedikah can be, and have its onah kept; null with [leadPeriods]. */
    val leadOnahs: Int?,
    /** It sets its vestos only once a flow follows it, onah beinonis too. */
    val onceFlowFollows: Boolean = false,
) {
    /** It sets no vest. */
    NO_VEST(leadPeriods = null, leadOnahs = null),

    /**
     * It sets no vest unless a flow follows: after a clean day between, both days are kept, and with none it is the
     * onset itself (SSH 184:6:4; 190:54:3 and 5).
     */
    WITH_THE_FLOW_AFTER(leadPeriods = null, leadOnahs = null, onceFlowFollows = true),

    /** It is the onset, like a sighting; a flow that follows belongs to the same period. */
    AS_A_SIGHTING(setsVestos = true, leadPeriods = null, leadOnahs = null),

    /** Once it sets no vest; after three periods that one came before, the onahs before each vest are kept. */
    AFTER_THREE(leadPeriods = LEAD_PERIODS, leadOnahs = LEAD_ONAHS),

    /** As [AFTER_THREE], and its onah is kept even once, for its date and haflagah; a flow after it sets its own. */
    KEEP_THAT_ONAH(setsVestos = true, leadPeriods = LEAD_PERIODS, leadOnahs = LEAD_ONAHS),
}

/** Three periods in a row, for [BedikahBlood] (THK 2:8). */
private const val LEAD_PERIODS = 3

/** One or two onahs before the flow, for [BedikahBlood] (THK 2:8). */
private const val LEAD_ONAHS = 2

/** Onah beinonis in the first three months of a pregnancy, when no period comes. */
enum class EarlyPregnancyBeinonis(
    /** The days kept beside onah beinonis's own, counting the last period's day as day 1. */
    vararg val alsoDays: Int,
) {
    /** Only the days of onah beinonis. */
    DAY_30,

    /** Also days 60 and 90, until vestos stop (DT p. פד). */
    DAYS_60_AND_90(60, 90),
}

/** By whose times an onah ends after a trip to another clock: also those of the place she left, where they end later. */
enum class OnahAfterTravel(
    /** The onah in which she travels goes on until it has ended in the place she left too. */
    val untilEndedInBoth: Boolean = true,
    /** Only of a vest kavua and of onah beinonis. */
    val onlyKavuaAndBeinonis: Boolean = false,
    /** Only where it had begun in the new place before she came, so the trip cut it short. */
    val onlyCutShort: Boolean = false,
    /** An interval's onah goes by the place of the sighting it is counted from too, whenever she traveled. */
    val intervalsByBoth: Boolean = false,
) {
    ONLY_WHERE_SHE_IS(untilEndedInBoth = false),
    ENDED_IN_BOTH_PLACES,
    ENDED_IN_BOTH_KAVUA_AND_BEINONIS(onlyKavuaAndBeinonis = true),
    CUT_SHORT_OR_INTERVAL(onlyCutShort = true, intervalsByBoth = true),
}

/** Rules for vestos: the onahs on which a period is expected. */
data class VestosRules(
    val onahBeinonisDays: BeinonisDays,
    val onahBeinonisSpan: VestSpan,
    val orZaruaBeforeBeinonis: OrZaruaBeforeBeinonis,
    val onahBeinonisLongCycles: LongCycles,
    val longCyclesAfterAPause: LongCyclesAfterAPause,
    val beinonisBedikahDays: BeinonisBedikahDays,
    val beinonisBedikah: BeinonisBedikah,
    val reminderBedikahUntil: ReminderBedikahUntil,
    val orZaruaFor: OrZaruaFor,
    /** The Or Zarua onah before a yom hachodesh carried a month and a longer interval still pending. */
    val orZaruaCarriedOver: Kept,
    val orZaruaOnMikvahNight: OrZaruaOnMikvahNight,
    val beinHashmashosSighting: BeinHashmashosSighting,
    val haflagahCount: HaflagahCount,
    val haflagahKept: HaflagahKept,
    val equalOnahs: EqualOnahs,
    /** A yom hachodesh that fell during a later flow, carried a month. */
    val yomHachodeshDuringFlow: Kept,
    val yomHachodeshMissingDay: MissingMonthDay,
    val onahRestriction: OnahRestriction,
    val pregnancyStops: PregnancyStops,
    val kavuaMissedInPregnancy: KavuaMissedInPregnancy,
    val afterBirth: AfterBirth,
    val monthsAfterBirth: MonthsAfterBirth,
    val afterMiscarriage: AfterMiscarriage,
    val yomHachodeshAfterNewFlow: YomHachodeshAfterNewFlow,
    val vestKavua: VestKavua,
    val besideKavua: BesideKavua,
    val bedikahBlood: BedikahBlood,
    val beinonisInEarlyPregnancy: EarlyPregnancyBeinonis,
    val day31Alone: Day31Alone,
    val kavuaUprooting: KavuaUprooting,
    val weekdayVest: WeekdayVest,
    val sirugVest: SirugVest,
    val stepPastTheMonth: StepPastTheMonth,
    val kavuaPastShortMonth: KavuaPastShortMonth,
    val roshChodeshVest: RoshChodeshVest,
    val kavuaWithin24Months: KavuaWithin24Months,
    val findingsSetAVest: FindingsSetAVest,
    /** A yom hachodesh that comes sooner or later after a period than she has ever seen. */
    val outsideHerCycles: Kept,
    val kavuaAfterChanges: KavuaAfterChanges,
    val kavuaWithNoPeriod: KavuaWithNoPeriod,
    val onahAfterTravel: OnahAfterTravel,
)

/** Where an onah's separation begins and ends. */
enum class OnahEdges(
    /** The day onah begins at dawn rather than sunrise. */
    val dayFromDawn: Boolean = false,
    /** The day onah ends at nightfall rather than sunset. */
    val dayToNightfall: Boolean = false,
) {
    SUNRISE_AND_SUNSET,

    /** The day onah from dawn to nightfall, the night onah from sunset to sunrise: stringent both ways. */
    DAWN_AND_NIGHTFALL(dayFromDawn = true, dayToNightfall = true),

    /** The day onah from sunrise to nightfall, the night onah from sunset to sunrise. */
    SUNRISE_TO_NIGHTFALL(dayToNightfall = true),
}

/** The times an onah is kept, where the poskim differ; the times themselves are in the zmanim table. */
data class OnahTimes(
    val edges: OnahEdges,
    /** The Aviasaf: an onah shorter than [TWELVE_HOURS] is widened to them, half the shortfall at each end. */
    val twelveHours: Kept,
) {
    companion object {
        /** The Aviasaf's least length of an onah (Shach 184:7). */
        val TWELVE_HOURS = 12.hours
    }
}
