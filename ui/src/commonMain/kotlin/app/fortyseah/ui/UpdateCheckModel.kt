package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.EntryDay
import app.fortyseah.ui.model.ChangedDay
import app.fortyseah.ui.model.KeptDays
import app.fortyseah.ui.model.KeptDaysCodec
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.zmanim.validOrNull
import kotlin.time.Instant

/** An [entry] that an update counts for another day than it [was], or [now] no longer counts; null is not counted. */
data class ChangedEntry(
    val entry: StoredEntry,
    val was: EntryDay?,
    val now: EntryDay?,
)

/** Her entries that an update counts for another day, until she has seen to each (ADR 0124). */
@OptIn(ModelWorkings::class)
class UpdateCheckModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val calendar: CalendarModel,
) {
    private val kept: KeptDays?
        get() = validOrNull { store.settings[PhoneValue.ENTRY_DAYS]?.let(KeptDaysCodec::decode) }

    private fun keep(days: KeptDays) = store.settings.put(PhoneValue.ENTRY_DAYS, KeptDaysCodec.encode(days))

    /** At the start: compares at once if the app now answers otherwise than when the days were kept. */
    @ModelWorkings
    internal fun afterUpdate() {
        if (kept?.let { it.rulesNumber != Engine.RULES_NUMBER } == true) keepDays()
    }

    /** Keeps the days for the next update to compare with; those the last update changed join the ones that wait. */
    @ModelWorkings
    internal fun keepDays() {
        if (core.viewing) return
        val now = core.now()
        val days = calendar.snapshot(now)?.entryDays ?: return
        val before = kept
        val changed =
            before
                ?.takeIf { it.rulesNumber != Engine.RULES_NUMBER }
                ?.days
                .orEmpty()
                .filter { (id, was) -> id in days && days[id] != was }
                .mapValues { ChangedDay(it.value, now) }
        // One that waits already keeps the day it had before the first of the updates.
        keep(KeptDays(Engine.RULES_NUMBER, days, changed + before.untouched()))
    }

    /** The changed entries that stand as they were when the change was found. */
    private fun KeptDays?.untouched(): Map<String, ChangedDay> =
        this?.changed.orEmpty().filter { (id, change) ->
            core.standing(id)?.let { it.updatedAt < change.found } == true
        }

    /** The entries that wait for her at [now], oldest first. */
    fun waiting(now: Instant): List<ChangedEntry> {
        val changed = kept.untouched().ifEmpty { return emptyList() }
        val days = calendar.snapshot(now)?.entryDays.orEmpty()
        return changed
            .filter { (id, change) -> id in days && days[id] != change.was }
            .map { (id, change) -> ChangedEntry(checkNotNull(core.standing(id)), change.was, days[id]) }
            .sortedBy { it.entry.at }
    }

    /** She leaves the entry [id] as it is: it waits no longer. */
    fun leave(id: String) {
        kept?.let { keep(it.copy(changed = it.changed - id)) }
    }

    /** Called in the transaction in which another calendar comes here or goes. */
    @ModelWorkings
    internal fun forget() = store.settings.remove(PhoneValue.ENTRY_DAYS)
}
