package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.slot
import app.fortyseah.engine.facts.BedikahFact
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.BedikahTime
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

/** A bedikah checked off (spec, "Check-off screens"): by its time it counts for its day of the seven, or for none. */
data class BedikahTick(
    val slot: BedikahSlot,
    val state: TickState,
    val entry: StoredEntry? = null,
    /** When checked off after that day's sunset or before its bedikah may begin: a quiet hint, to fix the time. */
    val fact: BedikahFact? = null,
    /** Done in its onah, not after it: that is all the onah asks for. */
    val inOnah: Boolean = false,
)

/** One day of the seven days on the week page: its [number], 1 to 7, and its bedikos. */
data class BedikahDay(
    val date: LocalDate,
    val number: Int,
    val ticks: List<BedikahTick>,
    /** As the engine's `SevenDay` has it: once it is not, the day is named by its date. */
    val isToday: Boolean,
)

/**
 * The day's bedikos in the seven days: morning and before sunset (Shulchan Aruch, Yoreh De'ah 196:4; Code of Jewish
 * Family Purity, p. 31). Whether each day has one that counts is the engine's ([Snapshot.bedikahCounts]).
 */
val DAY_SLOTS: List<BedikahSlot.OfDay> = BedikahTime.entries.map { it.slot }

/**
 * [entries] are narrowed to the day, or to the time since the onah or the night after day 7 began; a slot listed twice takes them in turn. A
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
        val done = mine.filter { it.checksOff }.sortedBy { e -> fact?.invoke(e)?.timing?.counts == false }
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
