package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.asksAboutBedikah
import app.fortyseah.engine.rules.isBedikah
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Where one bedikah stands: still to do, checked off, or held by a shailah about it until the rav answers. */
enum class TickState {
    OPEN,
    DONE,
    QUESTION,
}

/** A personal record (spec, "Check-off screens"): it changes no calculation, except the bedikah an onah requires. */
data class BedikahTick(
    val slot: BedikahSlot,
    val state: TickState,
    val entry: StoredEntry? = null,
    /** Checked off after that day's sunset: a quiet hint, so she can fix the time if it was earlier. */
    val afterSunset: Boolean = false,
)

/** One day of the seven days on the week sheet: its [number], 1 to 7, and its bedikos. */
data class BedikahDay(
    val date: LocalDate,
    val number: Int,
    val ticks: List<BedikahTick>,
    val isToday: Boolean,
)

/** The number of the day's bedikah that goes before sunset: the second, the afternoon one. */
const val SUNSET_SLOT = 2

/**
 * The day's bedikos in the seven days: morning and before sunset (Shulchan Aruch, Yoreh De'ah 196:4; Code of Jewish
 * Family Purity, p. 31). A personal record: only a missing one on day 1 or 7 changes what Today says.
 */
val DAY_SLOTS: List<BedikahSlot.OfDay> = listOf(BedikahSlot.OfDay(1), BedikahSlot.OfDay(SUNSET_SLOT))

/**
 * The cycle among [cycles] whose seven days hold [date], unless a sighting ended them before it or the mikvah ended
 * them on its Hebrew day or before.
 */
fun sevenDaysOn(
    date: LocalDate,
    cycles: List<Cycle>,
    tz: TimeZone,
): Cycle? =
    cycles
        .filterIndexed { i, c ->
            date in c.sevenDays &&
                cycles.getOrNull(i + 1)?.let { it.start.toLocalDateTime(tz).date > date } != false &&
                c.mikvahDay?.let { date < it } != false
        }.firstOrNull()

/**
 * The cycle whose seven days hold [date] at the moment of this status: none once the mikvah has ended them, even on
 * the evening of day 7, so Today, the week sheet and a new entry find no bedikos to check off after it.
 */
fun Status.sevenDaysOn(
    date: LocalDate,
    tz: TimeZone,
): Cycle? = cycle?.takeIf { kind != PeriodKind.PERMITTED }?.let { sevenDaysOn(date, listOf(it), tz) }

/**
 * [entries] are narrowed to the day, or to the time since the onah began; a slot listed twice takes them in turn. A
 * shailah holds its slot until answered OK. With [sunsetOf], a bedikah after its day's sunset is marked.
 */
fun bedikahTicks(
    slots: List<BedikahSlot>,
    entries: List<StoredEntry>,
    sunsetOf: ((StoredEntry) -> Instant)? = null,
): List<BedikahTick> =
    slots.mapIndexed { i, slot ->
        val turn = slots.subList(0, i).count { it == slot }
        val mine = entries.filter { it.bedikahSlot == slot }
        val done = mine.filter { it.checksOff }
        done.getOrNull(turn)?.let {
            BedikahTick(slot, TickState.DONE, it, afterSunset = sunsetOf?.let { s -> it.at >= s(it) } == true)
        }
            ?: mine.filter { it.asksAboutBedikah }.getOrNull(turn - done.size)?.let {
                BedikahTick(slot, TickState.QUESTION, it)
            }
            ?: BedikahTick(slot, TickState.OPEN)
    }

/** The day's bedikos that are checked off or asked about, with their civil dates: they need no reminder. */
fun handledBedikos(entries: List<StoredEntry>): Set<Pair<LocalDate, BedikahSlot>> =
    entries
        .filter { it.checksOff || it.asksAboutBedikah }
        .mapNotNull { e -> e.bedikahSlot?.let { e.date to it } }
        .toSet()

/** The entries saved on the civil [date], in each entry's own time zone. */
fun List<StoredEntry>.on(date: LocalDate): List<StoredEntry> = filter { it.date == date }

/** A bedikah, or a shailah about one that was answered OK, as the engine counts it. */
private val StoredEntry.checksOff: Boolean
    get() = toEngineEntry().isBedikah

/** A shailah about a bedikah still waiting for its answer, as the engine reads it. */
private val StoredEntry.asksAboutBedikah: Boolean
    get() = toEngineEntry().asksAboutBedikah(ShailahOutcome.PENDING)
