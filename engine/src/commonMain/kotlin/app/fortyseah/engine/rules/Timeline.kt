package app.fortyseah.engine.rules

import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.EngineOnly
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.HalachicMoment
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.dayNumberOn
import app.fortyseah.zmanim.dayOfNightAfter
import app.fortyseah.zmanim.eveningBefore
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.rounded
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The onah [HalachicMoment] falls in. */
@EngineOnly
val HalachicMoment.slot: OnahSlot get() = OnahSlot(dayDate, onah)

/**
 * The hefsek deadline on the civil [date] at [place]: sunset, or candle lighting when candles for Shabbos or Yom Tov
 * are lit that day (Code of Jewish Family Purity, pp. 26 to 27).
 */
@EngineOnly
fun HalachicClock.hefsekDeadline(
    date: LocalDate,
    place: Place,
): Instant {
    val day = boundaries(date, place)
    return if (lightsCandlesBeforeSunsetOn(date, place)) day.candleLighting else day.sunset
}

/**
 * The civil date of the day in progress at [at] at [place]: at night the calendar's, and by day the day's own, also
 * where its sunset is after 12 AM or its sunrise before it (ADR 0123).
 */
@EngineOnly
fun HalachicClock.dayInProgress(
    at: Instant,
    place: Place,
): LocalDate = classify(at, place).takeIf { it.onah == Onah.DAY }?.dayDate ?: place.dateOf(at)

/**
 * The civil date an entry of [type] at [at] is for: a hefsek, the day it counts for ([hefsekDate]); a mikvah, the evening
 * its night began; any other, its own date, where the day's card lists it (what day a bedikah is for: [bedikahDate]).
 */
@EngineOnly
fun HalachicClock.entryDate(
    type: EntryType,
    at: Instant,
    place: Place,
    sep: SeparationRules,
    earliestHefsek: () -> LocalDate?,
): LocalDate =
    if (type == EntryType.HEFSEK) hefsekDate(classify(at, place), sep, earliestHefsek) else meantDate(type, at, place)

/**
 * The civil date of the day a hefsek at [moment] counts for, by [sep]: just after sunset the day that ended, unless it
 * is before the [earliest] she can make one, for which it would be no hefsek at all.
 */
@EngineOnly
fun HalachicClock.hefsekDate(
    moment: HalachicMoment,
    sep: SeparationRules,
    earliest: () -> LocalDate?,
): LocalDate {
    val meant = moment.meantDate(EntryType.HEFSEK)
    if (meant == moment.dayDate) return meant
    val until = afterSunset(sep.hefsekAfterSunset.seasonalMinutes, meant, moment.place)
    val countsForMeant = until != null && moment.instant <= until && earliest().let { it == null || meant >= it }
    return if (countsForMeant) meant else moment.dayDate
}

/**
 * Whether [entry] is a mikvah at its nightfall itself: entered ahead, by day, and not once she had immersed (ADR 0120).
 */
@EngineOnly
fun HalachicClock.enteredAhead(
    entry: Entry,
    fixed: FixedRules,
): Boolean {
    if (entry.type != EntryType.MIKVAH) return false
    val nightfall = boundaries(meantDate(entry.type, entry.at, entry.place), entry.place).nightfall
    return (entry.at - nightfall).absoluteValue <= fixed.nightfallAllowance
}

@EngineOnly
fun HalachicClock.missedBedikahDates(entries: List<Entry>): Set<LocalDate> =
    entries
        .filter { !it.deleted && it.type == EntryType.MISSED_BEDIKAH }
        .map { meantDate(it.type, it.at, it.place) }
        .toSet()

/** The questions her rav is to be asked each time that the notices raise, each once, up to [until]. */
fun Timeline.ravQuestions(until: Instant = Instant.DISTANT_FUTURE): List<RavQuestion> =
    flags.filter { it.at <= until }.mapNotNull { it.question }.distinct()

/**
 * The civil date she most likely means by an entry of [type] at [at]: for a hefsek after sunset or before sunrise,
 * the day it is late for; else [entryDate].
 */
@EngineOnly
fun HalachicClock.meantDate(
    type: EntryType,
    at: Instant,
    place: Place,
): LocalDate = if (type.isOfADay) classify(at, place).meantDate(type) else place.dateOf(at)

/** The civil date she most likely means by an entry of [type], a hefsek or mikvah, at this moment. */
@EngineOnly
fun HalachicMoment.meantDate(type: EntryType): LocalDate =
    if (type == EntryType.HEFSEK) slot.startDate else dayDate.eveningBefore()

/** The moment so many [seasonalMinutes] after the sunset of [date]; null for none, or where the sun does not set. */
private fun HalachicClock.afterSunset(
    seasonalMinutes: Double?,
    date: LocalDate,
    place: Place,
): Instant? = seasonalMinutes?.let { seasonalMinutesAfterSunset(it, date, place) }

/** The day of the seven days a bedikah is for, and whether it came after that day's sunset and too late to count. */
data class BedikahDate(
    val date: LocalDate,
    val tooLate: Boolean,
    /** Before the day's bedikah may begin, by [BedikahFrom]; null when it is not. */
    val tooEarly: BedikahFrom?,
) {
    /** Neither too late nor before the day's bedikah may begin. */
    val counts: Boolean get() = !tooLate && tooEarly == null

    /** Whether one made at the moment of this one is too late to count for [day]. */
    fun isPast(day: LocalDate): Boolean = day < date || (day == date && tooLate)
}

/** A day's bedikah is done by its sunset (Shulchan Aruch, Yoreh De'ah 196:4). */
@EngineOnly
fun HalachicClock.bedikahDeadline(
    date: LocalDate,
    place: Place,
): Instant = boundaries(date, place).sunset

/**
 * Until when a bedikah of [date] at [place] counts, after the fact too, by [sep]: its deadline, or a while more but not
 * into the next day's, which some give to no day 1. [firstDays] are the days that stood as day 1.
 */
@EngineOnly
fun HalachicClock.bedikahEnd(
    date: LocalDate,
    place: Place,
    sep: SeparationRules,
    firstDays: Set<LocalDate>,
): Instant {
    val minutes = sep.bedikahAfterSunset.run { if (date in firstDays) dayOneMinutes else seasonalMinutes }
    val deadline = bedikahDeadline(date, place)
    val after = afterSunset(minutes, date, place) ?: return deadline
    return minOf(after, bedikahStart(date.plusDays(1), place, sep.bedikahFrom)).coerceAtLeast(deadline)
}

/**
 * A bedikah at [at] is for the [dayInProgress], or before that day's may begin, for the day before while it still
 * counts for it. By [sep] it counts from sunrise or dawn until [bedikahEnd].
 */
@EngineOnly
fun HalachicClock.bedikahDate(
    at: Instant,
    place: Place,
    sep: SeparationRules,
    firstDays: Set<LocalDate>,
): BedikahDate {
    val date = dayInProgress(at, place)
    val dayBefore = date.plusDays(-1)
    val tooEarly = at < bedikahStart(date, place, sep.bedikahFrom)
    if (tooEarly && at < bedikahEnd(dayBefore, place, sep, firstDays)) {
        return BedikahDate(dayBefore, tooLate = false, tooEarly = null)
    }
    // Its sunset first: it is kept from one bedikah to the next, and the while after it is not.
    val tooLate = at >= bedikahDeadline(date, place) && at >= bedikahEnd(date, place, sep, firstDays)
    return BedikahDate(date, tooLate, sep.bedikahFrom.takeIf { tooEarly })
}

/** When a bedikah of [date] at [place] may begin, by [from]: sunrise or dawn. */
@EngineOnly
fun HalachicClock.bedikahStart(
    date: LocalDate,
    place: Place,
    from: BedikahFrom,
): Instant =
    when (from) {
        BedikahFrom.SUNRISE -> boundaries(date, place).sunrise
        BedikahFrom.DAWN -> dawnForTheDay(date, place)
    }

/** From when the app reminds of the morning bedikah of [date], in every minhag (BB 16:1 n. ב; SSH 196:4:1). */
@EngineOnly
fun HalachicClock.morningBedikahFrom(
    date: LocalDate,
    place: Place,
): Instant = boundaries(date, place).sunrise

/**
 * Whether the count hangs on a bedikah on [date]: day 1, the last, or one counted as missed. On a day between, bedieved
 * none is needed (SA 196:4).
 */
fun Cycle.countNeedsBedikah(date: LocalDate): Boolean =
    date == sevenDays.firstOrNull() || date == sevenDays.lastOrNull() || date in countedAsMissed

/** The bedikos she is reminded of on [date] by [plan] (ADR 0103), by the number of its day. */
fun Cycle.keptOn(
    date: LocalDate,
    plan: BedikahPlan,
): List<BedikahTime> = plan.on(bedikahDayNumber(date))

/** The days these bedikos count for: each one's own, where it [BedikahDate.counts]. */
val Collection<BedikahDate>.countedDays: Set<LocalDate> get() = filter { it.counts }.mapTo(mutableSetOf()) { it.date }

/** The days these bedikos are for where none of them counts: each too early or too late. */
val Collection<BedikahDate>.uncountedDays: Set<LocalDate> get() = mapTo(mutableSetOf()) { it.date } - countedDays

/**
 * The bedikos among [entries], each with its [bedikahDate], by id: a bedikah, or a shailah about one answered OK or
 * still waiting, which holds its place.
 */
internal fun HalachicClock.bedikahDates(
    entries: List<Entry>,
    sep: SeparationRules,
    firstDays: Set<LocalDate>,
): Map<String, BedikahDate> =
    entries
        .filter { it.isBedikah || it.asksAboutBedikah(ShailahOutcome.PENDING) }
        .associate { it.id to bedikahDate(it.at, it.place, sep, firstDays) }

/**
 * Whether the day of a sighting at [moment] is in doubt, so that the later one counts: in all of bein hashmashos, or
 * with [SightingAfterSunset.EARLIER_DAY], in Rabbeinu Tam's or any on a guessed time.
 */
@EngineOnly
fun SeparationRules.dayInDoubt(moment: HalachicMoment): Boolean =
    if (sightingAfterSunset == SightingAfterSunset.EARLIER_DAY) {
        moment.isRabbeinuTamBeinHashmashos || (moment.isBeinHashmashos && moment.isApproximate)
    } else {
        moment.isBeinHashmashos
    }

/** What a missed day 1 or last of the seven days does to them. */
enum class WithoutBedikah {
    ADDS_A_DAY,
    STARTS_AGAIN,

    /** Mikvah night stays, and she checks before it; if she says she did not, they start again. */
    NIGHT_STAYS,
}

/**
 * What it does to the seven days from [first] when she missed [date], their day 1 or last, by the setting and the days
 * her [bedikos] count for.
 */
@EngineOnly
fun SeparationRules.withoutBedikahOn(
    date: LocalDate,
    first: LocalDate,
    bedikos: Collection<BedikahDate>,
): WithoutBedikah {
    val between = bedikos.countedDays.filter { it > first && it < date }
    return when (missedBedikahDay) {
        MissedBedikahDay.ADD_A_DAY -> {
            WithoutBedikah.ADDS_A_DAY
        }

        MissedBedikahDay.ADD_A_DAY_IF_CHECKED_BETWEEN, MissedBedikahDay.ADD_A_DAY_AT_MOST_5_DAYS_BETWEEN -> {
            // The next bedikah is on the day after [date] at the soonest.
            val since = missedBedikahDay.daysBetween?.let { date.plusDays(-it) }
            val joins = date == first || between.any { since == null || it >= since }
            if (joins) WithoutBedikah.ADDS_A_DAY else WithoutBedikah.STARTS_AGAIN
        }

        MissedBedikahDay.RECOUNT, MissedBedikahDay.RECOUNT_UNLESS_CHECKED_WITHIN_5_DAYS, MissedBedikahDay.ASK_RAV -> {
            val since = missedBedikahDay.withinDays?.let { date.plusDays(1 - it) }
            if (since != null &&
                between.any { it >= since }
            ) {
                WithoutBedikah.NIGHT_STAYS
            } else {
                WithoutBedikah.STARTS_AGAIN
            }
        }
    }
}

/** She checked after [date], a last day she missed, in the night after it or on the day after, while one counts. */
@EngineOnly
fun Collection<BedikahDate>.madeUpFor(date: LocalDate): Boolean =
    any { it.date == (if (it.tooLate) date else date.plusDays(1)) }

/** A Tisha B'Av put off from Shabbos keeps mikvah night, with a note, by the setting (DT p. קעא). */
@EngineOnly
fun SeparationRules.tishaBavStays(night: CalendarDay): Boolean =
    night.isTishaBavPutOff && tishaBavPutOff == TishaBavPutOff.ASK_RAV

/** The [night] of a fast, Yom Kippur or a Tisha B'Av that does not stay, is no mikvah night (CJFP p. 49). */
@EngineOnly
fun SeparationRules.fastsOn(night: CalendarDay): Boolean =
    night.isYomKippur || (night.isTishaBav && !tishaBavStays(night))

/**
 * The Hebrew day [moment] counts as in the days before the hefsek of a cycle begun by [type]: after a first
 * sighting, the day before until the bein hashmashos [dayInDoubt] tells (BB 14:3); else from sunset (BB 14:4).
 */
@EngineOnly
fun SeparationRules.dayOf(
    moment: HalachicMoment,
    type: EntryType,
    isRestart: Boolean,
): LocalDate {
    val dayBefore = !isRestart && type == EntryType.SIGHTING && moment.isBeinHashmashos && !dayInDoubt(moment)
    return if (dayBefore) moment.dayDate.plusDays(-1) else moment.dayDate
}

/**
 * One onah of one Hebrew day, named by [dayDate], the civil date of the Hebrew day's daytime. The night onah of
 * a Hebrew day comes first and begins the evening before [dayDate].
 */
@EngineOnly
data class OnahSlot(
    val dayDate: LocalDate,
    val onah: Onah,
) : Comparable<OnahSlot> {
    /** Counts onahs: consecutive slots differ by one. */
    val index: Long get() = dayDate.toEpochDays() * ONAHS_PER_DAY + onah.ordinal

    /** The civil date on which this onah begins: the evening before [dayDate] for a night onah. */
    val startDate: LocalDate get() = if (onah == Onah.NIGHT) dayDate.eveningBefore() else dayDate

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
        fun nightAfter(evening: LocalDate): OnahSlot = OnahSlot(evening.dayOfNightAfter(), Onah.NIGHT)

        private val ONAHS_PER_DAY = Onah.entries.size.toLong()

        fun ofIndex(index: Long): OnahSlot =
            OnahSlot(
                LocalDate.fromEpochDays(index.floorDiv(ONAHS_PER_DAY)),
                Onah.entries[index.mod(ONAHS_PER_DAY).toInt()],
            )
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
@EngineOnly
data class Period(
    val kind: PeriodKind,
    val start: Instant,
    val end: Instant?,
    val reason: Reason,
)

/** Why a period or an onah is what it is: the "Why" on the day card. Every reason names its entries by id. */
sealed interface Reason {
    /** A vest kavua's own onah, or one kept before it. */
    val ofKavua: Boolean get() = this is Kavua || (this is Before && of is Kavua)

    /** The day of a vest kavua that asks only for a bedikah on it. */
    val asksOnlyForABedikah: Boolean get() = this is Kavua && pattern.bedikahAlone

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
    ) : Reason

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

    /** A vest kavua's own onah, of its [pattern]. */
    data class Kavua(
        val pattern: KavuaPattern,
        /** The sighting its interval is counted from; null for one of the calendar. */
        val sightingId: String?,
    ) : Reason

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
enum class BedikahOnOnah(
    /** How long after the onah it is asked for, or null for until it is recorded. */
    val awaitedFor: Duration?,
) {
    /**
     * A reminder only, for a day after the onah, after which the vest lapses (Code of Jewish Family Purity, p. 69);
     * it never changes the status.
     */
    REMINDER_ONLY(1.days),

    /** Needed: until one is recorded, she stays separated (SA 184:9 with the Rema). */
    REQUIRED(null),
}

/** The day whose day onah a bedikah is best made in: on [date], [from] its start. */
data class BestBedikah(
    val date: LocalDate,
    val from: Instant,
)

/** An onah on which a period is expected. Several vestos on one onah are one [VesesOnah] with several reasons. */
@EngineOnly
data class VesesOnah(
    val slot: OnahSlot,
    val hebrewDate: HebrewLocalDate,
    val start: Instant,
    val end: Instant,
    val reasons: List<Reason>,
    /** The times use a fallback (far north or south). */
    val isApproximate: Boolean,
    /** The place whose time it begins by, sooner than where she is ([OnahAfterTravel]); null for where she is. */
    val beginsBy: Place?,
    /** The place whose time it ends by, later than where she is; null for where she is. */
    val endsBy: Place?,
    /** The onah it begins in where she is: its own [slot], or an earlier one by [beginsBy]. */
    val beginsIn: OnahSlot,
    /**
     * The bedikah after the onah, the strongest its reasons call for: required after a vest kavua and, by the settings,
     * after onah beinonis, or a reminder after haflagah and yom hachodesh. Null when none is, or a period began since.
     */
    val bedikah: BedikahOnOnah? = null,
    /** How many bedikos it calls for, from its start: two at its start and its end, by the setting. */
    val bedikos: Int = ONE_BEDIKAH,
    /** The last of the bedikos recorded from the onah's start, once all are, if they are called for. */
    val bedikahAt: Instant? = null,
    /**
     * Until when the bedikah after it is asked for, by [BedikahOnOnah.awaitedFor] and [ReminderBedikahUntil]: null
     * when it is asked for until recorded, or when none is called for.
     */
    val bedikahAwaitedUntil: Instant? = null,
    /** When the bedikah after it is best made, by [BeinonisBedikahDays.bestTheNextDay]; null for as it ends. */
    val bedikahBest: BestBedikah? = null,
) {
    /**
     * Until when the onah keeps her separated: its end, or with a required bedikah the later of its end and the
     * bedikah. Null while a required bedikah is still awaited.
     */
    val heldUntil: Instant?
        get() = if (bedikah == BedikahOnOnah.REQUIRED) bedikahAt?.let { maxOf(it, end) } else end

    /** From when she is reminded of the bedikah after it: its end, or [bedikahBest]. */
    val bedikahAskedFrom: Instant get() = bedikahBest?.from ?: end

    /** Its start and end as the app says them, to the minute (ADR 0126). */
    val told: OpenEndRange<Instant> get() = (start..<end).rounded()

    /** It calls for a bedikah after it, and none is recorded. */
    val bedikahMissing: Boolean get() = bedikah != null && bedikahAt == null

    fun awaitsBedikah(now: Instant): Boolean =
        bedikahMissing && end <= now && bedikahAwaitedUntil.let { it == null || now < it }
}

/** A bedikah that was not clean at [at]: no hefsek of its [day], the one a hefsek made then is meant for. */
data class FailedTry(
    val at: Instant,
    val day: LocalDate,
)

/** One period of separation, from its first sighting to the mikvah. */
@EngineOnly
data class Cycle(
    /** The sighting, birth or miscarriage that began it. */
    val startEntryId: String,
    val startType: EntryType,
    val start: Instant,
    val startSlot: OnahSlot,
    /** Began with a sighting during the seven days or before the mikvah. */
    val isRestart: Boolean,
    /** The day in progress at [start] where it was entered: its bedikos end with it. */
    val startDate: LocalDate,
    /** Day 1 of the days before the hefsek: [startSlot]'s, or the day before by [SightingAfterSunset]. */
    val firstDay: LocalDate,
    /** The first civil date a hefsek can be done. */
    val earliestHefsekDate: LocalDate,
    /** The first deadline for one: that date's, or the day after's when the cycle began past it. */
    val earliestHefsekDeadline: Instant,
    val hefsekId: String? = null,
    val hefsekAt: Instant? = null,
    /** The day the hefsek was made for, which the seven days follow and onahs of the haflagah are counted from. */
    val hefsekDate: LocalDate? = null,
    /** Civil dates of days 1 to 7, once there is a hefsek. */
    val sevenDays: List<LocalDate> = emptyList(),
    /**
     * Day 1 or the last whose recorded bedikos all counted for no day, so it was missed, with the
     * number it had then, 1 or the last.
     */
    val countedAsMissed: Map<LocalDate, Int> = emptyMap(),
    /** Nightfall after day 7, where its times are (ADR 0082): when the seven days end. */
    val sevenDaysEnd: Instant? = null,
    /** Nightfall after day 7, or the night it moved to: the earliest time for the mikvah. */
    val mikvahNight: Instant? = null,
    /** The calendar date whose evening [mikvahNight] begins on. */
    val mikvahNightDate: LocalDate? = null,
    /** Dawn after [mikvahNight], when mikvah night ends. */
    val mikvahNightEnd: Instant? = null,
    val mikvahId: String? = null,
    val mikvahAt: Instant? = null,
    /** The Hebrew day of the mikvah, as a civil date: the day after day 7 when it was on time. */
    val mikvahDay: LocalDate? = null,
    /** A sighting during the seven days or before the mikvah ended this cycle and began the next. */
    val endedBySighting: Boolean = false,
    /** The bedikos that were not clean while she waited for this cycle's hefsek, in time order. */
    val failedTries: List<FailedTry> = emptyList(),
    /** Shailahs asked during this cycle with no answer yet. */
    val pendingShailahIds: List<String> = emptyList(),
    /**
     * An open shailah, of this cycle or older, keeps its mikvah from making her permitted: mikvah night holds only if
     * the answer is OK. Not where the cycle ended before that night.
     */
    val mikvahHeld: Boolean = false,
    /** Mikvah night falls on Shabbos or Yom Tov: when to prepare. */
    val preparation: MikvahPreparation? = null,
) {
    /** The days before the hefsek, from [firstDay] to [earliestHefsekDate], both counted. */
    val daysBeforeHefsek: Int get() = firstDay.dayNumberOn(earliestHefsekDate)

    /**
     * Whether [date] is one of [bedikahDays] still kept, the seven or one counted as missed: neither the mikvah ended
     * them, nor [next] on it or before.
     */
    fun keepsSevenDaysOn(
        date: LocalDate,
        next: Cycle?,
    ): Boolean =
        date in bedikahDays && (next == null || next.startDate > date) && mikvahDay.let { it == null || date < it }

    /** Whether [date] is the civil date of mikvah night, its evening. */
    fun isMikvahNight(date: LocalDate): Boolean = mikvahNightDate == date

    /** Day n of the seven days on [date]: 0 before them, 1 to 7, and 7 after them; a missed day made up for adds none. */
    fun dayOfSevenOn(date: LocalDate): Int = sevenDays.count { it <= date }

    /** The days her bedikos are for: the seven, and a day 1 or last day [countedAsMissed], in order. */
    val bedikahDays: List<LocalDate> get() = (sevenDays + countedAsMissed.keys).sorted()

    /** The number a day of [bedikahDays] is known by: one counted as missed keeps day 1's, or the last's. */
    fun bedikahDayNumber(date: LocalDate): Int = countedAsMissed[date] ?: dayOfSevenOn(date)

    /** Mikvah night is still to come: neither the mikvah nor a sighting has ended the cycle. */
    val mikvahNightAhead: Boolean get() = mikvahAt == null && !endedBySighting
}

/**
 * Mikvah night falls on Shabbos or Yom Tov, or the night after one, and stays there. She prepares on [date], the
 * last weekday before it, before candle lighting, unless [thatNight].
 */
data class MikvahPreparation(
    val date: LocalDate,
    /** It falls on Yom Tov, or after one, rather than Shabbos alone. */
    val yomTov: Boolean,
    /** It is the night after Shabbos or Yom Tov. */
    val after: Boolean = false,
    /** A visitor abroad on its second night prepares then, in private ([YomTovForAVisitor.SECOND_NIGHT_AT_HOME]). */
    val thatNight: Boolean = false,
)

/** Something the engine does not decide, shown to the user as a question for a rav or a note. */
enum class FlagKind {
    /** A sighting in the bein hashmashos that [dayInDoubt] tells, which counts as the night. */
    BEIN_HASHMASHOS_SIGHTING,

    /** A hefsek before the minimum days; the seven days do not start from it. */
    HEFSEK_TOO_EARLY,

    /** A hefsek with a bedikah later that day, or that evening, that was not clean: it does not count (ADR 0129). */
    HEFSEK_NOT_CLEAN,

    /** A hefsek after sunset: it does not count for the day that ended, but for the next. */
    HEFSEK_AFTER_SUNSET,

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

    /** Mikvah night moved off a vest's own onah or the night of day 30 (Bneh Beisecha 18:5). */
    MIKVAH_NIGHT_MOVED_FOR_ONAH,

    /** A sighting long after a period began with no hefsek or mikvah entered; it starts a new period. */
    MISSING_ENTRIES,

    /** Pregnancy, birth or miscarriage: vestos are paused. */
    PREDICTIONS_PAUSED,

    /** A birth or a miscarriage begins a period. */
    LIFE_EVENT,

    /** A shailah is waiting for an answer. */
    SHAILAH_PENDING,

    /** A mikvah entered while a shailah in its cycle was still pending. */
    MIKVAH_WITH_SHAILAH_PENDING,

    /** A time used a fallback because the sun does not reach the needed position there. */
    APPROXIMATE_TIME,

    /** Mikvah night fell on Yom Kippur or Tisha B'Av, or after Shabbos or Yom Tov, and was moved to the next night. */
    MIKVAH_NIGHT_MOVED,

    /** A question her rav is to be asked each time, [Flag.question], decided something (ADR 0162). */
    STRICTER_DEFAULT,
}

data class Flag(
    val kind: FlagKind,
    val at: Instant,
    val entryId: String? = null,
    /** The question a [FlagKind.STRICTER_DEFAULT] is about. */
    val question: RavQuestion? = null,
) {
    companion object {
        /** A notice that [question], which her rav is asked each time, decided something, raised at [at] by [entryId]. */
        fun ask(
            question: RavQuestion,
            at: Instant,
            entryId: String? = null,
        ) = Flag(FlagKind.STRICTER_DEFAULT, at, entryId, question)
    }
}

/** Where a period that sets vestos began, and its interval in days from the one before; null across a pause. */
data class VestStart(
    val slot: OnahSlot,
    val interval: Int?,
)

/** The civil [date] an entry counts for; with an [onah], a night is dated by the evening it begins. */
data class EntryDay(
    val date: LocalDate,
    /** Null for a hefsek or bedikah, which is of a day. */
    val onah: Onah? = null,
)

/** Vestos are paused [from] here [by] a pregnancy, a birth or a miscarriage. */
data class VestosPause(
    val from: Instant,
    val by: EntryType,
)

/** Everything the engine calculates for a range of dates. */
@EngineOnly
data class Timeline(
    /** Status periods overlapping the range, in order, with no gaps or overlaps. */
    val periods: List<Period>,
    /**
     * Onahs on which a period is expected, overlapping the range, in the order they begin. Each is a different onah;
     * with the stricter onah edges in [app.fortyseah.zmanim.TimeRules], or after a trip, their times can overlap.
     */
    val onahs: List<VesesOnah>,
    /** Cycles overlapping the range, in order. */
    val cycles: List<Cycle>,
    /** Flags at instants inside the range, in order. */
    val flags: List<Flag>,
    /** Since when vestos are paused, and by what; null when they are not. */
    val vestosPaused: VestosPause?,
    /**
     * Onahs overlapping the range that ask only for a bedikah in them ([KavuaPattern.bedikahAlone]), in order: when it
     * is clean she is permitted.
     */
    val checks: List<VesesOnah> = emptyList(),
    /**
     * Under [AfterBirth.WHILE_NURSING], from the latest birth until its [MonthsAfterBirth] end or "stopped nursing".
     */
    val nursing: OpenEndRange<Instant>? = null,
    /** Every shailah still waiting for an answer, oldest first, whatever the range. */
    val pendingShailahs: List<PendingShailah> = emptyList(),
    /** Every vest kavua that was set, in effect or uprooted, oldest first, whatever the range. */
    val kavuahs: List<Kavua> = emptyList(),
    /** Every period that sets vestos, oldest first, whatever the range. */
    val vestStarts: List<VestStart> = emptyList(),
    /** Each bedikah entry's day, by id, whatever the range ([bedikahDates]). */
    val bedikahDates: Map<String, BedikahDate> = emptyMap(),
    /** Each day that stood as day 1 of seven days, also one she missed, whatever the range. */
    val firstDays: Set<LocalDate> = emptySet(),
    /**
     * What each hefsek, mikvah and entry that counts as a sighting counts for, by id, whatever the range; null where it
     * does not count.
     */
    val entryDays: Map<String, EntryDay?> = emptyMap(),
) {
    val pendingShailahIds: List<String> get() = pendingShailahs.map { it.entryId }

    /** Every stretch she is separated, in the order of [SeparatedBy]; they may overlap. */
    val separatedSpans: List<SeparatedSpan> by lazy {
        periods.flatMap { p ->
            when (p.kind) {
                PeriodKind.NIDDAH -> {
                    beforeHefsek(p)
                }

                PeriodKind.SEVEN_DAYS, PeriodKind.BEFORE_MIKVAH -> {
                    listOf(SeparatedSpan(SeparatedBy.SEVEN_DAYS, p.start, p.end))
                }

                PeriodKind.PERMITTED -> {
                    emptyList()
                }
            }
        } +
            onahs.map { onah ->
                // Open until its bedikah only while she awaits one, permitted; otherwise a period covers the rest.
                val until = onah.heldUntil ?: onah.end.takeUnless { onah in onahsAwaitingBedikah }
                SeparatedSpan(SeparatedBy.ONAH, onah.start, until, onah.end)
            } +
            pendingShailahs.map { SeparatedSpan(SeparatedBy.SHAILAH, it.at, it.until) }
    }

    /** A niddah [period] up to the first hefsek deadline of its cycle, and from it on, while no hefsek is entered. */
    private fun beforeHefsek(period: Period): List<SeparatedSpan> {
        val due = checkNotNull(cycleAt(period.start)).earliestHefsekDeadline
        return listOfNotNull(
            SeparatedSpan(SeparatedBy.NIDDAH, period.start, listOfNotNull(due, period.end).min()),
            SeparatedSpan(SeparatedBy.AWAITING_HEFSEK, due, period.end).takeIf { it.end == null || due < it.end },
        )
    }

    /** The latest shailah asked by [at] that no new cycle had ended the wait of by then. */
    fun waitingShailah(at: Instant): PendingShailah? = pendingShailahs.lastOrNull { it.at <= at && it.waitsAt(at) }

    /** What keeps her separated at [at]: the first of [SeparatedBy] in effect then, or null. */
    fun separatedBy(at: Instant): SeparatedBy? =
        separatedSpans.filter { it.start <= at && (it.end == null || it.end > at) }.minOfOrNull { it.by }

    /** Onahs that begin while she is permitted: those that separate her. */
    val onahsWhilePermitted: List<VesesOnah> by lazy {
        onahs.filter { onah -> periodAt(onah.start)?.kind == PeriodKind.PERMITTED }
    }

    /** Onahs that call for a bedikah after them and have none, begun and ended in one permitted period. */
    val onahsAwaitingBedikah: List<VesesOnah> by lazy {
        onahs.filter { onah ->
            val period = periodAt(onah.start)
            onah.bedikahMissing && period?.kind == PeriodKind.PERMITTED && periodAt(onah.end) == period
        }
    }

    /** The onahs of [checks] with no bedikah in them yet. */
    val checksAsked: List<VesesOnah> by lazy { checks.filter { it.bedikahMissing } }
}

/**
 * Pending from [at] to [until]: mikvah night, or the start of a new cycle if sooner. [until] is null outside the seven
 * days, before a hefsek, or once she entered the mikvah: then only the answer ends it.
 */
@EngineOnly
data class PendingShailah(
    val entryId: String,
    val at: Instant,
    /** The civil date of [at] where she asked it. */
    val date: LocalDate,
    val until: Instant?,
    /** The start of the cycle that ended the wait with no answer, or null while none has. */
    val endedAt: Instant?,
) {
    /** Whether it still waits at [moment], or a new cycle has ended the wait by then. */
    fun waitsAt(moment: Instant): Boolean = endedAt == null || endedAt > moment
}

/** The period [at] falls in; periods leave no gaps, so only an instant before the first falls in none. */
@EngineOnly
fun Timeline.periodAt(at: Instant): Period? = periods.lastOrNull { it.start <= at && (it.end == null || it.end > at) }

/** The latest cycle begun by [at], also once its mikvah ended it; null before the first. */
@EngineOnly
fun Timeline.cycleAt(at: Instant): Cycle? = cycles.lastOrNull { it.start <= at }

/** The cycle among [Timeline.cycles] whose [Cycle.bedikahDays] hold [date] and are still kept on it. */
@EngineOnly
fun Timeline.sevenDaysOn(date: LocalDate): Cycle? =
    cycles.withIndex().firstOrNull { (i, c) -> c.keepsSevenDaysOn(date, cycles.getOrNull(i + 1)) }?.value

/** Why she is separated over a [SeparatedSpan]. */
enum class SeparatedBy {
    /** From a sighting until a hefsek, or the first deadline for one. */
    NIDDAH,

    /** Niddah still, that deadline past with no hefsek entered. */
    AWAITING_HEFSEK,

    /** The seven days, and after them until the mikvah. */
    SEVEN_DAYS,

    /** An onah, until its bedikah when one is required. */
    ONAH,

    /** A shailah waiting for the rav's answer. */
    SHAILAH,
}

/** A stretch of time she is separated, from [start] to [end]; open while [end] is null, but at least to [atLeast]. */
data class SeparatedSpan(
    val by: SeparatedBy,
    val start: Instant,
    val end: Instant?,
    val atLeast: Instant = start,
)

/** Day counts on a day: the day since the last period that set vestos, and the intervals before it. */
data class DayCounts(
    /** Day n since that period, counting its own day as 1, as onah beinonis counts. */
    val sinceSighting: Int,
    val sightingDate: LocalDate,
    /** The latest intervals between periods, newest first, in days. */
    val intervals: List<Int>,
)

/** The day counts on [date] from the latest of [Timeline.vestStarts] on or before it; null before the first. */
@EngineOnly
fun Timeline.dayCounts(
    date: LocalDate,
    maxIntervals: Int,
): DayCounts? {
    val before = vestStarts.filter { it.slot.dayDate <= date }
    val last = before.lastOrNull()?.slot?.dayDate ?: return null
    val intervals = before.asReversed().mapNotNull { it.interval }.take(maxIntervals)
    return DayCounts(last.dayNumberOn(date), last, intervals)
}
