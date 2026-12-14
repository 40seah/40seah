package app.fortyseah.engine.rules

import app.fortyseah.engine.time.TimeRules

/**
 * Every halachic rule the engine follows. A preset is one bundle of these values; Custom is a copy that the user
 * can change, value by value, with their rav. The engine reads nothing else, so changing a rule never needs a code
 * change: see [SettingsCodec] for the stored form, one key per setting.
 *
 * Defaults are the Chassidish preset's: our reading of the Code of Jewish Family Purity, to be confirmed by a rav (ADR
 * 0028 has the page for each value).
 */
data class HalachicSettings(
    val preset: PresetId = PresetId.CHASSIDISH,
    val time: TimeRules = TimeRules(),
    val separation: SeparationRules = SeparationRules(),
    val vestos: VestosRules = VestosRules(),
    /**
     * The user's answers to suggested kavua patterns. They are hers, not the preset's: stored beside the rules
     * (not by [SettingsCodec]) and kept whatever the preset, so the engine gets every input in one value.
     */
    val kavuaDecisions: List<KavuaDecision> = emptyList(),
) {
    /** Only Custom can be edited; a named preset is fixed so that it means the same on every phone. */
    val isEditable: Boolean get() = preset == PresetId.CUSTOM
}

/** The presets the user can choose. More (Sephardi, Chabad, Belz) are added as more values with their tests. */
enum class PresetId(
    val key: String,
) {
    CHASSIDISH("chassidish"),
    CUSTOM("custom"),
    ;

    companion object {
        /** The preset Chassidish replaced (ADR 0028). Phones, backups and exports may still hold its key. */
        private const val STANDARD_ASHKENAZI = "standard-ashkenazi"

        fun of(key: String): PresetId =
            if (key == STANDARD_ASHKENAZI) {
                CHASSIDISH
            } else {
                entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown preset: $key")
            }
    }
}

/** The presets' values. */
object Presets {
    /** Chassidish: the class defaults, gathered here so the preset reads as one list. Its source is ADR 0028. */
    val chassidish: HalachicSettings =
        HalachicSettings(
            preset = PresetId.CHASSIDISH,
            time = TimeRules(),
            separation = SeparationRules(),
            vestos = VestosRules(),
        )

    /** Custom starts as a copy of [base] with every value open. */
    fun custom(base: HalachicSettings = chassidish): HalachicSettings = base.copy(preset = PresetId.CUSTOM)

    /** The fixed values of a named preset; Custom has none of its own and starts from Chassidish. */
    fun of(id: PresetId): HalachicSettings =
        when (id) {
            PresetId.CHASSIDISH -> chassidish
            PresetId.CUSTOM -> custom()
        }
}

/** When the hefsek must be done by on its day. */
enum class HefsekDeadline {
    SUNSET,

    /** Sunset, but candle lighting on a day before Shabbos or Yom Tov. */
    SUNSET_OR_CANDLE_LIGHTING,
}

/** What happens when mikvah night falls on Yom Kippur or Tisha B'Av. */
enum class MikvahNightOnFast {
    /** Flagged as a question for a rav; the date is not changed. */
    FLAG,

    /** Moved to the next night, with a note on the day (the default, decided 13 December 2026). */
    NEXT_NIGHT,
}

/**
 * What happens when mikvah night is the night after Shabbos or Yom Tov (Code of Jewish Family Purity, pp. 41 to
 * 42).
 */
enum class MikvahNightAfterRestDay {
    /** It stays, and she prepares on the eve of Shabbos or Yom Tov, in daylight. */
    PREPARE_BEFORE,

    /** Some communities move it to the next night, with a note on the day. */
    NEXT_NIGHT,
}

/** Rules for the niddah days, the hefsek, the seven days and the mikvah. */
data class SeparationRules(
    /**
     * The hefsek can be done on this day at the earliest, counting the day of the sighting as day 1. With 5, a
     * sighting on Sunday allows a hefsek on Thursday before the deadline.
     */
    val minimumDaysBeforeHefsek: Int = 5,
    /** The same minimum after a sighting during the seven days or before the mikvah; 1 means the same day. */
    val minimumDaysAfterRestart: Int = 1,
    /**
     * The same minimum after a shailah asked while permitted, such as a stain, is answered niddah. The full minimum
     * until a rav says otherwise (spec, open questions).
     */
    val minimumDaysAfterShailah: Int = 5,
    val hefsekDeadline: HefsekDeadline = HefsekDeadline.SUNSET_OR_CANDLE_LIGHTING,
    /**
     * Bedikos a day during the seven days, for reminders only: they never change a calculation. At most two, morning
     * and before sunset (Shulchan Aruch, Yoreh De'ah 196:4); fewer only when a rav allows it.
     */
    val bedikosPerDay: Int = 2,
    /**
     * Past periods are often entered as sightings alone. A sighting this many days or more after a period began,
     * with no hefsek or mikvah entered in between, starts a new period and is flagged as missing entries, rather
     * than being read as part of a flow that lasted weeks. 0 turns this off.
     */
    val missingEntriesAfterDays: Int = 14,
    /** A shailah answered "niddah" starts vestos of its own, like a sighting. */
    val shailahNiddahSetsVestos: Boolean = false,
    val mikvahNightOnFast: MikvahNightOnFast = MikvahNightOnFast.NEXT_NIGHT,
    val mikvahNightAfterRestDay: MikvahNightAfterRestDay = MikvahNightAfterRestDay.PREPARE_BEFORE,
    /**
     * A shailah asked while permitted, such as a stain, keeps her separated until the rav answers (Code of Jewish
     * Family Purity, p. 24). Off, the app makes no ruling while it waits.
     */
    val separatedWhileShailahPending: Boolean = true,
    /**
     * Today warns, the day after it, when day 1 or day 7 of the seven days had no bedikah recorded, a question for a
     * rav (Code of Jewish Family Purity, pp. 32 to 33). Never with no bedikos a day.
     */
    val warnMissingBedikah: Boolean = true,
) {
    init {
        require(minimumDaysBeforeHefsek in MINIMUM_DAYS) { "Minimum days before the hefsek must be 1 to 12" }
        require(minimumDaysAfterRestart in MINIMUM_DAYS) { "Minimum days after a restart must be 1 to 12" }
        require(minimumDaysAfterShailah in MINIMUM_DAYS) { "Minimum days after a shailah must be 1 to 12" }
        require(bedikosPerDay in BEDIKOS_PER_DAY) { "Bedikos a day must be 0 to 2" }
        require(missingEntriesAfterDays in MISSING_ENTRIES_DAYS) { "Missing-entries days must be 0 to 60" }
    }

    /**
     * Checks the rules that depend on each other. Not in `init`: decoding sets the rules one at a time, so they
     * only fit together once all are set. [SettingsCodec] calls it after decoding and after each change.
     */
    fun requireConsistent() {
        val longestWait = maxOf(minimumDaysBeforeHefsek, minimumDaysAfterRestart, minimumDaysAfterShailah)
        require(missingEntriesAfterDays == 0 || missingEntriesAfterDays >= longestWait + 7) {
            "Missing-entries days must be 0 or at least the longest minimum days plus seven"
        }
    }

    /** The allowed values, checked here and offered by the settings cards. */
    companion object {
        val MINIMUM_DAYS = 1..12
        val BEDIKOS_PER_DAY = 0..2
        val MISSING_ENTRIES_DAYS = 0..60
    }
}

/** How much of a veses day is kept: used for onah beinonis (day 30, day 31) and yom hachodesh. */
enum class OnahBeinonisSpan {
    /** The onah of the sighting (night or day) on that day. */
    ONAH,

    /** Both onahs of that day, a full 24 hours from sunset to sunset. */
    FULL_DAY,
}

/** When a woman whose cycles are always long stops keeping onah beinonis. */
enum class LongCycles {
    /** She always keeps it (the plain reading of the Shach). */
    NEVER,

    /**
     * After three periods in a row that began after day 31 she is exempt, until three in a row begin on day 31
     * or earlier (Yoatzot Halacha).
     */
    AFTER_THREE_LONG,

    /**
     * When her last three periods all began two or more days away from day 30, on the same side (Darchei Tahara
     * 7:19, after Taharas Yisrael). One day away is not enough.
     */
    TWO_DAYS_AWAY,
}

/** How a haflagah interval is counted. */
enum class HaflagahCount {
    /** Days from the day one period began to the day the next began, both counted (general practice). */
    DAYS_ONSET_TO_ONSET,

    /**
     * Onahs from the night after the hefsek through the onah the next period began, both counted, and the same
     * number again from the night after the new hefsek (Chabad, after Shulchan Aruch Harav). Needs the hefsek.
     */
    ONAHS_HEFSEK_TO_ONSET,
}

/** Yom hachodesh whose date fell while she was already niddah from a later period, before its hefsek. */
enum class HachodeshDuringFlow {
    /** Uprooted: only the newest date is kept. */
    NOT_CARRIED,

    /** Never tested, so it is kept once more on the same date the next month. */
    CARRIED,
}

/** Which vestos get an or zarua onah before them. */
enum class OrZaruaFor {
    EVERY_VESES,

    /** Only a veses kavua. */
    KAVUA_ONLY,
}

/** Whether a veses kavua is set by itself or only when the user accepts it. */
enum class KavuaActivation {
    /**
     * A fixed interval or a fixed day of the month is set by itself when the pattern repeats; every other kind is
     * offered as a suggestion.
     */
    AUTOMATIC_SIMPLE,

    /** Every pattern, the simple ones too, is only a suggestion until the user accepts it with her rav. */
    CONFIRM_ALL,
}

/** What a bedikah after the onah of a vest does, from the least to the most. */
enum class BedikahOnOnah {
    /** None is asked for. */
    NONE,

    /** A reminder only, for the day after the onah; it never changes the status. */
    REMINDER_ONLY,

    /**
     * Needed: until one is recorded, she stays separated (SA 184:9 with the Rema). The default after onah beinonis
     * and a vest kavua, decided 13 December 2026, since in doubt the stricter rule applies.
     */
    REQUIRED,
}

/** When vestos stop for a pregnancy. */
enum class PregnancyStops {
    /** From the pregnancy entry. */
    WHEN_ENTERED,

    /** From three months (90 days after the last mikvah), or the entry if later. */
    AT_THREE_MONTHS,
}

/** Vestos after a birth. */
enum class AfterBirth {
    /** They resume with the first period after the birth. */
    RESUME_WITH_FIRST_PERIOD,

    /** Nursing: none for 24 months after the birth, then from the first period after that. */
    EXEMPT_24_MONTHS,
}

/** Which haflagah intervals stay in effect for a veses that is not fixed. */
enum class HaflagahKept {
    /** Only the interval between the last two periods. */
    LAST_INTERVAL,

    /**
     * Also every earlier interval longer than the latest one, until a period passes it with no sighting on its
     * day. A shorter interval never uproots a longer one, because the longer one's day was never reached.
     */
    UNTIL_PASSED,
}

/** What yom hachodesh does when next month has no such date (a sighting on the 30th, then a 29-day month). */
enum class MissingMonthDay {
    /** No yom hachodesh that month. */
    SKIP,

    /** The 1st of the following month (the day after the 29th), which is Rosh Chodesh. */
    FIRST_OF_FOLLOWING_MONTH,

    /** The 29th, the last day of that month. */
    LAST_OF_MONTH,

    /** Both the 29th and the 1st. */
    BOTH,
}

/** How a sighting between sunset and nightfall is counted for vestos. */
enum class BeinHashmashosSighting {
    /** By the time rules alone: with the night starting at sunset, it is the next day's night onah. */
    AS_CLASSIFIED,

    /** Vestos are kept from both onahs it could belong to: the previous day onah and the night onah. */
    BOTH_ONAHS,
}

/** What a sighting sets while vestos are stopped for a pregnancy or after a birth. */
enum class SightingWhileStopped {
    NO_VESTOS,

    /** The vestos of an irregular period, which never count toward a vest kavua. */
    IRREGULAR_VESTOS,
}

/** What is not permitted during an onah. The engine only reports it; the day card's wording follows it. */
enum class OnahRestriction {
    RELATIONS,
    RELATIONS_AND_AFFECTION,
}

/** Rules for vestos: the onahs on which a period is expected. */
data class VestosRules(
    /** Onah beinonis, counting the day of the sighting as day 1. Off turns off every day below. */
    val onahBeinonis: Boolean = true,
    /** Day 30 (the plain Shulchan Aruch). */
    val onahBeinonisDay30: Boolean = true,
    /** Also day 31 (the Chavas Daas), as a stringency. */
    val onahBeinonisDay31: Boolean = true,
    /** The same Hebrew date next month (the Shach), whether that is day 30 or 31. */
    val onahBeinonisOnDate: Boolean = false,
    /** How much of day 30 (and of the date of the month) is kept. */
    val onahBeinonisSpan: OnahBeinonisSpan = OnahBeinonisSpan.ONAH,
    /** How much of day 31 is kept. */
    val onahBeinonisDay31Span: OnahBeinonisSpan = OnahBeinonisSpan.ONAH,
    val onahBeinonisLongCycles: LongCycles = LongCycles.NEVER,
    val haflagah: Boolean = true,
    val haflagahCount: HaflagahCount = HaflagahCount.DAYS_ONSET_TO_ONSET,
    val haflagahKept: HaflagahKept = HaflagahKept.UNTIL_PASSED,
    val yomHachodesh: Boolean = true,
    val yomHachodeshSpan: OnahBeinonisSpan = OnahBeinonisSpan.ONAH,
    val yomHachodeshMissingDay: MissingMonthDay = MissingMonthDay.FIRST_OF_FOLLOWING_MONTH,
    /** Code of Jewish Family Purity, pp. 85 and 91. */
    val yomHachodeshDuringFlow: HachodeshDuringFlow = HachodeshDuringFlow.CARRIED,
    /** The onah before each veses is kept too. */
    val orZarua: Boolean = true,
    val orZaruaFor: OrZaruaFor = OrZaruaFor.EVERY_VESES,
    /** Whether onah beinonis on day 30 (and the date of the month) gets an or zarua. */
    val orZaruaBeforeBeinonis: Boolean = true,
    /** Whether day 31, itself a stringency, gets an or zarua as well (Code of Jewish Family Purity, p. 79). */
    val orZaruaOnDay31: Boolean = true,
    /** An or zarua onah that falls on mikvah night gives way, with a bedikah first, and is not flagged. */
    val orZaruaWaivedOnMikvahNight: Boolean = false,
    /** Veses kavua: fixed patterns. Off turns off every kind, suggestions too. */
    val vesesKavua: Boolean = true,
    val kavuaActivation: KavuaActivation = KavuaActivation.AUTOMATIC_SIMPLE,
    /** Offer patterns that look like a veses kavua for the user to accept or ignore. */
    val suggestKavua: Boolean = true,
    /** Matching times that fix a veses: three intervals in a row, or three months in a row. */
    val kavuaMatches: Int = 3,
    /** Times a fixed veses passes with no sighting before it is uprooted. */
    val kavuaUprootMisses: Int = 3,
    /** A fixed veses must also fall in the same onah (night or day) each time. */
    val kavuaSameOnah: Boolean = true,
    /**
     * For a fixed interval, the first of the sightings (the one the first interval is counted from) must be in the
     * same onah too. Off follows the Noda BiYehuda and Chazon Ish as cited by Luach.
     */
    val kavuaFirstSightingSameOnah: Boolean = false,
    /** A stepping date (dilug yom hachodesh) carries on past the end of the month into the next. */
    val dilugCrossesMonth: Boolean = true,
    /**
     * Keep onah beinonis while a veses kavua is in effect. This is the starting value of each kavua's own switch;
     * the user can change it kavua by kavua.
     */
    val onahBeinonisWithKavua: Boolean = false,
    val beinHashmashosSighting: BeinHashmashosSighting = BeinHashmashosSighting.BOTH_ONAHS,
    /** A sighting during the seven days (or before the mikvah) starts vestos of its own. */
    val sightingInSevenDaysSetsVestos: Boolean = true,
    /** No veses onah within this many days after a period began, when she is niddah anyway. 0 is off. */
    val skipDaysAfterSighting: Int = 0,
    /** After onah beinonis (day 30) and a vest kavua. */
    val bedikahOnOnah: BedikahOnOnah = BedikahOnOnah.REQUIRED,
    /**
     * After the onah of an irregular vest (haflagah, yom hachodesh): a simpler check, and with nothing felt the
     * vest lapses (Code of Jewish Family Purity, pp. 68 to 69), so a reminder.
     */
    val bedikahOnIrregular: BedikahOnOnah = BedikahOnOnah.REMINDER_ONLY,
    /** After day 31 of onah beinonis too. The booklet asks for it after day 30 alone (pp. 68 to 69). */
    val bedikahOnDay31: Boolean = false,
    /** This and the next three: Code of Jewish Family Purity, p. 75. */
    val pregnancyStops: PregnancyStops = PregnancyStops.AT_THREE_MONTHS,
    val afterBirth: AfterBirth = AfterBirth.EXEMPT_24_MONTHS,
    /** No vest kavua is set from periods within 24 months after a birth. */
    val noKavuaWithin24MonthsOfBirth: Boolean = true,
    /** What a sighting sets while vestos are stopped for a pregnancy or after a birth. */
    val sightingWhileStopped: SightingWhileStopped = SightingWhileStopped.IRREGULAR_VESTOS,
    /** Code of Jewish Family Purity, p. 63. */
    val onahRestriction: OnahRestriction = OnahRestriction.RELATIONS_AND_AFFECTION,
    /**
     * A period that comes before a fixed interval's day counts as a miss. Off, it leaves the count as it is, since
     * the kavua's day was never reached (Code of Jewish Family Purity, p. 82).
     */
    val kavuaEarlyPeriodIsMiss: Boolean = false,
    /**
     * A fixed interval or day of the month set aside by its misses is back in effect after one period on it, unless
     * another kavua was set in between (pp. 74 to 75 and 81).
     */
    val kavuaReturnsAfterOne: Boolean = true,
    /**
     * A period on a vest kavua, or the one that sets it, also sets yom hachodesh and haflagah. Off, it sets only the
     * kavua and ends those still due from earlier periods (pp. 72, 74 and 81).
     */
    val otherVestosWithKavua: Boolean = false,
) {
    init {
        require(kavuaMatches in KAVUA_MATCHES) { "Matches for a veses kavua must be 2 to 5" }
        require(kavuaUprootMisses in KAVUA_UPROOT_MISSES) { "Misses to uproot a veses kavua must be 1 to 5" }
        require(skipDaysAfterSighting in SKIP_DAYS) { "Days with no onah after a sighting must be 0 to 10" }
    }

    /** The allowed values, checked here and offered by the settings cards. */
    companion object {
        val KAVUA_MATCHES = 2..5
        val KAVUA_UPROOT_MISSES = 1..5
        val SKIP_DAYS = 0..10
    }
}
