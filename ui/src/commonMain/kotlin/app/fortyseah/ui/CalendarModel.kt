package app.fortyseah.ui

import app.fortyseah.calendar.ui.model.MonthGrid
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.slot
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.DayName
import app.fortyseah.engine.facts.DayTints
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.facts.OnahDetail
import app.fortyseah.engine.facts.SevenDay
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.rules.DayCounts
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PlaceLeft
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.afterMove
import app.fortyseah.places.Place
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.PlacesLeftCodec
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.bedikahTicks
import app.fortyseah.ui.model.read
import app.fortyseah.ui.model.tintedGrid
import app.fortyseah.zmanim.CalendarDay
import app.fortyseah.zmanim.DayBoundaries
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.zmanimDay
import app.fortyseah.zmanim.ui.place.LocationKeeper
import app.fortyseah.zmanim.upFrom
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** The Today screen's content for one moment. */
data class TodayState(
    val view: TodayView,
    /** The day in progress at the place, for the day card behind Today's Why. */
    val date: LocalDate,
    /** The date line: what people call the day now, and the Hebrew date. */
    val dayName: DayName,
    val hebrewDate: HebrewLocalDate,
    val place: Place,
    /** The bedikos to check off in the seven days, after an onah or before the mikvah; none otherwise. */
    val ticks: List<BedikahTick> = emptyList(),
    /** The [ticks] are of a day of the seven days, or it has none: the week page is open to her. */
    val inSevenDays: Boolean = false,
    /** That day once its sunset is past, when the count line is already of the next. */
    val endedDay: SevenDay? = null,
)

/** The day card's content for one civil date. */
data class DayState(
    val date: LocalDate,
    /** What kind of day it is, with its Hebrew date and any holiday. */
    val calendarDay: CalendarDay,
    val status: StatusLine?,
    val onahs: List<OnahDetail>,
    val entries: List<StoredEntry>,
    val zmanim: DayBoundaries,
    val counts: DayCounts?,
    /** The day has not begun: no round button. */
    val isFuture: Boolean,
    /** The day's bedikah may not begin yet: none to check off. */
    val bedikosAhead: Boolean,
    val action: Action,
    val place: Place,
    /** The day's bedikos, on a day of the seven days; none on other days. */
    val bedikos: List<BedikahTick> = emptyList(),
    /** Mikvah night is on Shabbos or Yom Tov, and this is the day to prepare for it. */
    val preparation: StatusLine.PrepareMikvah? = null,
    /** This is mikvah night and a shailah, of its cycle or older, is still open: it holds only if the answer is OK. */
    val mikvahHeld: Boolean = false,
    /** Those of [entries] that are shailahs still waiting for an answer. */
    val openShailahs: Set<String> = emptySet(),
)

/** This moment in whole milliseconds, rounded up: the store drops the rest, putting one at nightfall just before it. */
internal fun Instant.wholeMillisUp(): Instant =
    upFrom(Instant.fromEpochMilliseconds(toEpochMilliseconds()), 1.milliseconds)

/**
 * The calendar this phone holds, as the engine answers about it: where its times are worked out for, and what Today,
 * a day's card and a month show.
 */
@OptIn(ModelWorkings::class)
class CalendarModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val settings: SettingsModel,
    private val locations: LocationKeeper,
) {
    /** Kept while the settings stay the same: it caches the zmanim that take most of an engine run. Not thread-safe. */
    private fun halachicClock(rules: HalachicSettings = settings.halachic()): HalachicClock =
        kept?.takeIf { it.rules == rules.time } ?: HalachicClock(rules.time).also { kept = it }

    private var kept: HalachicClock? = null

    /**
     * The engine's answer about the entries at [at] in the calendar's [place]; null with no place. Kept while nothing
     * it depends on changes, so paging the calendar reuses its runs. Not thread-safe.
     */
    @ModelWorkings
    internal fun snapshot(at: Instant = core.now()): Snapshot? {
        val place = place() ?: return null
        val key = SnapshotKey(store.entries.forEngine(), place, placesLeft(), settings.halachic(), at)
        snapshotKept?.takeIf { it.first == key }?.let { return it.second }
        return snapshotOf(place, at).also { snapshotKept = key to it }
    }

    /** The engine's answer about [entries], the stored ones unless given, at [place] at [at]. */
    @ModelWorkings
    internal fun snapshotOf(
        place: Place,
        at: Instant = core.now(),
        entries: List<Entry> = store.entries.forEngine(),
    ): Snapshot {
        val rules = settings.halachic()
        return Engine.snapshot(entries, rules, place, at, halachicClock(rules), placesLeft())
    }

    private data class SnapshotKey(
        val entries: List<Entry>,
        val place: Place,
        val left: List<PlaceLeft>,
        val settings: HalachicSettings,
        val at: Instant,
    )

    private var snapshotKept: Pair<SnapshotKey, Snapshot>? = null

    /** Where the calendar's times are worked out for: here, or while another's is shown, by its latest entry so far. */
    fun place(): Place? = theirPlaces().lastOrNull()?.second ?: locations.place

    /** While another's calendar is shown, where she was at each of its entries so far, in order; none otherwise. */
    private fun theirPlaces(): List<Pair<Instant, Place>> =
        if (core.viewing) {
            // A mikvah entered ahead says where she was when she saved it, not at its nightfall.
            store.entries
                .active()
                .map { (if (it.type == EntryType.MIKVAH) minOf(it.at, it.updatedAt) else it.at) to it.place }
                .filter { (then, _) -> then <= core.now() }
                .sortedBy { (then, _) -> then }
        } else {
            emptyList()
        }

    /** The places left on the way to [place]: kept as this phone moved, or by another's entries, as [place] is. */
    internal fun placesLeft(): List<PlaceLeft> =
        if (core.viewing) {
            theirPlaces().zipWithNext().fold(emptyList()) { left, (before, now) ->
                left.afterMove(from = before.second, to = now.second, at = now.first)
            }
        } else {
            store.settings.read(PhoneValue.PLACES_LEFT, PlacesLeftCodec::decode).orEmpty()
        }

    /** This phone moved from [from] to [to]: the places left are kept, as an onah of that trip can go by them. */
    internal fun left(
        from: Place,
        to: Place,
    ) = store.settings.put(PhoneValue.PLACES_LEFT, PlacesLeftCodec.encode(placesLeft().afterMove(from, to, core.now())))

    /** The Today screen at [now], or null with no place to work out times for. */
    fun today(now: Instant = core.now()): TodayState? {
        val snapshot = snapshot(now) ?: return null
        val today = snapshot.today
        val ticks = ticksAt(snapshot, today.sevenDay)
        return TodayState(
            today.view,
            snapshot.dayInProgress,
            today.dayName,
            today.hebrewDate,
            snapshot.place,
            ticks,
            inSevenDays = today.sevenDay != null,
            endedDay =
                today.sevenDay?.takeIf { day ->
                    now >= snapshot.bedikahDeadline(day.date) && ticks.all { it.slot in DAY_SLOTS }
                },
        )
    }

    /**
     * The bedikos to check off: those an onah calls for while it does, else those she keeps on [sevenDay], or the one
     * before the mikvah that makes up for it, to do or done since its sunset.
     */
    @ModelWorkings
    internal fun ticksAt(
        snapshot: Snapshot,
        sevenDay: SevenDay?,
    ): List<BedikahTick> {
        val stored = store.entries.active()
        snapshot.today.afterOnah?.let { afterOnah ->
            val since = stored.filter { it.at >= afterOnah.since }
            return bedikahTicks(List(afterOnah.count) { BedikahSlot.AfterOnah }, since)
                .map { it.copy(inOnah = afterOnah.inOnah) }
        }
        snapshot.today.beforeMikvah?.let { before ->
            val ticks = bedikahTicks(listOf(BedikahSlot.BeforeMikvah), stored.filter { it.at >= before.since })
            // One made in another slot leaves nothing to check off here.
            if (!before.made || ticks.none { it.state == TickState.OPEN }) return ticks
        }
        return sevenDay?.let { dayTicks(it, stored) }.orEmpty()
    }

    /**
     * A day of the seven days' bedikos: those she keeps, and any other recorded in a slot of the day, from [stored] as
     * the engine files them, marked when too late.
     */
    @ModelWorkings
    internal fun dayTicks(
        day: SevenDay,
        stored: List<StoredEntry>,
    ): List<BedikahTick> {
        val facts = day.bedikos.associateBy { it.entryId }
        val entries = stored.filter { it.id in facts }
        val slots = DAY_SLOTS.filter { s -> s in day.times.map { it.slot } || entries.any { it.bedikahSlot == s } }
        return bedikahTicks(slots, entries) { facts.getValue(it.id) }
    }

    /**
     * The month running over [days]; null with no place to work out times for. Kept with the snapshot it was drawn from,
     * so paging back costs nothing. Not thread-safe.
     */
    fun month(
        days: ClosedRange<LocalDate>,
        now: Instant = core.now(),
    ): MonthGrid<DayTints>? {
        val snapshot = snapshot(now) ?: return null
        if (gridsOf !== snapshot) {
            grids.clear()
            gridsOf = snapshot
        }
        return grids.getOrPut(days) { tintedGrid(days, snapshot) }
    }

    private var gridsOf: Snapshot? = null
    private val grids = mutableMapOf<ClosedRange<LocalDate>, MonthGrid<DayTints>>()

    /** The next day with onah beinonis by day, if one is ahead. */
    fun nextOnahBeinonis(now: Instant): LocalDate? = snapshot(now)?.nextOnahBeinonis()

    /** The day card for [date], or null with no place. */
    fun day(
        date: LocalDate,
        now: Instant = core.now(),
    ): DayState? {
        val snapshot = snapshot(now) ?: return null
        val day = snapshot.day(date)
        val stored = store.entries.active().associateBy { it.id }
        return DayState(
            date = date,
            calendarDay = day.calendarDay,
            status = day.standing,
            onahs = day.onahs,
            entries = day.entryIds.mapNotNull(stored::get),
            zmanim = day.zmanim,
            counts = day.counts,
            isFuture = date > snapshot.dayInProgress,
            bedikosAhead = date > snapshot.bedikahDay,
            action = day.action,
            place = snapshot.place,
            bedikos = day.sevenDay?.let { dayTicks(it, stored.values.toList()) }.orEmpty(),
            preparation = day.preparation,
            mikvahHeld = day.mikvahHeld,
            openShailahs = day.entryIds.intersect(snapshot.openShailahs),
        )
    }

    fun ravQuestions(now: Instant = core.now()): List<RavQuestion> = snapshot(now)?.ravQuestions.orEmpty()

    /** The Zmanim tab for [date] at [place]. */
    fun zmanim(
        date: LocalDate,
        place: Place,
        full: Boolean,
    ): ZmanimDay = zmanimDay(date, place, halachicClock(), if (full) settings.shitos() else emptyMap())

    /** The day an entry of [type] at [at] is of as the engine counts it ([entryDate]), wherever one is named. */
    fun entryDay(
        type: EntryType,
        at: Instant,
        place: Place,
    ): LocalDate = snapshotOf(place).entryDate(type, at, place)

    /** The day she most likely means by an entry of [type] at [at] in [place] ([Snapshot.meantDate]). */
    @ModelWorkings
    internal fun meantDate(
        type: EntryType,
        at: Instant,
        place: Place,
    ): LocalDate = snapshotOf(place).meantDate(type, at, place)

    /** The nights a mikvah entered now at [place] can be of, as if [changing], a saved entry, were not there. */
    fun mikvahNights(
        place: Place,
        changing: StoredEntry?,
    ): MikvahNights = snapshotOf(place, entries = entriesBut(changing)).mikvahNights

    /** The stored entries without [changing], the one being changed. */
    @ModelWorkings
    internal fun entriesBut(changing: StoredEntry?): List<Entry> =
        store.entries.forEngine().filter { it.id != changing?.id }

    /** When a hefsek or mikvah of [date] at [place] is saved ([Snapshot.usualTime]); null for other types. */
    internal fun usualTime(
        type: EntryType,
        date: LocalDate,
        place: Place,
        except: String? = null,
    ): Instant? = snapshotOf(place).usualTime(type, date, place, except)?.wholeMillisUp()

    /** Sunset on [date] at [place] to the minute, for the helper line under the entry form. */
    fun sunset(
        date: LocalDate,
        place: Place,
    ): Instant = Zman.SUNSET.rounded(halachicClock().boundaries(date, place).sunset)
}
