package app.fortyseah.ui

import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.ui.model.KeptDays
import app.fortyseah.ui.model.KeptDaysCodec
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.read
import kotlin.time.Instant

/** An [entry] that an update counts for another day than it [was]; null, also of [now], where it does not count. */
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
    private val kept: KeptDays? get() = store.settings.read(PhoneValue.ENTRY_DAYS, KeptDaysCodec::decode)

    private val KeptDays.fromAnotherVersion: Boolean get() = rulesNumber != Engine.RULES_NUMBER

    private fun keep(days: KeptDays) = store.settings.put(PhoneValue.ENTRY_DAYS, KeptDaysCodec.encode(days))

    /** At the start: the first after an update compares at once. */
    @ModelWorkings
    internal fun afterUpdate() {
        if (kept?.fromAnotherVersion == true) keepDays()
    }

    /** Keeps the days for the next update to compare; those the last one changed wait with the day they had before it. */
    @ModelWorkings
    internal fun keepDays() {
        if (core.viewing) return
        val days = calendar.snapshot()?.entryDays ?: return
        val before = kept
        // One that waits already keeps the day from before the first of two updates.
        val was = before?.run { if (fromAnotherVersion) this.days + changed else changed }.orEmpty()
        keep(KeptDays(Engine.RULES_NUMBER, days, was.unlike(days)))
    }

    /** Those that [now] has with another day. */
    private fun Map<String, EntryDay?>.unlike(now: Map<String, EntryDay?>): Map<String, EntryDay?> =
        filter { (id, was) -> id in now && now[id] != was }

    /** The entries that wait for her at [now], oldest first. */
    fun waiting(now: Instant): List<ChangedEntry> {
        val changed = kept?.changed.orEmpty().ifEmpty { return emptyList() }
        val days = calendar.snapshot(now)?.entryDays.orEmpty()
        return changed
            .unlike(days)
            .map { (id, was) -> ChangedEntry(checkNotNull(core.standing(id)), was, days[id]) }
            .sortedBy { it.entry.at }
    }

    /** She saved the entry [id] or leaves it as it is: it waits no longer. */
    fun sawTo(id: String) {
        kept?.let { keep(it.copy(changed = it.changed - id)) }
    }

    /** Called in the transaction in which another calendar comes here or goes. */
    @ModelWorkings
    internal fun forget() = store.settings.remove(PhoneValue.ENTRY_DAYS)
}
