package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.HalachicMoment
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The onah [HalachicMoment] falls in. */
val HalachicMoment.slot: OnahSlot get() = OnahSlot(dayDate, onah)

/**
 * The hefsek deadline on the civil [date] at [place]: sunset, or candle lighting when candles for Shabbos or Yom Tov
 * are lit that day (Code of Jewish Family Purity, pp. 26 to 27).
 */
fun HalachicClock.hefsekDeadline(
    date: LocalDate,
    place: Place,
): Instant {
    val day = boundaries(date, place)
    val candles = calendarDay(date, place).lightsCandlesBefore(calendarDay(date.plusDays(1), place))
    return if (candles) day.candleLighting else day.sunset
}

/**
 * One onah of one Hebrew day, named by [dayDate], the civil date of the Hebrew day's daytime. The night onah of
 * a Hebrew day comes first and begins the evening before [dayDate].
 */
data class OnahSlot(
    val dayDate: LocalDate,
    val onah: Onah,
) : Comparable<OnahSlot> {
    /** Counts onahs: consecutive slots differ by one. */
    val index: Long get() = dayDate.toEpochDays() * 2 + if (onah == Onah.NIGHT) 0 else 1

    /** The civil date on which this onah begins: the evening before [dayDate] for a night onah. */
    val startDate: LocalDate get() = if (onah == Onah.NIGHT) dayDate.plusDays(-1) else dayDate

    /** The slot [count] onahs later (or earlier, when negative). */
    fun plusOnahs(count: Int): OnahSlot = ofIndex(index + count)

    /** The same onah [days] Hebrew days later. */
    fun plusDays(days: Int): OnahSlot = OnahSlot(dayDate.plusDays(days), onah)

    /** The number [slot] has in a count of onahs that starts with this one as onah 1. */
    fun onahNumberOn(slot: OnahSlot): Int = (slot.index - index + 1).toInt()

    /** The onah numbered [number] in a count that starts with this one as onah 1: the reverse of [onahNumberOn]. */
    fun onahNumbered(number: Int): OnahSlot = plusOnahs(number - 1)

    override fun compareTo(other: OnahSlot): Int = index.compareTo(other.index)

    override fun toString(): String = if (onah == Onah.NIGHT) "night of $startDate" else "day of $dayDate"

    companion object {
        /** The night onah that begins on the civil [evening]: the reverse of [startDate]. */
        fun nightAfter(evening: LocalDate): OnahSlot = OnahSlot(evening.plusDays(1), Onah.NIGHT)

        fun ofIndex(index: Long): OnahSlot {
            val day = index.floorDiv(2L)
            val onah = if (index.mod(2L) == 0L) Onah.NIGHT else Onah.DAY
            return OnahSlot(LocalDate.fromEpochDays(day), onah)
        }
    }
}

/** A stretch of status. Periods tile time with no gaps or overlaps. */
enum class PeriodKind {
    PERMITTED,

    /** From a sighting until the hefsek. */
    NIDDAH,

    /** From the hefsek until nightfall after day 7: the seven clean days. */
    SEVEN_DAYS,

    /** From nightfall after day 7 until the mikvah. */
    BEFORE_MIKVAH,
}

/** A stretch of one status. [end] is null when it lasts past the last entry. */
data class Period(
    val kind: PeriodKind,
    val start: Instant,
    val end: Instant?,
    val reason: Reason,
)

/** Why a period or an onah is what it is: the "Why" on the day card. Every reason names its entries by id. */
sealed interface Reason {
    /** A vest kavua's own onah, or one kept before it. */
    val ofKavua: Boolean get() = this is KavuaOnah || (this is Before && of is KavuaOnah)

    /** A vest kavua's own onah. */
    sealed interface KavuaOnah : Reason

    /** An onah kept before the vest that [of] explains. */
    sealed interface Before : Reason {
        val of: Reason
    }

    /** A period began with this entry: a sighting, birth or miscarriage, a hefsek, or a mikvah. */
    data class FromEntry(
        val entryId: String,
        val type: EntryType,
    ) : Reason

    /** The seven days that followed this hefsek ended at nightfall. */
    data class SevenDaysEnded(
        val hefsekId: String,
    ) : Reason

    /** Before any entry. */
    data object NoEntries : Reason

    /** Onah beinonis: [day] counts from the sighting's day as day 1; [byDate] when kept as the date next month. */
    data class OnahBeinonis(
        val sightingId: String,
        val from: OnahSlot,
        val day: Int,
        val byDate: Boolean,
    ) : Reason {
        /** Day 31 by count, which needs less than day 30 or the date (Bneh Beisecha 18:6). */
        val isDay31: Boolean get() = !byDate && day == DAY_31

        companion object {
            /** Days 30 and 31, counting the day of the sighting (Bneh Beisecha 8:13). */
            const val DAY_30 = 30
            const val DAY_31 = 31
        }
    }

    /** Haflagah: the same [interval] as between two earlier periods, counted from the latest sighting. */
    data class Haflagah(
        val sightingId: String,
        val from: OnahSlot,
        /** In days, or in onahs from the hefsek when [inOnahs] ([HaflagahCount.ONAHS_FROM_END_OF_FLOW]). */
        val interval: Int,
        val inOnahs: Boolean,
    ) : Reason

    /** Yom hachodesh: the same Hebrew date as a sighting, one month later. */
    data class YomHachodesh(
        val sightingId: String,
        val from: OnahSlot,
        /** True when that date does not exist this month and a neighbouring day is kept instead. */
        val movedFromMissingDay: Boolean = false,
        /** Kept again a month later, because the first date fell during a later flow and was never tested. */
        val carried: Boolean = false,
    ) : Reason

    /** A fixed interval, set by [sightingIds] (the periods that matched). */
    data class KavuaHaflagah(
        val interval: Int,
        val from: OnahSlot,
        val sightingIds: List<String>,
        val inOnahs: Boolean,
    ) : KavuaOnah

    /** A fixed day of the Hebrew month, set by [sightingIds]. */
    data class KavuaHachodesh(
        val dayOfMonth: Int,
        val sightingIds: List<String>,
    ) : KavuaOnah

    /** Any other vest kavua: a day of the week, sirug, or dilug. */
    data class Kavua(
        val pattern: KavuaPattern,
    ) : KavuaOnah

    /** The onah before the vest that [of] explains. */
    data class OrZarua(
        override val of: Reason,
    ) : Before

    /** An onah before the vest that [of] explains, kept since bedikos found blood that long before her periods. */
    data class BedikahOnah(
        override val of: Reason,
    ) : Before
}

/** What a bedikah after the onah of a vest does. */
enum class BedikahOnOnah {
    /** A reminder only, for the day after the onah; it never changes the status. */
    REMINDER_ONLY,

    /** Needed: until one is recorded, she stays separated (SA 184:9 with the Rema). */
    REQUIRED,
}

/** An onah on which a period is expected. Several vestos on one onah are one [VesesOnah] with several reasons. */
data class VesesOnah(
    val slot: OnahSlot,
    val hebrewDate: HebrewLocalDate,
    val start: Instant,
    val end: Instant,
    val reasons: List<Reason>,
    /** The times use a fallback (far north or south). */
    val isApproximate: Boolean,
    /** Onah beinonis and vest kavua call for a bedikah after the onah. Null when none is, or a period began since. */
    val bedikah: BedikahOnOnah? = null,
    /** How many bedikos it calls for, from its start: two at its start and its end, by the setting. */
    val bedikos: Int = 1,
    /** The last of the bedikos recorded from the onah's start, once all are, if they are called for. */
    val bedikahAt: Instant? = null,
) {
    /**
     * Until when the onah keeps her separated: its end, or with a required bedikah the later of its end and the
     * bedikah. Null while a required bedikah is still awaited.
     */
    val heldUntil: Instant?
        get() = if (bedikah == BedikahOnOnah.REQUIRED) bedikahAt?.let { maxOf(it, end) } else end

    /**
     * Until when the bedikah after it is asked for: a reminder for a day, after which the vest lapses (Code of Jewish
     * Family Purity, p. 69); null for a required one, asked for until recorded.
     */
    val bedikahAwaitedUntil: Instant?
        get() = if (bedikah == BedikahOnOnah.REQUIRED) null else end + 1.days

    fun awaitsBedikah(now: Instant): Boolean =
        bedikah != null && bedikahAt == null && end <= now && bedikahAwaitedUntil.let { it == null || now < it }
}

/** One period of separation, from its first sighting to the mikvah. */
data class Cycle(
    /** The sighting, birth or miscarriage that began it. */
    val startEntryId: String,
    val startType: EntryType,
    val start: Instant,
    val startSlot: OnahSlot,
    /** Began with a sighting during the seven days or before the mikvah. */
    val isRestart: Boolean,
    /** Day 1 of the days before the hefsek: [startSlot]'s, or the day before by [SightingAfterSunset]. */
    val firstDay: LocalDate,
    /** The first civil date a hefsek can be done, and the deadline on that date. */
    val earliestHefsekDate: LocalDate,
    val earliestHefsekDeadline: Instant,
    val hefsekId: String? = null,
    val hefsekAt: Instant? = null,
    /** Civil dates of days 1 to 7, once there is a hefsek. */
    val sevenDays: List<LocalDate> = emptyList(),
    /** Nightfall after day 7: the earliest time for the mikvah. */
    val mikvahNight: Instant? = null,
    val mikvahId: String? = null,
    val mikvahAt: Instant? = null,
    /** The Hebrew day of the mikvah, as a civil date: the day after day 7 when it was on time. */
    val mikvahDay: LocalDate? = null,
    /** A sighting during the seven days or before the mikvah ended this cycle and began the next. */
    val endedBySighting: Boolean = false,
    /** Shailahs asked during this cycle with no answer yet: mikvah night holds only if the answer is OK. */
    val pendingShailahIds: List<String> = emptyList(),
    /** Mikvah night falls on Shabbos or Yom Tov: when to prepare. */
    val preparation: MikvahPreparation? = null,
)

/**
 * Mikvah night falls on Shabbos or Yom Tov, or the night after one, and stays there. She prepares on [date], the
 * last weekday before it, before candle lighting.
 */
data class MikvahPreparation(
    val date: LocalDate,
    /** It falls on Yom Tov, or after one, rather than Shabbos alone. */
    val yomTov: Boolean,
    /** It is the night after Shabbos or Yom Tov. */
    val after: Boolean = false,
)

/** Something the engine does not decide, shown to the user as a question for a rav or a note. */
enum class FlagKind {
    /** A sighting in the bein hashmashos that [SightingAfterSunset] asks a rav about. */
    BEIN_HASHMASHOS_SIGHTING,

    /** A hefsek before the minimum days; the seven days do not start from it. */
    HEFSEK_TOO_EARLY,

    /** A hefsek after candle lighting on the eve of Shabbos or Yom Tov, but before sunset. */
    HEFSEK_AFTER_CANDLE_LIGHTING,

    /** A hefsek after the deadline; it counts for the next day. */
    HEFSEK_AFTER_DEADLINE,

    /** A hefsek with no sighting before it. It changes nothing. */
    HEFSEK_NOT_EXPECTED,

    /** Another hefsek during or after the seven days: they count anew from it. */
    HEFSEK_AGAIN,

    /**
     * A mikvah before mikvah night. Before nightfall after day 7, or with no hefsek, it changes nothing; before a night
     * moved for a fast or after Shabbos, it counts.
     */
    MIKVAH_EARLY,

    /** A mikvah with no period before it. It changes nothing. */
    MIKVAH_NOT_EXPECTED,

    /** An Or Zarua onah falls on mikvah night: ask a rav (Bneh Beisecha 18:6). */
    ONAH_ON_MIKVAH_NIGHT,

    /** An Or Zarua onah falls on mikvah night, waived with a bedikah before. */
    OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH,

    /** The night of day 31 falls on mikvah night: ask a rav (Bneh Beisecha 18:6). */
    DAY_31_ON_MIKVAH_NIGHT,

    /** A vest's own onah, or the night of day 30, falls on the mikvah night kept: they stay apart that night. */
    VEST_ON_MIKVAH_NIGHT,

    /** A vest's own onah, or the night of day 30, falls on mikvah night, which stays: ask a rav (DTH 6:19). */
    VEST_ON_MIKVAH_NIGHT_ASK_RAV,

    /** Mikvah night falls on a Tisha B'Av put off from Shabbos, and stays: ask a rav (DT p. קעא). */
    TISHA_BAV_ON_MIKVAH_NIGHT,

    /** Mikvah night moved off a vest's own onah or the night of day 30; a rav can be asked (Bneh Beisecha 18:5). */
    MIKVAH_NIGHT_MOVED_FOR_ONAH,

    /** A sighting long after a period began with no hefsek or mikvah entered; it starts a new period. */
    MISSING_ENTRIES,

    /** Pregnancy, birth or miscarriage: vestos are paused. Ask a rav. */
    PREDICTIONS_PAUSED,

    /** A birth or miscarriage begins a period whose rules come later. Ask a rav. */
    LIFE_EVENT,

    /** A shailah is waiting for an answer. */
    SHAILAH_PENDING,

    /** A mikvah entered while a shailah in its cycle was still pending. */
    MIKVAH_WITH_SHAILAH_PENDING,

    /** A time used a fallback because the sun does not reach the needed position there. */
    APPROXIMATE_TIME,

    /** Mikvah night fell on Yom Kippur or Tisha B'Av, or after Shabbos or Yom Tov, and was moved to the next night. */
    MIKVAH_NIGHT_MOVED,

    /**
     * A sighting fell outside a vest kavua that cancels onah beinonis: the user is offered to keep onah beinonis
     * again for it.
     */
    KAVUA_OFF_PATTERN,

    /**
     * Equal intervals in mixed onahs: no vest kavua is set, but some of its stringencies may apply. Ask a rav (Code of
     * Jewish Family Purity, pp. 67 to 68 and 80).
     */
    KAVUA_MIXED_ONAHS,
}

data class Flag(
    val kind: FlagKind,
    val at: Instant,
    val entryId: String? = null,
)

/** Where a period that sets vestos began, and its interval in days from the one before; null across a pause. */
data class VestStart(
    val slot: OnahSlot,
    val interval: Int?,
)

/** Everything the engine calculates for a range of dates. */
data class Timeline(
    /** Status periods overlapping the range, in order, with no gaps or overlaps. */
    val periods: List<Period>,
    /**
     * Onahs on which a period is expected, overlapping the range, in order. Each is a different onah; with the
     * stricter onah edges in [app.fortyseah.engine.time.TimeRules] their times can overlap.
     */
    val onahs: List<VesesOnah>,
    /** Cycles overlapping the range, in order. */
    val cycles: List<Cycle>,
    /** Flags at instants inside the range, in order. */
    val flags: List<Flag>,
    /** Vestos are paused from this instant (pregnancy, birth, miscarriage), or null. */
    val vestosPausedFrom: Instant?,
    /** Under [AfterBirth.WHILE_NURSING], from the latest birth until its 24 months end or "stopped nursing". */
    val nursing: OpenEndRange<Instant>? = null,
    /** Every shailah still waiting for an answer, oldest first, whatever the range. */
    val pendingShailahs: List<PendingShailah> = emptyList(),
    /** Patterns that look like a vest kavua and have no decision yet, oldest first, whatever the range. */
    val kavuaSuggestions: List<KavuaPattern> = emptyList(),
    /** Every vest kavua that was set, in effect or uprooted, oldest first, whatever the range. */
    val kavuahs: List<Kavua> = emptyList(),
    /** Every period that sets vestos, oldest first, whatever the range. */
    val vestStarts: List<VestStart> = emptyList(),
) {
    val pendingShailahIds: List<String> get() = pendingShailahs.map { it.entryId }
}

/**
 * Pending from [at] to [until], the rest of the seven days up to mikvah night. [until] is null outside the seven
 * days or before a hefsek.
 */
data class PendingShailah(
    val entryId: String,
    val at: Instant,
    val until: Instant?,
)
