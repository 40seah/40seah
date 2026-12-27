package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.slot
import app.fortyseah.data.time
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.places.Place
import app.fortyseah.ui.model.AppTime
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.TimeChoice
import app.fortyseah.ui.model.ToConfirmCodec
import app.fortyseah.ui.model.Waiting
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.ui.place.LocationKeeper
import app.fortyseah.zmanim.validOrNull
import kotlin.time.Instant

/** When in the day the bedikah is; null for the one after an onah. */
internal val BedikahSlot.ofDay: BedikahTime? get() = (this as? BedikahSlot.OfDay)?.time

/**
 * The entries saved and waiting for the window that confirms them, kept per phone until she answers it. Every entry
 * write ends in [saved] or [entriesChanged].
 */
class SavesModel(
    private val core: ModelCore,
    private val settings: SettingsModel,
    private val calendar: CalendarModel,
    private val locations: LocationKeeper,
    /** The moment a saved entry has once moved to another place, as the entry screen would move it. */
    private val timeIn: (StoredEntry, Place) -> Instant,
) {
    /** The entries saved since the app started that she edited or that keep their city. */
    internal val settledByHer = mutableSetOf<String>()

    /** The time [chosen] gives at the [snapshot]'s place, for a bedikah in its [slot]. */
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
    internal val toConfirm: List<Waiting>
        get() =
            validOrNull {
                core.store.settings[PhoneValue.TO_CONFIRM]?.let {
                    ToConfirmCodec.decode(
                        it,
                        core::standing,
                    )
                }
            }.orEmpty()
                .filter { it.entries.isNotEmpty() }

    internal fun keepToConfirm(saves: List<Waiting>) = core.put(PhoneValue.TO_CONFIRM, ToConfirmCodec.encode(saves))

    /** What the confirmation window shows: the entries of the first save waiting for her, none when none is. */
    val confirming: List<StoredEntry> get() = toConfirm.firstOrNull()?.entries.orEmpty()

    /** Whether [confirming] is one entry made for now, so its city is where she is. */
    val confirmingIsForNow: Boolean get() = confirming.singleOrNull()?.let { core.isToday(it.at, it.place) } == true

    /** She said [confirming] was made at [to]. */
    fun correctPlace(to: Place) {
        if (!core.mayEdit()) return
        val forNow = confirmingIsForNow
        settledByHer += confirming.map { it.id }
        core.store.transaction {
            moveWaiting(toConfirm.take(1), to)
            choseCity(to, forNow)
        }
    }

    /** She chose [place] for an entry: with location off, for one made for now ([forNow]) she is there too. */
    internal fun choseCity(
        place: Place,
        forNow: Boolean,
    ) {
        if (forNow && !core.platform.locationAllowed) locations.chooseDefaultPlace(place)
    }

    /** Moves [saves] to [to] as the entry screen does ([timeIn]), but a time the app chose is chosen again there ([timeOf]). */
    internal fun moveWaiting(
        saves: List<Waiting>,
        to: Place,
    ) {
        if (saves.isEmpty()) return
        val there = calendar.snapshotOf(to)
        core.store.transaction {
            for (save in saves) {
                for (e in save.entries) {
                    // Behind the old city that day may still be going on there: never a time still ahead.
                    val again = save.appTimes[e.id]?.let { timeOf(it, there, e.bedikahSlot).coerceAtMost(there.now) }
                    core.store.entries.edit(e.id, at = again ?: timeIn(e, to), place = to)
                }
            }
            entriesChanged()
        }
    }

    /** She confirmed [confirming]: the next save waiting, if any, shows. */
    fun confirmed() = keepToConfirm(toConfirm.drop(1))

    /** The entries [write] saved or answered, all or none: they wait to be confirmed, one already waiting only once. */
    internal fun saved(write: () -> Waiting) =
        core.store.transaction {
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
    internal fun entriesChanged() {
        if (core.flag(Flag.PAST_PERIODS_OFFER) && core.hasEntries) core.setFlag(Flag.PAST_PERIODS_OFFER, false)
        core.revision++
    }
}
