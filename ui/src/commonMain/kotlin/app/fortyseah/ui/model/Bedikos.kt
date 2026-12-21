package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.BedikahFact
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.asksAboutBedikah
import app.fortyseah.engine.rules.isBedikah
import kotlinx.datetime.LocalDate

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
    /** When checked off after that day's sunset or before its bedikah may begin: a quiet hint, to fix the time. */
    val fact: BedikahFact? = null,
)

/** One day of the seven days on the week page: its [number], 1 to 7, and its bedikos. */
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
 * [entries] are narrowed to the day, or to the time since the onah began; a slot listed twice takes them in turn. A
 * shailah holds its slot until answered OK. With [fact], a bedikah too late or too early for its day is marked.
 */
fun bedikahTicks(
    slots: List<BedikahSlot>,
    entries: List<StoredEntry>,
    fact: ((StoredEntry) -> BedikahFact)? = null,
): List<BedikahTick> =
    slots.mapIndexed { i, slot ->
        val turn = slots.subList(0, i).count { it == slot }
        val mine = entries.filter { it.bedikahSlot == slot }
        // One that counts first: after a bedikah too early or late, the one done again in time shows.
        val done =
            mine.filter { it.checksOff }.sortedBy { e ->
                fact?.invoke(e)?.let { it.tooLate || it.tooEarly != null } ==
                    true
            }
        done.getOrNull(turn)?.let {
            BedikahTick(slot, TickState.DONE, it, fact?.invoke(it))
        }
            ?: mine.filter { it.asksAboutBedikah }.getOrNull(turn - done.size)?.let {
                BedikahTick(slot, TickState.QUESTION, it)
            }
            ?: BedikahTick(slot, TickState.OPEN)
    }

/** The day's bedikos checked off in their day's time, or asked about, by the engine's day of each: no reminder. */
fun handledBedikos(
    entries: List<StoredEntry>,
    snapshot: Snapshot,
): Set<Pair<LocalDate, BedikahSlot>> =
    entries
        .filter { snapshot.bedikahCounts(it.id) || it.asksAboutBedikah }
        .mapNotNull { e -> snapshot.bedikahDayOf(e.id)?.let { day -> e.bedikahSlot?.let { day to it } } }
        .toSet()

/** A bedikah, or a shailah about one that was answered OK, as the engine counts it. */
private val StoredEntry.checksOff: Boolean
    get() = toEngineEntry().isBedikah

/** A shailah about a bedikah still waiting for its answer, as the engine reads it. */
private val StoredEntry.asksAboutBedikah: Boolean
    get() = toEngineEntry().asksAboutBedikah(ShailahOutcome.PENDING)
