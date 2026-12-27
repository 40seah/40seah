package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.ofDay
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.places.Place
import app.fortyseah.ui.model.AppTime
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.TimeChoice
import app.fortyseah.ui.model.ToConfirmCodec
import app.fortyseah.ui.model.Waiting
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.ui.place.LocationKeeper
import app.fortyseah.zmanim.validOrNull
import kotlin.time.Instant

/**
 * The entries saved and waiting for the window that confirms them, kept per phone until she answers it. Every entry
 * write ends in [saved] or [entriesChanged].
 */
@OptIn(ModelWorkings::class)
class SavesModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val settings: SettingsModel,
    private val calendar: CalendarModel,
    private val locations: LocationKeeper,
    /** The moment a saved entry has once moved to another place, as the entry screen would move it. */
    private val timeIn: (StoredEntry, Place) -> Instant,
) {
    /** The entries saved since the app started that she edited or that keep their city. */
    private val settledByHer = mutableSetOf<String>()

    /** She edited the entry [id], or it keeps its city: one that arrives late is not its own. */
    @ModelWorkings
    internal fun settled(id: String) {
        settledByHer += id
    }

    /** The time [chosen] gives at the [snapshot]'s place, for a bedikah in its [slot]. */
    @ModelWorkings
    internal fun timeOf(
        chosen: AppTime,
        snapshot: Snapshot,
        slot: BedikahSlot? = null,
    ): Instant =
        when (chosen.choice) {
            TimeChoice.USUAL -> {
                settings.notificationPrefs().bedikahAt(
                    chosen.date,
                    checkNotNull(slot?.ofDay) { "Chosen only for a bedikah with a usual time" },
                    snapshot.bedikahDeadline(chosen.date),
                    snapshot.bedikahStart(chosen.date),
                    snapshot.place.timeZone,
                )
            }

            TimeChoice.MIDDAY -> {
                snapshot.bedikahTimeOf(chosen.date)
            }

            TimeChoice.PERIOD_BY_DAY -> {
                snapshot.pastPeriodTime(chosen.date, Onah.DAY)
            }

            TimeChoice.PERIOD_AT_NIGHT -> {
                snapshot.pastPeriodTime(chosen.date, Onah.NIGHT)
            }
        }

    /** The saves not yet confirmed, oldest first; entries gone or deleted left out. */
    private val toConfirm: List<Waiting>
        get() =
            validOrNull { store.settings[PhoneValue.TO_CONFIRM]?.let { ToConfirmCodec.decode(it, core::standing) } }
                .orEmpty()
                .filter { it.entries.isNotEmpty() }

    private fun keepToConfirm(saves: List<Waiting>) = core.put(PhoneValue.TO_CONFIRM, ToConfirmCodec.encode(saves))

    /** What the confirmation window shows: the entries of the first save waiting for her, none when none is. */
    val confirming: List<StoredEntry> get() = toConfirm.firstOrNull()?.entries.orEmpty()

    /** Whether [confirming] is one entry made for now, so its city is where she is. */
    val confirmingIsForNow: Boolean get() = confirming.singleOrNull()?.let { core.isToday(it.at, it.place) } == true

    /** She said [confirming] was made at [to]. */
    fun correctPlace(to: Place) {
        if (!core.mayEdit()) return
        val forNow = confirmingIsForNow
        settledByHer += confirming.map { it.id }
        store.transaction {
            moveWaiting(toConfirm.take(1), to)
            choseCity(to, forNow)
        }
    }

    /** She chose [place] for an entry: with location off, for one made for now ([forNow]) she is there too. */
    @ModelWorkings
    internal fun choseCity(
        place: Place,
        forNow: Boolean,
    ) {
        if (forNow && !core.platform.locationAllowed) locations.chooseDefaultPlace(place)
    }

    /** Moves [saves] to [to] as the entry screen does ([timeIn]); a time the app chose is chosen again there. */
    private fun moveWaiting(
        saves: List<Waiting>,
        to: Place,
    ) {
        if (saves.isEmpty()) return
        val there = calendar.snapshotOf(to)
        store.transaction {
            for (save in saves) {
                for (e in save.entries) {
                    // Behind the old city that day may still be going on there: never a time still ahead.
                    val again = save.appTimes[e.id]?.let { timeOf(it, there, e.bedikahSlot).coerceAtMost(there.now) }
                    store.entries.edit(e.id, at = again ?: timeIn(e, to), place = to)
                }
            }
            entriesChanged()
        }
    }

    /**
     * She was at [place] since the app came back at [since]: every save waiting that was made for now since then takes
     * it, unless she [settled] it.
     */
    @ModelWorkings
    internal fun arrivedLate(
        place: Place,
        since: Instant,
    ) {
        val late =
            toConfirm.filter { save ->
                val e = save.entries.singleOrNull()
                e != null && e.createdAt >= since && e.id !in settledByHer && core.isToday(e.at, e.place)
            }
        moveWaiting(late, place)
    }

    /** An entry was deleted, in the transaction that did: nothing waits for it, should it be restored later. */
    @ModelWorkings
    internal fun deleted() {
        keepToConfirm(toConfirm)
        entriesChanged()
    }

    /** Nothing waits any more: called in the transaction in which another calendar comes here or goes. */
    @ModelWorkings
    internal fun forget() = store.settings.remove(PhoneValue.TO_CONFIRM)

    /** She confirmed [confirming]: the next save waiting, if any, shows. */
    fun confirmed() = keepToConfirm(toConfirm.drop(1))

    /** The entries [write] saved or answered, all or none: they wait to be confirmed, one already waiting only once. */
    @ModelWorkings
    internal fun saved(write: () -> Waiting) =
        store.transaction {
            val save = write()
            val ids = save.entries.map { it.id }
            val others =
                toConfirm
                    .map { other -> other.copy(entries = other.entries.filter { it.id !in ids }) }
                    .filter { it.entries.isNotEmpty() }
            keepToConfirm(others + save)
            entriesChanged()
        }

    /** Every entry write ends here: screens recompose, and Today's offer ends once an entry stands. */
    @ModelWorkings
    internal fun entriesChanged() {
        val offer = Offer.PAST_PERIODS.flag
        if (core.flag(offer) && core.hasEntries) core.setFlag(offer, false)
        core.revision++
    }
}
