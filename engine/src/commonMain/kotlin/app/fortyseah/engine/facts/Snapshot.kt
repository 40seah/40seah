package app.fortyseah.engine.facts

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.BedikahDate
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.DayCounts
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Kavua
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.asksAboutBedikah
import app.fortyseah.engine.rules.bedikahDate
import app.fortyseah.engine.rules.bedikahDeadline
import app.fortyseah.engine.rules.cycleAt
import app.fortyseah.engine.rules.dayCounts
import app.fortyseah.engine.rules.dayInProgress
import app.fortyseah.engine.rules.deadlines
import app.fortyseah.engine.rules.entryDate
import app.fortyseah.engine.rules.fastsOn
import app.fortyseah.engine.rules.firstDate
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.engine.rules.keptOn
import app.fortyseah.engine.rules.meantDate
import app.fortyseah.engine.rules.morningBedikahFrom
import app.fortyseah.engine.rules.periodAt
import app.fortyseah.engine.rules.sevenDaysOn
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.DayBoundaries
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.RestTime
import app.fortyseah.zmanim.RestWindow
import app.fortyseah.zmanim.dayOfNightAfter
import app.fortyseah.zmanim.eveningBefore
import app.fortyseah.zmanim.instantIn
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedLater
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A bedikah entry of a day of the seven days, and its [timing]: whether it counts, or came too late or early. */
data class BedikahFact(
    val entryId: String,
    val timing: BedikahDate,
)

/** Day [day] of the seven days, on [date], with the bedikah entries that are for it and the [times] she keeps. */
data class SevenDay(
    val date: LocalDate,
    val day: Int,
    val bedikos: List<BedikahFact>,
    val times: List<BedikahTime>,
    /** A bedikah entered now is still of [date]: false from midnight, though its bedikos stay until the next may begin. */
    val isToday: Boolean,
)

/** The [count] bedikos an onah calls for after it, or [inOnah] where it asks for no more, from the entries since [since]. */
data class BedikahAfterOnah(
    val count: Int,
    val since: Instant,
    val inOnah: Boolean,
)

/** The bedikah before the mikvah, for day 7 missed: one [since] its sunset makes up for it, and one [made] has. */
data class BedikahBeforeMikvah(
    val since: Instant,
    val made: Boolean,
)

/** What Today shows at the snapshot's moment. */
data class Today(
    val view: TodayView,
    val kind: PeriodKind,
    /** What people call the day now: the calendar's weekday, or Shabbos, Yom Tov and the night after them. */
    val dayName: DayName,
    /** The Hebrew date, which changes at sunset. */
    val hebrewDate: HebrewLocalDate,
    /** The bedikos an onah calls for now; when null, [beforeMikvah], or the day's own in the seven days ([sevenDay]). */
    val afterOnah: BedikahAfterOnah?,
    /** The bedikos of [Snapshot.bedikahDay], a day of the seven days, while she is reminded of any. */
    val sevenDay: SevenDay?,
    /** The one before the mikvah, that night and the day after it, also once it is made. */
    val beforeMikvah: BedikahBeforeMikvah?,
    /** In the 24 months after a birth, still counted as nursing. */
    val nursing: Boolean,
    /** The mikvah she entered ahead for tonight, while its nightfall is still ahead. */
    val mikvahEnteredId: String?,
    /** The period in progress calls for [Caution.SEVEN_DAYS_END_SOONER_HERE], even when [view] shows something else. */
    val sevenDaysEndSooner: Boolean,
)

/** The nights a mikvah entered at the snapshot's moment can be of. */
data class MikvahNights(
    /** The date whose evening begins what she calls tonight: the night in progress until dawn, by day the one ahead. */
    val tonight: LocalDate,
    /**
     * Once a mikvah is due: tonight, by day last night, and until midday after Shabbos or Yom Tov every night since it
     * began, but no night of a fast. None while mikvah night is ahead; with none due, [Snapshot.meantDate]'s.
     */
    val offered: List<LocalDate>,
    /** Nightfall tonight to the minute, while a mikvah is due tonight and it is still ahead: it counts from then. */
    val countsFrom: Instant?,
    /** From day 7's night until a mikvah night postponed to a later date: once they began, a mikvah of them counts. */
    val postponed: OpenEndRange<LocalDate>?,
    /** An open shailah holds the mikvah that is due: she stays separated after it until the answer. */
    val held: Boolean,
) {
    val lastNight: LocalDate get() = tonight.eveningBefore()

    /** The nightfall a mikvah of [night] counts from, while that is still ahead. */
    fun countsFrom(night: LocalDate): Instant? = countsFrom?.takeIf { night == tonight }

    /** The date mikvah night is postponed to, for a mikvah of a [night] before it that counts all the same. */
    fun postponedFrom(night: LocalDate): LocalDate? = postponed?.takeIf { night in it }?.endExclusive
}

/** What an answer to a shailah would lead to. */
data class AnswerPreview(
    /** What Today would show. */
    val today: TodayView,
    /** It would count as a sighting: not once she waits for a hefsek, or on the day of one (ADR 0129). */
    val isSighting: Boolean,
)

/** One day's card. */
data class Day(
    val date: LocalDate,
    /** What kind of day it is, by its daytime, with its Hebrew date. */
    val calendarDay: CalendarDay,
    val standing: StatusLine?,
    val action: Action,
    val onahs: List<OnahDetail>,
    /** The entries filed on [date] by the engine's `entryDate`: a hefsek or mikvah on the day it is for, else its date. */
    val entryIds: List<String>,
    val zmanim: DayBoundaries,
    val counts: DayCounts?,
    /** On a day of the seven days, its bedikos. */
    val sevenDay: SevenDay?,
    /** Mikvah night is on Shabbos or Yom Tov, and this is the day to prepare for it. */
    val preparation: StatusLine.PrepareMikvah?,
    /** This is mikvah night and a shailah, of its cycle or older, is still open: it holds only if the answer is OK. */
    val mikvahHeld: Boolean,
)

/**
 * Everything the app shows about the entries at [place] at [now]: the engine's one answer, which screens only format.
 * Each part is worked out the first time it is read.
 */
class Snapshot internal constructor(
    saved: List<Entry>,
    private val settings: HalachicSettings,
    val place: Place,
    val now: Instant,
    private val clock: HalachicClock,
) {
    private val tz = place.timeZone

    /** The calendar date at [place]. */
    val date: LocalDate = place.dateOf(now)

    /** The day in progress ([HalachicClock.dayInProgress]): today's card is its. */
    val dayInProgress: LocalDate by lazy { clock.dayInProgress(now, place) }

    /** A bedikah made now, for the day in progress. */
    private val bedikahNow: BedikahDate by lazy {
        clock.bedikahDate(now, place, settings.separation.bedikahFrom)
    }

    /** The day a bedikah checked off now is of: the one in progress, or the day before until its bedikah may begin. */
    val bedikahDay: LocalDate by lazy {
        bedikahNow.run { if (tooEarly == null) date else date.plusDays(-1) }
    }

    private val current = EntriesNow(saved, settings, place, now, clock)
    private val entries: List<Entry> get() = current.counted

    /** The days worked out around now. */
    private val near = date.plusDays(-Engine.LOOK_BACK_DAYS)..date.plusDays(Engine.LOOK_AHEAD_DAYS)

    private val timeline: Timeline by lazy { run(near, entries) }

    private val status: Status by lazy { Engine.status(timeline, settings, place, now, clock) }

    val today: Today by lazy {
        Today(
            view = todayView(status, now, entered),
            kind = status.kind,
            dayName = dayName(now, place, clock),
            hebrewDate = clock.classify(now, place).hebrewDate,
            afterOnah =
                (status.bedikahNeeded ?: status.bedikahFirst)?.let {
                    BedikahAfterOnah(it.bedikos, it.start, inOnah = it == status.bedikahFirst)
                },
            sevenDay = sevenDaysNow?.takeUnless { settings.bedikos.keepsNone }?.let { sevenDay(it, bedikahDay) },
            beforeMikvah =
                status.missingBedikos
                    .firstOrNull { it.checkFirst }
                    ?.let { BedikahBeforeMikvah(bedikahDeadline(it.date), it.madeUp) },
            nursing = status.nursing,
            mikvahEnteredId = current.waiting?.id.takeIf { entered != null },
            sevenDaysEndSooner = Caution.SEVEN_DAYS_END_SOONER_HERE.calledFor(status.warnings),
        )
    }

    /** The mikvah she entered ahead, by the facts of now ([entered]). */
    private val entered: StatusLine.MikvahEntered? by lazy { entered(status) }

    /** The mikvah she entered for a night still ahead, while [status] still has one due by then. */
    private fun entered(status: Status): StatusLine.MikvahEntered? {
        val due = status.next as? NextEntry.Mikvah ?: return null
        return current.waiting
            ?.takeIf { settings.fixed.reaches(due.night, it.at) }
            ?.let { StatusLine.MikvahEntered(it.at.roundedLater(), entryDate(it.type, it.at, it.place)) }
    }

    /** [dayInProgress] as a day of the seven days, while a bedikah made now can be one of its own; null otherwise. */
    val sevenDayInProgress: SevenDay? by lazy {
        sevenDaysStillOn(dayInProgress)?.let { sevenDay(it, dayInProgress) }
    }

    /** The days of the seven days so far, and any counted as missed, each with its bedikos, for the week page. */
    val sevenDaysSoFar: List<SevenDay> by lazy {
        val cycle = sevenDaysNow ?: return@lazy emptyList()
        cycle.bedikahDays.filter { it <= bedikahDay }.map { sevenDay(cycle, it) }
    }

    val kavuaSuggestions: List<KavuaPattern> get() = timeline.kavuaSuggestions

    /** The ids of the shailahs still waiting for an answer: not a spot from before a hefsek, which is only kept. */
    val openShailahs: Set<String> by lazy { timeline.pendingShailahIds.toSet() }

    /** Whether she waited for a hefsek at [at]: a spot of then is only kept, and an answer of niddah begins nothing. */
    fun awaitedHefsekAt(at: Instant): Boolean = reaching(at).periodAt(at)?.kind == PeriodKind.NIDDAH

    val ravQuestions: List<RavQuestion> get() = status.ravQuestions
    val kavuahs: List<Kavua> get() = timeline.kavuahs

    /** A time a bedikah counts for [date] at [place], for one she says she did without saying when: its midday. */
    fun bedikahTimeOf(date: LocalDate): Instant = clock.boundaries(date, place).midday

    /** From when the app reminds of the morning bedikah of [date] at [place]: its sunrise. */
    fun morningBedikahFrom(date: LocalDate): Instant = clock.morningBedikahFrom(date, place)

    /** When [date]'s bedikah is due by at [place]: its sunset. */
    fun bedikahDeadline(date: LocalDate): Instant = clock.bedikahDeadline(date, place)

    /** Whether it is too late now for a bedikah of [date]: its sunset is past. */
    fun bedikahOver(date: LocalDate): Boolean =
        date < bedikahNow.date || (date == bedikahNow.date && bedikahNow.afterSunset)

    /** The day the bedikah entry [entryId] is for; null for an entry that is no bedikah. */
    fun bedikahDayOf(entryId: String): LocalDate? = timeline.bedikahDates[entryId]?.date

    /** Whether the bedikah entry [entryId] counts for its day: not too early or too late for it. */
    fun bedikahCounts(entryId: String): Boolean = timeline.bedikahDates[entryId]?.counts == true

    /** The civil date an entry of [type] at [at] in [where] is for ([HalachicClock.entryDate]). */
    fun entryDate(
        type: EntryType,
        at: Instant,
        where: Place,
    ): LocalDate =
        clock.entryDate(type, at, where, settings.separation) {
            reaching(at).cycleAt(at)?.earliestHefsekDate
        }

    /** The civil date she most likely means by an entry of [type] at [at] in [where] ([HalachicClock.meantDate]). */
    fun meantDate(
        type: EntryType,
        at: Instant,
        where: Place,
    ): LocalDate = clock.meantDate(type, at, where)

    /**
     * What each entry of the last [PERIODS_BACK] periods counts for, by id, to compare after an update (ADR 0124): null
     * where it does not count. A bedikah outside the seven days is left out: that follows from her other entries.
     */
    val entryDays: Map<String, EntryDay?> by lazy {
        // A sighting in the seven days or before the mikvah begins a cycle, but not another period.
        val from =
            whole.cycles
                .filterNot { it.isRestart }
                .takeLast(PERIODS_BACK)
                .firstOrNull()
                ?.start
        val recent = entries.filter { from != null && it.at >= from }.map { it.id }.toSet()
        val bedikos =
            whole.bedikahDates
                .filterValues { whole.sevenDaysOn(it.date) != null }
                .mapValues { (_, bedikah) -> EntryDay(bedikah.date).takeIf { bedikah.counts } }
        (whole.entryDays + bedikos).filterKeys { it in recent }
    }

    /** The stretch of Shabbos and Yom Tov that ended before now, until midday of the day after it. */
    private val restJustOver: RestWindow? by lazy {
        clock.restEndedBefore(now, place)?.takeIf { now < clock.boundaries(it.last.plusDays(1), place).midday }
    }

    /** The nights a mikvah entered now can be of. */
    val mikvahNights: MikvahNights by lazy {
        // Far north in summer, nightfall can come after midnight.
        val begun = generateSequence(date) { it.eveningBefore() }.first { nightfall(it) <= now }
        val next = begun.dayOfNightAfter()
        val first = status.cycle?.mikvahNightDate?.takeIf { status.next is NextEntry.Mikvah }
        // On the date of mikvah night she means the night ahead, before dawn too.
        val onItsDate = first == next && date == next
        val tonight = if (now < clock.boundaries(next, place).dawn && !onItsDate) begun else next
        val offered =
            if (first == null) {
                listOf(meantDate(EntryType.MIKVAH, now, place))
            } else {
                // Newest first, without the night of a fast, which is no mikvah night.
                val nights =
                    generateSequence(tonight) { it.eveningBefore() }
                        .takeWhile { it >= first }
                        .filterNot { settings.separation.fastsOn(clock.calendarDayOfNightAfter(it, place)) }
                val from = restJustOver?.eve ?: begun
                val meant = nights.takeWhile { it >= from }.toList()
                meant.ifEmpty { nights.take(1).toList() }.reversed()
            }
        val ahead = nightfall(tonight).takeIf { first != null && tonight in offered && now < it }
        val over = status.cycle?.takeIf { c -> offered.isEmpty() && c.sevenDaysEnd?.let { now >= it } == true }
        val postponed = first?.let { over?.sevenDays?.last()?.rangeUntil(it) }
        MikvahNights(tonight, offered, ahead?.roundedLater(), postponed, held = status.cycle?.mikvahHeld == true)
    }

    /** Whether a new entry of [type], or a shailah [aboutBedikah], needs asking when it was, and what the answers are. */
    fun whenWasIt(
        type: EntryType,
        aboutBedikah: Boolean,
    ): WhenWasIt =
        when (type) {
            EntryType.HEFSEK -> hefsekDays()

            EntryType.MIKVAH -> daysOrKnown(mikvahNights.offered)

            EntryType.BEDIKAH -> timeOfBedikah()

            EntryType.SHAILAH -> if (aboutBedikah) timeOfBedikah() else nowOrKnown()

            EntryType.SIGHTING,
            EntryType.BIRTH,
            EntryType.MISCARRIAGE,
            -> nowOrKnown()

            EntryType.PREGNANCY, EntryType.STOPPED_NURSING, EntryType.MISSED_BEDIKAH -> WhenWasIt.Known
        }

    /** In the seven days, once the sunset of [bedikahDay] is past: a bedikah now is too late for it, or makes up for it. */
    private fun timeOfBedikah(): WhenWasIt {
        val tooLate = sevenDaysNow != null && bedikahOver(bedikahDay) && today.beforeMikvah == null
        return if (tooLate) WhenWasIt.TimeOf(bedikahDay) else nowOrKnown()
    }

    private fun nowOrKnown() = if (restJustOver != null) WhenWasIt.NowOrEarlier else WhenWasIt.Known

    private fun daysOrKnown(dates: List<LocalDate>) = if (dates.size > 1) WhenWasIt.Days(dates) else WhenWasIt.Known

    /** The days a hefsek that is due can be of, from the eve of the stretch just over until the day she means. */
    private fun hefsekDays(): WhenWasIt {
        val rest = restJustOver
        val due = status.next as? NextEntry.Hefsek
        if (rest == null || due == null) return WhenWasIt.Known
        // A day's time for one can be over before the sighting itself.
        val days =
            (maxOf(rest.eve, due.earliestDate)..meantDate(EntryType.HEFSEK, now, place))
                .dropWhile { clock.hefsekDeadline(it, place) < due.earliestDeadline }
        return daysOrKnown(days)
    }

    /**
     * When a hefsek or mikvah of [date] at [where] is saved, having no time of its own: a mikvah into its night, a
     * hefsek now or else before its deadline and after the other entries but [except]. Null for other types.
     */
    fun usualTime(
        type: EntryType,
        date: LocalDate,
        where: Place,
        except: String? = null,
    ): Instant? {
        if (!type.isOfADay) return null
        if (type == EntryType.MIKVAH) {
            val nightfall = nightfall(date, where)
            return now.coerceIn(nightfall, Estimates.intoNight(nightfall))
        }
        val deadline = clock.hefsekDeadline(date, where)
        if (now < deadline) return now
        val last = current.all.filter { it.id != except && it.at < deadline }.maxOfOrNull { it.at }
        val before = Estimates.beforeDeadline(deadline)
        // Just after the last entry, but never past the deadline itself.
        return last?.let { (it + Estimates.MOMENT).coerceAtMost(deadline - 1.milliseconds).coerceAtLeast(before) }
            ?: before
    }

    /**
     * An entry of [type] at [at] in [from], with no time she gave, moved [to] a place: its day's [usualTime] or noon
     * there. If saved ([id]) it passes no other entry, unless a mikvah would be before nightfall and so not count.
     */
    fun timeInPlace(
        type: EntryType,
        at: Instant,
        from: Place,
        to: Place,
        id: String? = null,
    ): Instant {
        val date = entryDate(type, at, from)
        val time = usualTime(type, date, to, except = id) ?: Estimates.noon(date, to)
        if (id == null) return time
        val (before, after) =
            current.all
                .filter { it.id != id }
                .map { it.at }
                .partition { it < at }
        val held =
            time
                .coerceAtMost((after.minOrNull() ?: Instant.DISTANT_FUTURE) - 1.milliseconds)
                .coerceAtLeast((before.maxOrNull() ?: Instant.DISTANT_PAST) + 1.milliseconds)
        val beforeNight = type == EntryType.MIKVAH && !settings.fixed.reaches(nightfall(date, to), held)
        return if (beforeNight) time else held
    }

    /** The date whose card lists each entry, by id. */
    private val cardDates: Map<String, LocalDate> by lazy {
        current.all.associate { it.id to entryDate(it.type, it.at, it.place) }
    }

    /** A day's card: today's from what Today shows now, another's from the middle of its day. */
    fun day(date: LocalDate): Day {
        val zmanim = clock.boundaries(date, place)
        // Days ahead show the next steps on time, as the calendar draws them.
        val ahead = if (date > dayInProgress) projected else entries
        val view = if (date == dayInProgress) today.view else viewAt(zmanim.midday, ahead)
        // One timeline serves both: the cycles from the first entry on, and the onahs of the days either side.
        val from = minOf(cardDates.values.minOrNull() ?: date, date.plusDays(-1))
        val run = Engine.computeTimeline(entries, settings, place, from, date.plusDays(1), clock)
        val ofDay = current.all.filter { cardDates[it.id] == date }.sortedBy { it.at }
        val standing =
            when {
                date >= dayInProgress || view.action != Action.HEFSEK -> view.standing

                // One that counts, also after a bedikah that morning that was not clean.
                ofDay.any { it.type == EntryType.HEFSEK && run.entryDays[it.id] != null } -> StatusLine.HefsekToday

                // Gone by without one, it was a day of the wait: nothing was done on it, nor can be now.
                view.standing == StatusLine.HefsekToday -> StatusLine.AwaitingHefsek

                else -> view.standing
            }
        return Day(
            date = date,
            calendarDay = calendarDay(date),
            standing = standing,
            action = view.action,
            onahs = onahsOn(date, (run.onahs + run.checks).sortedBy { it.start }, tz) { cardDates[it] },
            entryIds = ofDay.map { it.id },
            zmanim = zmanim,
            counts = run.dayCounts(date, DAY_CARD_INTERVALS),
            // A record of the day: its bedikos stay once the mikvah has ended the seven days.
            sevenDay = run.sevenDaysOn(date)?.let { sevenDay(it, date) },
            preparation = run.cycles.firstNotNullOfOrNull { it.preparationOn(date) },
            mikvahHeld = run.cycles.any { it.mikvahHeld && it.isMikvahNight(date) },
        )
    }

    /** The next day from today on whose day onah is onah beinonis; null when none is, as far ahead as is worked out. */
    fun nextOnahBeinonis(): LocalDate? =
        timeline.onahs
            .firstOrNull { onah ->
                onah.slot.onah == Onah.DAY && onah.slot.dayDate >= dayInProgress &&
                    onah.reasons.any { it is Reason.OnahBeinonis }
            }?.slot
            ?.dayDate

    /** The days whose card lists a bedikah answered niddah. */
    private val daysNotClean: Set<LocalDate> by lazy {
        current.all
            .filter { it.asksAboutBedikah(ShailahOutcome.NIDDAH) }
            .map { cardDates.getValue(it.id) }
            .toSet()
    }

    /** The calendar's tints of [date]; the days ahead show the next steps on time. */
    fun tints(date: LocalDate): DayTints {
        val range =
            calendarRun?.takeIf { date in it.days }
                ?: CalendarRun(around(date), this).also { calendarRun = it }
        val tints = dayTints(date, range.timeline, tz, now, range.projection)
        return tints.copy(bedikahNotClean = date in daysNotClean)
    }

    /** What kind of day [date] is at [place], by its daytime. */
    fun calendarDay(date: LocalDate): CalendarDay = clock.calendarDay(date, place)

    /** When Shabbos or Yom Tov begins or ends on [date], as [HalachicClock.restTimeOn] has it. */
    fun restTime(date: LocalDate): RestTime? = clock.restTimeOn(date, place)

    /** It is Shabbos or Yom Tov at [place] now, from candle lighting to havdalah. */
    val resting: Boolean get() = dayName(now, place, clock).let { it == DayName.Shabbos || it == DayName.YomTov }

    /** [date], or the last weekday before it when it is Shabbos or Yom Tov at [place]. */
    fun weekdayBy(date: LocalDate): LocalDate = clock.weekdayBy(date, place)

    /** Reminder occasions from yesterday through [days] days ahead, at most as far as the onahs are worked out. */
    fun occasions(days: Int): List<Occasion> {
        require(days <= Engine.LOOK_AHEAD_DAYS) { "onahs are worked out ${Engine.LOOK_AHEAD_DAYS} days ahead" }
        return occasions(
            timeline,
            // From nightfall on, what a mikvah entered ahead brings: the phone may not work them out again until then.
            entriesWithMikvah?.let { run(near, it) } ?: timeline,
            status,
            place,
            clock,
            now,
            date.plusDays(-1),
            date.plusDays(days),
            settings,
        )
    }

    /** What would follow if the shailah [shailahId] were answered [outcome]. */
    fun preview(
        shailahId: String,
        outcome: ShailahOutcome,
    ): AnswerPreview {
        val shailah =
            requireNotNull(
                entries.find { it.id == shailahId && it.type == EntryType.SHAILAH },
            ) { "No shailah $shailahId" }
        val answered = entries.map { if (it.id == shailahId) it.copy(outcome = outcome) else it }
        val answeredTimeline = run(near, answered)
        val answeredStatus = Engine.status(answeredTimeline, settings, place, now, clock)
        return AnswerPreview(
            todayView(answeredStatus, now, entered(answeredStatus)),
            isSighting =
                reaching(shailah.at, answeredTimeline) { run(place.dateOf(shailah.at)..near.endInclusive, answered) }
                    .cycles
                    .any { it.startEntryId == shailahId },
        )
    }

    /**
     * The hefsek and mikvah that most likely closed a past period begun at [start], judged by the entries up to it.
     * With [fitsOnly], only when mikvah night comes before [limit]; otherwise each is held just before [limit].
     */
    fun closing(
        start: Instant,
        limit: Instant,
        fitsOnly: Boolean,
    ): List<Pair<EntryType, Instant>> {
        fun upTo(t: Instant) = entries.filter { it.at <= t }
        val justAfter = start + Estimates.MOMENT
        val after = Engine.status(upTo(justAfter), settings, place, justAfter, clock).next
        if (after !is NextEntry.Hefsek) return emptyList()
        val hefsek = Estimates.beforeDeadline(after.earliestDeadline)
        if (fitsOnly && hefsek >= limit) return emptyList()
        val hefsekAt = minOf(hefsek, Estimates.hefsekBefore(limit))
        val mikvahAt = mikvahAfter(upTo(hefsekAt), hefsekAt) ?: return emptyList()
        if (fitsOnly && mikvahAt >= limit) return emptyList()
        return listOf(EntryType.HEFSEK to hefsekAt, EntryType.MIKVAH to minOf(mikvahAt, Estimates.mikvahBefore(limit)))
    }

    /** When a past period that began on [date] by day or at night ([onah]) is saved: midday, or into the night. */
    fun pastPeriodTime(
        date: LocalDate,
        onah: Onah,
    ): Instant {
        val day = clock.boundaries(date, place)
        return if (onah == Onah.DAY) day.midday else Estimates.intoNight(day.nightfall)
    }

    private var calendarRun: CalendarRun? = null

    private fun nightfall(
        evening: LocalDate,
        where: Place = place,
    ): Instant = clock.boundaries(evening, where).nightfall

    /** What Today would show at [at] from [with]. */
    private fun viewAt(
        at: Instant,
        with: List<Entry>,
    ): TodayView = todayView(Engine.status(with, settings, place, at, clock), at)

    /** The entries with the next steps on time, for the days ahead: see [projectedEntries]. */
    private val projected: List<Entry> by lazy { projectedEntries() ?: entries }

    /** The entries with the mikvah she entered ahead at its nightfall; null when none is due. */
    private val entriesWithMikvah: List<Entry>? by lazy {
        current.waiting?.takeIf { entered != null }?.let { entries + it.copy(estimated = true) }
    }

    /** The cycle whose seven days hold [bedikahDay], with bedikos still to check off. */
    private val sevenDaysNow: Cycle? by lazy { sevenDaysStillOn(bedikahDay) }

    /** The cycle whose seven days hold [date], unless by now the mikvah ended them, or a sighting did after midnight. */
    private fun sevenDaysStillOn(date: LocalDate): Cycle? =
        timeline.sevenDaysOn(date)?.takeIf { it == status.cycle && status.kind != PeriodKind.PERMITTED }

    /** The bedikah entries of [date], a day of [cycle]'s seven days, and the times she keeps on it. */
    private fun sevenDay(
        cycle: Cycle,
        date: LocalDate,
    ): SevenDay {
        val bedikos =
            timeline.bedikahDates.filterValues { it.date == date }.map { (id, d) ->
                BedikahFact(id, d)
            }
        return SevenDay(
            date,
            cycle.bedikahDayNumber(date),
            bedikos,
            cycle.keptOn(date, settings.bedikos),
            isToday = date == entryDate(EntryType.BEDIKAH, now, place),
        )
    }

    /**
     * For the days ahead, the next steps on time, a hefsek and then the mikvah, with every open shailah answered OK, as
     * the night holds only then; or as things stand, with the mikvah she entered ahead. Null when neither is due.
     */
    private fun projectedEntries(): List<Entry>? {
        entriesWithMikvah?.let { return it }
        val next = status.next
        val hefsekAt =
            (next as? NextEntry.Hefsek)?.let { h ->
                h.deadlines(clock, place).map { Estimates.beforeDeadline(it.second) }.first { it > now }
            }
        val mikvahAt =
            if (hefsekAt == null) {
                (next as? NextEntry.Mikvah)?.night?.let(Estimates::intoNight)
            } else {
                mikvahAfter(entries, hefsekAt)
            }
        val projected =
            listOfNotNull(
                hefsekAt?.let { estimate(EntryType.HEFSEK, it) },
                mikvahAt?.let { estimate(EntryType.MIKVAH, it) },
            )
        if (projected.isEmpty()) return null
        val answered =
            entries.map {
                val open = it.type == EntryType.SHAILAH && it.outcome == ShailahOutcome.PENDING
                if (open) it.copy(outcome = ShailahOutcome.CONTINUE) else it
            }
        return answered + projected
    }

    /** A hefsek or mikvah drawn on the calendar's days ahead, at [at]; never saved. */
    private fun estimate(
        type: EntryType,
        at: Instant,
    ) = Entry("estimated-${type.name.lowercase()}", type, at, place, estimated = true)

    /** When the mikvah would be after a hefsek at [hefsekAt] added to [before]: half an hour into mikvah night. */
    private fun mikvahAfter(
        before: List<Entry>,
        hefsekAt: Instant,
    ): Instant? {
        val hefsek = estimate(EntryType.HEFSEK, hefsekAt)
        val after = Engine.status(before + hefsek, settings, place, hefsekAt + Estimates.MOMENT, clock)
        return (after.next as? NextEntry.Mikvah)?.night?.let(Estimates::intoNight)
    }

    /** One engine run around the month of a date, [WINDOW_MONTHS] either side, and its projection. */
    private class CalendarRun(
        val days: ClosedRange<LocalDate>,
        snapshot: Snapshot,
    ) {
        val timeline = snapshot.run(days, snapshot.entries)
        val projection = snapshot.projected.takeIf { it !== snapshot.entries }?.let { snapshot.run(days, it) }
    }

    private fun run(
        days: ClosedRange<LocalDate>,
        with: List<Entry>,
    ): Timeline = Engine.computeTimeline(with, settings, place, days.start, days.endInclusive, clock)

    /** One run over all her entries. */
    private val whole: Timeline by lazy { run(entries.firstDate(place, date)..date, entries) }

    /** [nearby], the timeline around now, or where [at] is from before it an [older] one: a shailah can be of any age. */
    private fun reaching(
        at: Instant,
        nearby: Timeline = timeline,
        older: () -> Timeline = { whole },
    ): Timeline = if (place.dateOf(at) >= near.start) nearby else older()

    private fun around(date: LocalDate): ClosedRange<LocalDate> {
        val month = date.yearMonth
        val first = month.minus(WINDOW_MONTHS, DateTimeUnit.MONTH).firstDay
        return first..month.plus(WINDOW_MONTHS, DateTimeUnit.MONTH).lastDay
    }

    private companion object {
        /** The engine walks the whole history whatever the range, so one run covers this many months either side. */
        const val WINDOW_MONTHS = 3

        /** The intervals between periods a day card lists, newest first. */
        const val DAY_CARD_INTERVALS = 3

        /** How far back an update's changes are shown to her. */
        const val PERIODS_BACK = 3
    }
}

/**
 * Where an entry with no time of its own goes: half an hour inside the night or ahead of a deadline, a moment past
 * another entry, or held just before a limit.
 */
object Estimates {
    private val MARGIN = 30.minutes

    private const val NOON = 12

    /** A step past an entry, to place or check the next; the mikvah is held one before a limit, the hefsek two. */
    internal val MOMENT = 1.minutes

    /** An estimated mikvah held just before a [limit] (the next period, or now). */
    internal fun mikvahBefore(limit: Instant): Instant = limit - MOMENT

    /** An estimated hefsek held just before a [limit], a moment ahead of the mikvah held there. */
    internal fun hefsekBefore(limit: Instant): Instant = mikvahBefore(limit) - MOMENT

    /** An entry with no time of its own before a [deadline], such as a hefsek: half an hour ahead of it. */
    fun beforeDeadline(deadline: Instant): Instant = deadline - MARGIN

    /** An entry with no time of its own at night, such as a mikvah: half an hour after [nightfall], well inside it. */
    fun intoNight(nightfall: Instant): Instant = nightfall + MARGIN

    /** An entry of [date] at [place] whose time she has still to choose: noon. */
    fun noon(
        date: LocalDate,
        place: Place,
    ): Instant = date.atTime(NOON, 0).instantIn(place.timeZone)
}
