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

/**
 * Rules for the niddah days, the hefsek, the seven days and the mikvah. What the Code of Jewish Family Purity settles
 * is fixed in [TimelineCalculator] with its page; only what it leaves to a community or a rav is here.
 */
data class SeparationRules(
    /**
     * Bedikos a day during the seven days, for reminders only: they never change a calculation. At most two, morning
     * and before sunset (Shulchan Aruch, Yoreh De'ah 196:4; Code of Jewish Family Purity, p. 31); fewer only when a
     * rav allows it.
     */
    val bedikosPerDay: Int = 2,
    /** A shailah answered "niddah" starts vestos of its own, like a sighting. */
    val shailahNiddahSetsVestos: Boolean = false,
    val mikvahNightAfterRestDay: MikvahNightAfterRestDay = MikvahNightAfterRestDay.PREPARE_BEFORE,
) {
    init {
        require(bedikosPerDay in BEDIKOS_PER_DAY) { "Bedikos a day must be 0 to 2" }
    }

    /** The allowed values, checked here and offered by the settings cards. */
    companion object {
        val BEDIKOS_PER_DAY = 0..2
    }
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

/** What a bedikah after the onah of a vest does. */
enum class BedikahOnOnah {
    /** A reminder only, for the day after the onah; it never changes the status. */
    REMINDER_ONLY,

    /** Needed: until one is recorded, she stays separated (SA 184:9 with the Rema). */
    REQUIRED,
}

/** What yom hachodesh does when next month has no such date (a sighting on the 30th, then a 29-day month). */
enum class MissingMonthDay {
    /**
     * The 29th and the 1st after it (days 30 and 31 anyway), and the 30th of the next month that has one, even after
     * another period in between (Bnei Beisecha, p. 91, par. 5 and note 3).
     */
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

/**
 * Rules for vestos: the onahs on which a period is expected. What the Code of Jewish Family Purity settles is fixed in
 * [TimelineCalculator] with its page; only what it leaves open is here.
 */
data class VestosRules(
    /** Set apart because the poskim differ and the booklet is silent; the default is the cautious reading. */
    val yomHachodeshMissingDay: MissingMonthDay = MissingMonthDay.BOTH_AND_NEXT_30TH,
    val kavuaActivation: KavuaActivation = KavuaActivation.AUTOMATIC_SIMPLE,
    /** Offer patterns that look like a veses kavua for the user to accept or ignore. */
    val suggestKavua: Boolean = true,
)
