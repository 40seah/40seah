package app.fortyseah.engine.rules

import app.fortyseah.engine.time.TimeRules
import kotlin.time.Duration.Companion.hours

/**
 * Every rule the engine counts by, with no defaults, so every root preset names every value: the rules where poskim
 * differ (ADR 0041), sourced under docs/presets/, and in [fixed] the numbers no single option owns (ADR 0075).
 */
data class HalachicSettings(
    val preset: PresetId,
    /** The named preset Custom was started from, shown on its page; a named preset is its own base. */
    val base: PresetId = if (preset == PresetId.CUSTOM) PresetId.DEFAULT else preset,
    val time: TimeRules = TimeRules(),
    val separation: SeparationRules,
    val vestos: VestosRules,
    val onahTimes: OnahTimes,
    /** The values no preset differs on yet, kept off the Custom page and not stored (ADR 0075). */
    val fixed: FixedRules,
    /**
     * The user's answers to suggested kavua patterns. They are hers, not the preset's: stored beside the rules
     * (not by [SettingsCodec]) and kept whatever the preset, so the engine gets every input in one value.
     */
    val kavuaDecisions: List<KavuaDecision> = emptyList(),
) {
    init {
        require(base != PresetId.CUSTOM) { "Custom starts from a named preset" }
    }

    /** Only Custom can be edited; a named preset is fixed so that it means the same on every phone. */
    val isEditable: Boolean get() = preset == PresetId.CUSTOM
}

/**
 * The presets the user can choose. More (Chabad, Belz) are added as more values with their tests; each new one is
 * listed as a preset and as a base for Custom while its [offered] flag is on, with no other change.
 */
enum class PresetId(
    val key: String,
    /** The root preset a child is a `copy()` of, with its overrides (ADR 0041); null for a root. */
    val root: PresetId? = null,
    /** Whether the Minhag card and Custom's "Start from" list it; a hidden one still works on a phone that has it. */
    val offered: Boolean = true,
) {
    CHASSIDISH("chassidish"),
    SHULCHAN_ARUCH("shulchan-aruch", offered = false),
    OVADIA_YOSEF("ovadia-yosef", SHULCHAN_ARUCH),
    MORDECHAI_ELIYAHU("mordechai-eliyahu", SHULCHAN_ARUCH, offered = false),
    CUSTOM("custom"),
    ;

    companion object {
        /** The preset of a new phone, and the base of a stored Custom that has none. */
        val DEFAULT = CHASSIDISH

        /** The named presets, which Custom can start from; its page offers [choices] of them. */
        val bases: List<PresetId> get() = entries - CUSTOM

        /** The presets of [among] that are offered, and [current] even if hidden, so a phone on it sees it marked. */
        fun choices(
            among: List<PresetId>,
            current: PresetId,
        ): List<PresetId> = among.filter { it.offered || it == current }

        /** The preset Chassidish replaced (ADR 0028). Phones, backups and exports may still hold its key. */
        private const val STANDARD_ASHKENAZI = "standard-ashkenazi"

        /** The preset stored as [key], or null for one this version does not know. */
        fun ofOrNull(key: String): PresetId? =
            if (key == STANDARD_ASHKENAZI) CHASSIDISH else entries.firstOrNull { it.key == key }

        fun of(key: String): PresetId = ofOrNull(key) ?: throw IllegalArgumentException("Unknown preset: $key")
    }
}

object Presets {
    /** Set true once a rav has reviewed the presets: the testing notice then disappears everywhere. */
    const val REVIEWED_BY_RAV = false

    /** Chassidish, after Bneh Beisecha: every value is named, with its source in docs/presets/chassidish.md. */
    val chassidish: HalachicSettings =
        HalachicSettings(
            preset = PresetId.CHASSIDISH,
            separation =
                SeparationRules(
                    mikvahNightAfterRestDay = MikvahNightAfterRestDay.PREPARE_BEFORE,
                    vestOnahOnMikvahNight = VestOnahOnMikvahNight.MOVES,
                    day31OnMikvahNight = AskOrWaive.ASK_RAV,
                    tishaBavPutOff = TishaBavPutOff.MOVES,
                    hefsekEarliestDay = HefsekEarliestDay.DAY_5,
                    sightingAfterSunset = SightingAfterSunset.EARLIER_DAY,
                ),
            vestos =
                VestosRules(
                    onahBeinonisDays = BeinonisDays.DAYS_30_AND_31,
                    onahBeinonisSpan = VestSpan.NIGHT_AND_DAY,
                    orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.NEVER,
                    onahBeinonisLongCycles = LongCycles.ALWAYS_KEPT,
                    beinonisBedikahDays = BeinonisBedikahDays.DAYS_30_AND_31,
                    beinonisBedikah = BeinonisBedikah.ONCE_IN_DAY_ONAH,
                    orZaruaFor = OrZaruaFor.EVERY_VEST,
                    orZaruaCarriedOver = Kept.KEPT,
                    orZaruaOnMikvahNight = OrZaruaOnMikvahNight.ASK_RAV,
                    beinHashmashosSighting = BeinHashmashosSighting.NIGHT_ONLY,
                    haflagahCount = HaflagahCount.DAYS_ONSET_TO_ONSET,
                    haflagahKept = HaflagahKept.UNTIL_PASSED,
                    yomHachodeshDuringFlow = Kept.KEPT,
                    yomHachodeshMissingDay = MissingMonthDay.BOTH_AND_NEXT_30TH,
                    onahRestriction = OnahRestriction.AFFECTION_A_STRINGENCY,
                    pregnancyStops = PregnancyStops.AT_THREE_MONTHS,
                    afterBirth = AfterBirth.EXEMPT_24_MONTHS,
                    kavuaActivation = KavuaActivation.AUTOMATIC_SIMPLE,
                    yomHachodeshAfterNewFlow = YomHachodeshAfterNewFlow.KEPT_ONCE,
                    besideKavua = BesideKavua.STRAY_KEPT,
                    bedikahBlood = BedikahBlood.NO_VEST,
                    beinonisInEarlyPregnancy = EarlyPregnancyBeinonis.DAY_30,
                ),
            onahTimes =
                OnahTimes(
                    edges = OnahEdges.SUNRISE_AND_SUNSET,
                    twelveHours = Kept.NOT_KEPT,
                ),
            fixed = FixedRules.SHARED,
        )

    /** The Shulchan Aruch with the Beis Yosef, the root of the Sephardi presets (docs/presets/shulchan-aruch.md). */
    val shulchanAruch: HalachicSettings =
        HalachicSettings(
            preset = PresetId.SHULCHAN_ARUCH,
            separation =
                SeparationRules(
                    mikvahNightAfterRestDay = MikvahNightAfterRestDay.PREPARE_THAT_NIGHT,
                    vestOnahOnMikvahNight = VestOnahOnMikvahNight.MOVES,
                    day31OnMikvahNight = AskOrWaive.WAIVED,
                    tishaBavPutOff = TishaBavPutOff.MOVES,
                    hefsekEarliestDay = HefsekEarliestDay.DAY_4,
                    sightingAfterSunset = SightingAfterSunset.LATER_DAY,
                ),
            vestos =
                VestosRules(
                    onahBeinonisDays = BeinonisDays.DAY_30,
                    onahBeinonisSpan = VestSpan.SIGHTING_ONAH,
                    orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.NEVER,
                    onahBeinonisLongCycles = LongCycles.ALWAYS_KEPT,
                    beinonisBedikahDays = BeinonisBedikahDays.DAY_30,
                    beinonisBedikah = BeinonisBedikah.ONCE_NEAR_END,
                    orZaruaFor = OrZaruaFor.NONE,
                    orZaruaCarriedOver = Kept.NOT_KEPT,
                    orZaruaOnMikvahNight = OrZaruaOnMikvahNight.WAIVED,
                    beinHashmashosSighting = BeinHashmashosSighting.NIGHT_ONLY,
                    haflagahCount = HaflagahCount.DAYS_ONSET_TO_ONSET,
                    haflagahKept = HaflagahKept.UPROOTED,
                    yomHachodeshDuringFlow = Kept.NOT_KEPT,
                    yomHachodeshMissingDay = MissingMonthDay.FIRST_OF_FOLLOWING_MONTH,
                    onahRestriction = OnahRestriction.RELATIONS_ONLY,
                    pregnancyStops = PregnancyStops.AT_THREE_MONTHS,
                    afterBirth = AfterBirth.EXEMPT_24_MONTHS,
                    kavuaActivation = KavuaActivation.AUTOMATIC_SIMPLE,
                    yomHachodeshAfterNewFlow = YomHachodeshAfterNewFlow.KEPT_ONCE,
                    besideKavua = BesideKavua.STRAY_KEPT,
                    bedikahBlood = BedikahBlood.AS_A_SIGHTING,
                    beinonisInEarlyPregnancy = EarlyPregnancyBeinonis.DAY_30,
                ),
            onahTimes =
                OnahTimes(
                    edges = OnahEdges.SUNRISE_AND_SUNSET,
                    twelveHours = Kept.NOT_KEPT,
                ),
            fixed = FixedRules.SHARED,
        )

    /** R. Ovadia Yosef: the root with the overrides in docs/presets/ovadia-yosef.md. */
    val ovadiaYosef: HalachicSettings =
        child(
            PresetId.OVADIA_YOSEF,
            { it.copy(vestOnahOnMikvahNight = VestOnahOnMikvahNight.KAVUA_APART_OTHERS_STAY) },
        ) {
            it.copy(
                onahBeinonisLongCycles = LongCycles.AFTER_THREE_PAST_30,
                yomHachodeshAfterNewFlow = YomHachodeshAfterNewFlow.LATEST_ONLY,
                onahRestriction = OnahRestriction.AFFECTION_PERMITTED,
                afterBirth = AfterBirth.WHILE_NURSING,
                bedikahBlood = BedikahBlood.AFTER_THREE,
            )
        }

    /** R. Mordechai Eliyahu: the root with the overrides in docs/presets/mordechai-eliyahu.md. */
    val mordechaiEliyahu: HalachicSettings =
        child(
            PresetId.MORDECHAI_ELIYAHU,
            {
                it.copy(
                    vestOnahOnMikvahNight = VestOnahOnMikvahNight.ASK_RAV,
                    hefsekEarliestDay = HefsekEarliestDay.DAY_5,
                )
            },
        ) {
            it.copy(
                orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.ALWAYS,
                onahBeinonisLongCycles = LongCycles.THREE_AWAY_HAFLAGAH_ONLY,
                beinonisBedikah = BeinonisBedikah.START_AND_END,
                orZaruaFor = OrZaruaFor.KAVUA_ONLY,
                orZaruaOnMikvahNight = OrZaruaOnMikvahNight.WAIVED_AFTER_BEDIKAH,
                onahRestriction = OnahRestriction.AFFECTION_PERMITTED,
                afterBirth = AfterBirth.KAVUA_WITHIN_24_MONTHS,
                bedikahBlood = BedikahBlood.NO_VEST,
                beinonisInEarlyPregnancy = EarlyPregnancyBeinonis.DAYS_60_AND_90,
            )
        }

    /** The child preset [id]: its root's values with only the [separation] and [vestos] it overrides (ADR 0041). */
    private fun child(
        id: PresetId,
        separation: (SeparationRules) -> SeparationRules,
        vestos: (VestosRules) -> VestosRules,
    ): HalachicSettings =
        of(checkNotNull(id.root)).let {
            it.copy(preset = id, base = id, separation = separation(it.separation), vestos = vestos(it.vestos))
        }

    /** Custom starts as a copy of the named preset [base] with every value open. */
    fun custom(base: PresetId = PresetId.DEFAULT): HalachicSettings =
        of(base).copy(preset = PresetId.CUSTOM, base = base)

    /** The fixed values of a named preset; Custom has none of its own and starts from its base. */
    fun of(id: PresetId): HalachicSettings =
        when (id) {
            PresetId.CHASSIDISH -> chassidish
            PresetId.SHULCHAN_ARUCH -> shulchanAruch
            PresetId.OVADIA_YOSEF -> ovadiaYosef
            PresetId.MORDECHAI_ELIYAHU -> mordechaiEliyahu
            PresetId.CUSTOM -> custom()
        }
}

/** Whether a rule that some keep and others do not is kept. */
enum class Kept {
    KEPT,
    NOT_KEPT,
}

/** Whether a question about an onah on mikvah night is shown, or the onah is waived there. */
enum class AskOrWaive {
    /** Mikvah night stays, with a note to ask a rav. */
    ASK_RAV,
    WAIVED,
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

/** When mikvah night falls in a vest's own onah, or on the night of day 30. */
enum class VestOnahOnMikvahNight(
    val note: FlagKind,
    val kavuaOnly: Boolean = false,
) {
    /** It moves to the next night without one, with a note that a rav can be asked. */
    MOVES(FlagKind.VEST_ON_MIKVAH_NIGHT),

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

/** The day a sighting after sunset counts as for the days before the hefsek; vestos count it as night. */
enum class SightingAfterSunset {
    /** The day before, until Rabbeinu Tam's bein hashmashos; in it, the day after, with a note to ask a rav. */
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
    val vestOnahOnMikvahNight: VestOnahOnMikvahNight,
    /** The night of day 31 on mikvah night. */
    val day31OnMikvahNight: AskOrWaive,
    val tishaBavPutOff: TishaBavPutOff,
    val hefsekEarliestDay: HefsekEarliestDay,
    val sightingAfterSunset: SightingAfterSunset,
)

/** Whether a vest kavua is set by itself or only when the user accepts it. */
enum class KavuaActivation {
    /**
     * A fixed interval or a fixed day of the month is set by itself when the pattern repeats; every other kind is
     * offered as a suggestion.
     */
    AUTOMATIC_SIMPLE,

    /** Every pattern, the simple ones too, is only a suggestion until the user accepts it with her rav. */
    CONFIRM_ALL,
}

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

/** Whether the onah before onah beinonis is kept too: the day of day 29 when the night of day 30 is kept. */
enum class OrZaruaBeforeBeinonis {
    NEVER,
    AFTER_NIGHT_ONSET,
    ALWAYS,
}

/** When a woman whose cycles are long stops keeping onah beinonis. */
enum class LongCycles(
    /** The latest cycles in a row it looks at; null when nothing sets onah beinonis aside. */
    val cycles: Int?,
    /** The least days from day 30 that each of them began, all on one side; null where a day they pass decides. */
    val daysAway: Int?,
) {
    /** Always kept; only a vest kavua exempts. */
    ALWAYS_KEPT(cycles = null, daysAway = null),

    /** After three periods in a row that began after day 31, until three in a row begin on day 31 or earlier. */
    AFTER_THREE_LONG(cycles = IN_A_ROW, daysAway = null),

    /** After three periods in a row that began on day 31 or later, until three in a row begin by day 30. */
    AFTER_THREE_PAST_30(cycles = IN_A_ROW, daysAway = null),

    /** When her last three periods all began two or more days away from day 30, on the same side. */
    TWO_DAYS_AWAY(cycles = IN_A_ROW, daysAway = DAYS_FROM_DAY_30),

    /** As [TWO_DAYS_AWAY], over three cycles, and yom hachodesh is not kept either: only the haflagah. */
    THREE_AWAY_HAFLAGAH_ONLY(cycles = IN_A_ROW, daysAway = DAYS_FROM_DAY_30),
}

/** Three cycles in a row, for [LongCycles] (Igros Moshe YD 3:46; YT 189:1; DT p. סז). */
private const val IN_A_ROW = 3

/** Two days or more from day 30, for [LongCycles] (DT p. סז). */
private const val DAYS_FROM_DAY_30 = 2

/** Which days of onah beinonis need a bedikah. */
enum class BeinonisBedikahDays {
    DAYS_30_AND_31,
    DAY_30,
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
    /** Each until a period passes it. */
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
    /** The Hebrew months after the last mikvah from which vestos stop, or the entry if later; null from the entry. */
    val months: Int?,
) {
    /** From three Hebrew months after the last mikvah, or the entry if later (Code of Jewish Family Purity, p. 75). */
    AT_THREE_MONTHS(months = 3),
    WHEN_ENTERED(months = null),
}

/** Vestos after a birth. */
enum class AfterBirth(
    /** A sighting in its [months] counts as an irregular period, and sets no vest kavua. */
    val exempt: Boolean = false,
    /** The Hebrew months after a birth that this option keeps apart; null when it keeps none. */
    val months: Int?,
) {
    /** No vest kavua for 24 months; a sighting then counts as an irregular period. */
    EXEMPT_24_MONTHS(exempt = true, months = NURSING_MONTHS),

    /** They resume with the first period after the birth. */
    RESUME_WITH_FIRST_PERIOD(months = null),

    /** As [EXEMPT_24_MONTHS] while she nurses; from a "stopped nursing" entry, ordinary vestos. */
    WHILE_NURSING(exempt = true, months = NURSING_MONTHS),

    /** For 24 months a vest kavua can be set that holds only within them; then her vest from before returns. */
    KAVUA_WITHIN_24_MONTHS(months = NURSING_MONTHS),
}

/** The 24 Hebrew months of nursing after a birth, for [AfterBirth] (SA 189:33). */
private const val NURSING_MONTHS = 24

/** The date of an earlier flow, once a new flow has come. */
enum class YomHachodeshAfterNewFlow {
    /** It is still kept, once. */
    KEPT_ONCE,

    /** Only the latest flow's date is kept. */
    LATEST_ONLY,
}

/** A flow off a vest kavua, while the kavua stands. */
enum class BesideKavua {
    /** Its date and haflagah are kept beside the kavua; onah beinonis is not. */
    STRAY_KEPT,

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
) {
    /** It sets no vest. */
    NO_VEST(leadPeriods = null, leadOnahs = null),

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

    /** Also days 60 and 90, until vestos stop at three months (DT p. פד). */
    DAYS_60_AND_90(60, 90),
}

/** Rules for vestos: the onahs on which a period is expected. */
data class VestosRules(
    val onahBeinonisDays: BeinonisDays,
    val onahBeinonisSpan: VestSpan,
    val orZaruaBeforeBeinonis: OrZaruaBeforeBeinonis,
    val onahBeinonisLongCycles: LongCycles,
    val beinonisBedikahDays: BeinonisBedikahDays,
    val beinonisBedikah: BeinonisBedikah,
    val orZaruaFor: OrZaruaFor,
    /** The Or Zarua onah before a yom hachodesh carried a month and a longer interval still pending. */
    val orZaruaCarriedOver: Kept,
    val orZaruaOnMikvahNight: OrZaruaOnMikvahNight,
    val beinHashmashosSighting: BeinHashmashosSighting,
    val haflagahCount: HaflagahCount,
    val haflagahKept: HaflagahKept,
    /** A yom hachodesh that fell during a later flow, carried a month. */
    val yomHachodeshDuringFlow: Kept,
    val yomHachodeshMissingDay: MissingMonthDay,
    val onahRestriction: OnahRestriction,
    val pregnancyStops: PregnancyStops,
    val afterBirth: AfterBirth,
    /** How a vest kavua is set; patterns it does not set by itself are always offered to accept or ignore. */
    val kavuaActivation: KavuaActivation,
    val yomHachodeshAfterNewFlow: YomHachodeshAfterNewFlow,
    val besideKavua: BesideKavua,
    val bedikahBlood: BedikahBlood,
    val beinonisInEarlyPregnancy: EarlyPregnancyBeinonis,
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
