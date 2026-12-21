package app.fortyseah.engine.facts

import app.fortyseah.engine.Engine
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.BedikahDate
import app.fortyseah.engine.rules.BedikahFrom
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.DayCounts
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Kavua
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.NextEntry
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.bedikahDate
import app.fortyseah.engine.rules.bedikahDates
import app.fortyseah.engine.rules.bedikahDeadline
import app.fortyseah.engine.rules.bedikahStart
import app.fortyseah.engine.rules.dayCounts
import app.fortyseah.engine.rules.deadlines
import app.fortyseah.engine.rules.entryDate
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.engine.rules.meantDate
import app.fortyseah.engine.rules.sevenDaysOn
import app.fortyseah.engine.time.DayBoundaries
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.plusDays
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A bedikah entry of a day of the seven days, and whether it came too late or too early for that day ([BedikahDate]). */
data class BedikahFact(
    val entryId: String,
    val tooLate: Boolean,
    val tooEarly: BedikahFrom?,
    /** It counts for its day ([BedikahDate.counts]). */
    val counts: Boolean,
)

/** Day [day] of the seven days, on [date], with the bedikah entries that are for it. */
data class SevenDay(
    val date: LocalDate,
    val day: Int,
    val bedikos: List<BedikahFact>,
)

/** The [count] bedikos an onah calls for after it, from the entries since [since]. */
data class BedikahAfterOnah(
    val count: Int,
    val since: Instant,
)

/** What Today shows at the snapshot's moment. */
data class Today(
    val view: TodayView,
    val kind: PeriodKind,
    /** What people call the day now: the calendar's weekday, or Shabbos, Yom Tov and the night after them. */
    val dayName: DayName,
    /** The Hebrew date, which changes at sunset. */
    val hebrewDate: HebrewLocalDate,
    /** The bedikos an onah calls for now; when null, the day's own in the seven days ([sevenDay]). */
    val afterOnah: BedikahAfterOnah?,
    val sevenDay: SevenDay?,
    /** In the 24 months after a birth, still counted as nursing. */
    val nursing: Boolean,
)

/** One day's card. */
data class Day(
    val date: LocalDate,
    /** The Hebrew date whose daytime falls on [date]. */
    val hebrewDate: HebrewLocalDate,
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
    /** This is mikvah night and a shailah of its cycle is still open: it holds only if the answer is OK. */
    val mikvahHeld: Boolean,
)

/**
 * Everything the app shows about [entries] at [place] at [now]: the engine's one answer, which screens only format.
 * Each part is worked out the first time it is read.
 */
class Snapshot internal constructor(
    private val entries: List<Entry>,
    private val settings: HalachicSettings,
    val place: Place,
    val now: Instant,
    private val clock: HalachicClock,
) {
    private val tz = place.timeZone

    /** The calendar date at [place]. */
    val date: LocalDate = place.dateOf(now)

    private val timeline: Timeline by lazy {
        Engine.computeTimeline(
            entries,
            settings,
            place,
            date.plusDays(-Engine.LOOK_BACK_DAYS),
            date.plusDays(Engine.LOOK_AHEAD_DAYS),
            clock,
        )
    }

    private val status: Status by lazy { Engine.status(timeline, entries, settings, place, now, clock) }

    val today: Today by lazy {
        Today(
            view = todayView(status, place, now),
            kind = status.kind,
            dayName = dayName(now, place, clock),
            hebrewDate = clock.classify(now, place).hebrewDate,
            afterOnah = status.bedikahNeeded?.let { BedikahAfterOnah(it.bedikos, it.start) },
            sevenDay = sevenDaysNow?.let { sevenDay(it, date) },
            nursing = status.nursing,
        )
    }

    /** The days of the seven days so far, each with its bedikos, for the week page; empty outside them. */
    val sevenDaysSoFar: List<SevenDay> by lazy {
        val cycle = sevenDaysNow ?: return@lazy emptyList()
        cycle.bedikahDays.filter { it <= date }.map { sevenDay(cycle, it) }
    }

    val kavuaSuggestions: List<KavuaPattern> get() = timeline.kavuaSuggestions

    /** The questions for her rav that the notices raise up to now ([Status.ravQuestions]). */
    val ravQuestions: List<RavQuestion> get() = status.ravQuestions
    val kavuahs: List<Kavua> get() = timeline.kavuahs

    /** A time a bedikah counts for [date] at [place], for one she says she did without saying when: its midday. */
    fun bedikahTimeOf(date: LocalDate): Instant = clock.boundaries(date, place).midday

    /** When a bedikah of [date] may begin at [place], by the setting: sunrise or dawn. */
    fun bedikahStart(date: LocalDate): Instant = clock.bedikahStart(date, place, settings.separation.bedikahFrom)

    /** When [date]'s bedikah is due by at [place]: its sunset. */
    fun bedikahDeadline(date: LocalDate): Instant = clock.bedikahDeadline(date, place)

    /** The day the bedikah entry [entryId] is for; null for an entry that is no bedikah. */
    fun bedikahDayOf(entryId: String): LocalDate? = bedikahDates[entryId]?.date

    /** Whether the bedikah entry [entryId] counts for its day: not too early or too late for it. */
    fun bedikahCounts(entryId: String): Boolean = bedikahDates[entryId]?.counts == true

    /** The day a bedikah at [at] in [where] is for, and whether it came too late or too early for it. */
    fun bedikahDate(
        at: Instant,
        where: Place,
    ): BedikahDate = clock.bedikahDate(at, where, settings.separation.bedikahFrom)

    /** The civil date an entry of [type] at [at] in [where] is for ([HalachicClock.entryDate]). */
    fun entryDate(
        type: EntryType,
        at: Instant,
        where: Place,
    ): LocalDate = clock.entryDate(type, at, where)

    /** The civil date she most likely means by an entry of [type] at [at] in [where] ([HalachicClock.meantDate]). */
    fun meantDate(
        type: EntryType,
        at: Instant,
        where: Place,
    ): LocalDate = clock.meantDate(type, at, where)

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
            val nightfall = clock.boundaries(date, where).nightfall
            return now.coerceIn(nightfall, Estimates.intoNight(nightfall))
        }
        val deadline = clock.hefsekDeadline(date, where)
        if (now < deadline) return now
        val last = entries.filter { it.id != except && it.at < deadline }.maxOfOrNull { it.at }
        val before = Estimates.beforeDeadline(deadline)
        // Just after the last entry, but never past the deadline itself.
        return last?.let { (it + Estimates.MOMENT).coerceAtMost(deadline - 1.milliseconds).coerceAtLeast(before) }
            ?: before
    }

    /** A day's card: today's from what Today shows now, another's from the middle of its day. */
    fun day(date: LocalDate): Day {
        val zmanim = clock.boundaries(date, place)
        // Days ahead show the next steps on time, as the calendar draws them.
        val ahead = if (date > this.date) projected else entries
        val view = if (date == this.date) today.view else viewAt(zmanim.midday, ahead)
        val dates = entries.associate { it.id to clock.entryDate(it.type, it.at, it.place) }
        // One timeline serves both: the cycles from the first entry on, and the onahs of the days either side.
        val from = minOf(dates.values.minOrNull() ?: date, date.plusDays(-1))
        val run = Engine.computeTimeline(entries, settings, place, from, date.plusDays(1), clock)
        return Day(
            date = date,
            hebrewDate = clock.hebrewDate(date),
            standing = view.standing,
            action = view.action,
            onahs = onahsOn(date, run.onahs, tz) { dates[it] },
            entryIds = entries.filter { dates[it.id] == date }.sortedBy { it.at }.map { it.id },
            zmanim = zmanim,
            counts = run.dayCounts(date, DAY_CARD_INTERVALS),
            // A record of the day: its bedikos stay once the mikvah has ended the seven days.
            sevenDay = run.sevenDaysOn(date)?.let { sevenDay(it, date) },
            preparation = run.cycles.firstNotNullOfOrNull { it.preparationOn(date) },
            mikvahHeld = run.cycles.any { it.mikvahNightHeld && it.mikvahNightDate == date },
        )
    }

    /** The calendar's tints of [date]; the days ahead show the next steps on time. */
    fun tints(date: LocalDate): DayTints {
        val range =
            calendarRun?.takeIf { date in it.days }
                ?: CalendarRun(around(date), this).also { calendarRun = it }
        return dayTints(date, range.timeline, tz, now, range.projection)
    }

    /** Reminder occasions from yesterday through [days] days ahead. */
    fun occasions(days: Int): List<Occasion> =
        occasions(
            timeline,
            status,
            place,
            clock,
            now,
            date.plusDays(-1),
            date.plusDays(days),
            settings.separation.bedikahFrom,
        )

    /** What Today would show if the shailah [shailahId] were answered [outcome]. */
    fun preview(
        shailahId: String,
        outcome: ShailahOutcome,
    ): TodayView =
        todayView(Engine.previewShailah(entries, settings, place, now, shailahId, outcome, clock), place, now)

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

    /** What Today would show at [at] from [with]. */
    private fun viewAt(
        at: Instant,
        with: List<Entry>,
    ): TodayView = todayView(Engine.status(with, settings, place, at, clock), place, at)

    /** The entries with the next steps on time, for the days ahead: see [projectedEntries]. */
    private val projected: List<Entry> by lazy { projectedEntries() ?: entries }

    /** The cycle whose seven days hold today, with bedikos still to check off: none once the mikvah ended them. */
    private val sevenDaysNow: Cycle? by lazy {
        timeline
            .sevenDaysOn(
                date,
            )?.takeIf { status.kind != PeriodKind.PERMITTED }
    }

    /** The bedikah entries of [date], a day of [cycle]'s seven days. */
    private fun sevenDay(
        cycle: Cycle,
        date: LocalDate,
    ): SevenDay {
        val bedikos =
            bedikahDates.filterValues { it.date == date }.map { (id, d) ->
                BedikahFact(id, d.afterSunset, d.tooEarly, d.counts)
            }
        return SevenDay(date, cycle.bedikahDayNumber(date), bedikos)
    }

    /** Every bedikah entry's day, by id. */
    private val bedikahDates: Map<String, BedikahDate> by lazy {
        clock.bedikahDates(entries, settings.separation.bedikahFrom)
    }

    /**
     * For the days ahead, the next steps on time: while a hefsek is due, one half an hour before its next deadline
     * still ahead; then the mikvah on mikvah night. Null when neither is due.
     */
    private fun projectedEntries(): List<Entry>? {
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
                hefsekAt?.let { Entry(ESTIMATED_HEFSEK, EntryType.HEFSEK, it, place) },
                mikvahAt?.let { Entry(ESTIMATED_MIKVAH, EntryType.MIKVAH, it, place) },
            )
        return projected.takeIf { it.isNotEmpty() }?.let { entries + it }
    }

    /** When the mikvah would be after a hefsek at [hefsekAt] added to [before]: half an hour into mikvah night. */
    private fun mikvahAfter(
        before: List<Entry>,
        hefsekAt: Instant,
    ): Instant? {
        val hefsek = Entry(ESTIMATED_HEFSEK, EntryType.HEFSEK, hefsekAt, place)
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

        /** The ids of the hefsek and mikvah drawn on the calendar's days ahead; never saved. */
        const val ESTIMATED_HEFSEK = "estimated-hefsek"
        const val ESTIMATED_MIKVAH = "estimated-mikvah"
    }
}

/**
 * Where an entry with no time of its own goes: half an hour inside the night or ahead of a deadline, a moment past
 * another entry, or held just before a limit.
 */
object Estimates {
    private val MARGIN = 30.minutes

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
}
