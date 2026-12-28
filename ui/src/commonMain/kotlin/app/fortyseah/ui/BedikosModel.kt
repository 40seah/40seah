package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.ofDay
import app.fortyseah.data.slot
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.model.AppTime
import app.fortyseah.ui.model.BedikahDay
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.model.TimeChoice
import app.fortyseah.ui.model.Waiting
import app.fortyseah.ui.model.handledBedikos
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** The bedikos of the seven days: the week so far, a tick checked off, and her answer about a day with none. */
@OptIn(ModelWorkings::class)
class BedikosModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val calendar: CalendarModel,
    private val saves: SavesModel,
    private val entry: EntryModel,
) {
    /**
     * Her answer about a day of the seven with no bedikah: she [checked] it, saved as a bedikah at a time that counts
     * for it, or missed it, saved so the engine adds a day or starts again, by her preset.
     */
    fun answerMissingBedikah(
        date: LocalDate,
        checked: Boolean,
    ) {
        if (!core.mayEdit()) return
        val snapshot = calendar.snapshot() ?: return
        val time = AppTime(date, TimeChoice.MIDDAY)
        // She is asked only about a day she keeps with none recorded, so its first kept slot is open.
        if (checked) {
            val first =
                checkNotNull(
                    snapshot
                        .day(date)
                        .sevenDay
                        ?.times
                        ?.firstOrNull(),
                ) { "Asked about a day she keeps" }
            return checkOff(first.slot, date, time)
        }
        saves.saved {
            Waiting(
                store.entries.add(EntryType.MISSED_BEDIKAH, saves.timeOf(time, snapshot), snapshot.place),
                time,
            )
        }
    }

    /** The seven days so far, each with its bedikos, for the week page; empty outside the seven days. */
    fun bedikahDays(now: Instant = core.now()): List<BedikahDay> {
        val snapshot = calendar.snapshot(now) ?: return emptyList()
        val stored = store.entries.active()
        return snapshot.sevenDaysSoFar.map {
            BedikahDay(
                it.date,
                it.day,
                calendar.dayTicks(it, stored),
                it.date == snapshot.bedikahDay,
            )
        }
    }

    /**
     * A bedikah tick of [date] ([Snapshot.bedikahDay] when null) was tapped. An open one is checked off at once. A
     * checked one, or one held by a shailah, opens its entry, to fix it or delete it.
     */
    fun tapBedikah(
        tick: BedikahTick,
        date: LocalDate? = null,
    ) {
        when (tick.state) {
            TickState.DONE, TickState.QUESTION -> tick.entry?.let { entry.openEntry(it.id) }
            TickState.OPEN -> checkOff(tick.slot, date)
        }
    }

    /**
     * Saves the bedikah [slot] of [date] ([Snapshot.bedikahDay] when null) as done: now, or at its usual time once
     * that day's sunset is past. The reminder's Done button does the same.
     */
    fun checkOff(
        slot: BedikahSlot,
        date: LocalDate? = null,
    ) = checkOff(slot, date, chosen = null)

    /** As [checkOff], at the time [chosen] gives, or else as [bedikahTime] has it. */
    private fun checkOff(
        slot: BedikahSlot,
        date: LocalDate?,
        chosen: AppTime?,
    ) {
        if (!core.mayEdit()) return
        val now = core.now()
        val snapshot = calendar.snapshot(now) ?: return
        val day = date ?: snapshot.bedikahDay
        // Once is enough: a second tap, or Done on a reminder already checked off in the app, saves nothing; after one
        // too early or late, a bedikah done again is saved.
        val open =
            when (slot) {
                BedikahSlot.AfterOnah -> snapshot.today.afterOnah != null
                is BedikahSlot.OfDay -> (day to slot) !in handledBedikos(store.entries.active(), snapshot)
            }
        if (!open) return
        val time = chosen ?: usualOf(slot, day, snapshot)
        val at = time?.let { saves.timeOf(it, snapshot, slot) } ?: now
        saves.saved { Waiting(store.entries.add(EntryType.BEDIKAH, at, snapshot.place, slot = slot), time) }
    }

    /** A new shailah about the day's first open bedikah. It counts down, or once the day is over waits for Save. */
    fun askAboutBedikah(day: BedikahDay) {
        if (!core.mayEdit()) return
        val snapshot = calendar.snapshot() ?: return
        val slot = day.ticks.firstOrNull { it.state == TickState.OPEN }?.slot
        val base =
            if (snapshot.bedikahOver(day.date)) {
                entry.newDraft(
                    EntryType.SHAILAH,
                    snapshot.place,
                    day.date,
                    slot?.let { bedikahTime(it, day.date, snapshot) },
                )
            } else {
                entry.newDraft(EntryType.SHAILAH, snapshot.place, at = snapshot.now)
            }
        entry.draft = base.copy(kind = ShailahKind.BEDIKAH, slot = slot)
    }

    /** When bedikah [slot] of [day] is saved: its usual time as [usualOf] has it, else now. */
    private fun bedikahTime(
        slot: BedikahSlot,
        day: LocalDate,
        snapshot: Snapshot,
    ): Instant = usualOf(slot, day, snapshot)?.let { saves.timeOf(it, snapshot, slot) } ?: snapshot.now

    /** The choice of bedikah [slot]'s usual time on [day] once it is over; null for one done now, or after an onah. */
    private fun usualOf(
        slot: BedikahSlot,
        day: LocalDate,
        snapshot: Snapshot,
    ): AppTime? = AppTime(day, TimeChoice.USUAL).takeIf { snapshot.bedikahOver(day) && slot.ofDay != null }
}
