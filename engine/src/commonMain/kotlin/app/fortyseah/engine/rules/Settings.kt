package app.fortyseah.engine.rules

import app.fortyseah.engine.time.TimeRules

/**
 * Every halachic rule the engine follows. A preset is one bundle of these values; Custom is a copy that the user
 * can change, value by value, with their rav. The engine reads nothing else, so changing a rule never needs a code
 * change: see [SettingsCodec] for the stored form, one key per setting.
 *
 * Defaults are working values for Standard Ashkenazi, to be confirmed by a rav (spec, "Open questions for a rav").
 */
data class HalachicSettings(
    val preset: PresetId = PresetId.STANDARD_ASHKENAZI,
    val time: TimeRules = TimeRules(),
    val separation: SeparationRules = SeparationRules(),
    val vestos: VestosRules = VestosRules(),
) {
    /** Only Custom can be edited; a named preset is fixed so that it means the same on every phone. */
    val isEditable: Boolean get() = preset == PresetId.CUSTOM
}

/** The presets the user can choose. More (Sephardi, Chabad, Belz) are added as more values with their tests. */
enum class PresetId(
    val key: String,
) {
    STANDARD_ASHKENAZI("standard-ashkenazi"),
    CUSTOM("custom"),
    ;

    companion object {
        fun of(key: String): PresetId =
            entries.firstOrNull { it.key == key } ?: throw IllegalArgumentException("Unknown preset: $key")
    }
}

/** The presets' values. */
object Presets {
    /** Standard Ashkenazi: the class defaults, gathered here so the preset reads as one list. */
    val standardAshkenazi: HalachicSettings =
        HalachicSettings(
            preset = PresetId.STANDARD_ASHKENAZI,
            time = TimeRules(),
            separation = SeparationRules(),
            vestos = VestosRules(),
        )

    /** Custom starts as a copy of [base] with every value open. */
    fun custom(base: HalachicSettings = standardAshkenazi): HalachicSettings = base.copy(preset = PresetId.CUSTOM)

    /** The fixed values of a named preset; Custom has none of its own and starts from Standard Ashkenazi. */
    fun of(id: PresetId): HalachicSettings =
        when (id) {
            PresetId.STANDARD_ASHKENAZI -> standardAshkenazi
            PresetId.CUSTOM -> custom()
        }
}

/** When the hefsek must be done by on its day. */
enum class HefsekDeadline {
    SUNSET,

    /** Sunset, but candle lighting on a day before Shabbos or Yom Tov. */
    SUNSET_OR_CANDLE_LIGHTING,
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
    val hefsekDeadline: HefsekDeadline = HefsekDeadline.SUNSET_OR_CANDLE_LIGHTING,
    /** Bedikos a day during the seven days, for reminders only: they never change a calculation. */
    val bedikosPerDay: Int = 2,
    /**
     * Past periods are often entered as sightings alone. A sighting this many days or more after a period began,
     * with no hefsek or mikvah entered in between, starts a new period and is flagged as missing entries, rather
     * than being read as part of a flow that lasted weeks. 0 turns this off.
     */
    val missingEntriesAfterDays: Int = 14,
    /** A shailah answered "niddah" starts vestos of its own, like a sighting. */
    val shailahNiddahSetsVestos: Boolean = false,
) {
    init {
        require(minimumDaysBeforeHefsek in 1..12) { "Minimum days before the hefsek must be 1 to 12" }
        require(minimumDaysAfterRestart in 1..12) { "Minimum days after a restart must be 1 to 12" }
        require(bedikosPerDay in 0..4) { "Bedikos a day must be 0 to 4" }
        require(missingEntriesAfterDays == 0 || missingEntriesAfterDays >= minimumDaysBeforeHefsek + 7) {
            "Missing-entries days must be 0 or at least the minimum days plus seven"
        }
    }
}

/** How much of the onah beinonis day is kept. */
enum class OnahBeinonisSpan {
    /** The onah of the sighting (night or day) on day 30. */
    ONAH,

    /** Both onahs of day 30, a full 24 hours. */
    FULL_DAY,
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
}

/** How a sighting between sunset and nightfall is counted for vestos. */
enum class BeinHashmashosSighting {
    /** By the time rules alone: with the night starting at sunset, it is the next day's night onah. */
    AS_CLASSIFIED,

    /** Vestos are kept from both onahs it could belong to: the previous day onah and the night onah. */
    BOTH_ONAHS,
}

/** What is not permitted during an onah. The engine only reports it; the day card's wording follows it. */
enum class OnahRestriction {
    RELATIONS,
    RELATIONS_AND_AFFECTION,
}

/** Rules for vestos: the onahs on which a period is expected. */
data class VestosRules(
    /** Onah beinonis on day 30, counting the day of the sighting as day 1. */
    val onahBeinonis: Boolean = true,
    /** Also day 31, as a stringency. */
    val onahBeinonisDay31: Boolean = true,
    val onahBeinonisSpan: OnahBeinonisSpan = OnahBeinonisSpan.ONAH,
    val haflagah: Boolean = true,
    val haflagahKept: HaflagahKept = HaflagahKept.UNTIL_PASSED,
    val yomHachodesh: Boolean = true,
    val yomHachodeshMissingDay: MissingMonthDay = MissingMonthDay.FIRST_OF_FOLLOWING_MONTH,
    /** The onah before each veses is kept too. */
    val orZarua: Boolean = true,
    /** Whether day 31, itself a stringency, gets an or zarua as well. */
    val orZaruaOnDay31: Boolean = false,
    /** Veses kavua from simple patterns: the same interval, or the same day of the Hebrew month. */
    val vesesKavua: Boolean = true,
    /** Matching times that fix a veses: three intervals in a row, or three months in a row. */
    val kavuaMatches: Int = 3,
    /** Times a fixed veses passes with no sighting before it is uprooted. */
    val kavuaUprootMisses: Int = 3,
    /** A fixed veses must also fall in the same onah (night or day) each time. */
    val kavuaSameOnah: Boolean = true,
    /** Keep onah beinonis while a veses kavua is in effect. */
    val onahBeinonisWithKavua: Boolean = false,
    val beinHashmashosSighting: BeinHashmashosSighting = BeinHashmashosSighting.BOTH_ONAHS,
    /** A sighting during the seven days (or before the mikvah) starts vestos of its own. */
    val sightingInSevenDaysSetsVestos: Boolean = true,
    val onahRestriction: OnahRestriction = OnahRestriction.RELATIONS,
) {
    init {
        require(kavuaMatches in 2..5) { "Matches for a veses kavua must be 2 to 5" }
        require(kavuaUprootMisses in 1..5) { "Misses to uproot a veses kavua must be 1 to 5" }
    }
}
