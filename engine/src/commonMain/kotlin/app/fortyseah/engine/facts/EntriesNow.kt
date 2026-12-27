package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.enteredAhead
import app.fortyseah.engine.rules.entryDate
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.dayOfNightAfter
import kotlin.time.Instant

/**
 * [entries] as they stand at [now] at [place]: she has not immersed in a mikvah entered for a night still ahead, so
 * until its nightfall nothing is worked out from it (ADR 0120).
 */
internal class EntriesNow(
    entries: List<Entry>,
    private val settings: HalachicSettings,
    place: Place,
    private val now: Instant,
    private val clock: HalachicClock,
) {
    /** Every entry; a mikvah entered ahead, until its night is over, at nightfall where she is (ADR 0082). */
    val all: List<Entry> =
        entries.map { e ->
            if (!enteredAhead(e)) return@map e
            val night = clock.entryDate(e.type, e.at, e.place)
            val over = now >= clock.boundaries(night.dayOfNightAfter(), place).dawn
            if (over) e else e.copy(at = clock.boundaries(night, place).nightfall, place = place)
        }

    /** The mikvah whose nightfall is still ahead. */
    val waiting: Entry? = all.lastOrNull { it.at > now && enteredAhead(it) }

    /** The entries without one that waits. */
    val counted: List<Entry> = if (waiting == null) all else all.filterNot { it.at > now && enteredAhead(it) }

    private fun enteredAhead(entry: Entry) = !entry.deleted && clock.enteredAhead(entry, settings.fixed)
}
