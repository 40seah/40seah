package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.enteredAhead
import app.fortyseah.engine.rules.entryDate
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.dayOfNightAfter
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * [entries] as they stand at [now] at [place]: she has not immersed in a mikvah entered for a night still ahead, so
 * until its nightfall nothing is worked out from it (ADR 0120).
 */
internal class EntriesNow(
    private val entries: List<Entry>,
    private val settings: HalachicSettings,
    private val place: Place,
    private val now: Instant,
    private val clock: HalachicClock,
) {
    /** Every entry, a mikvah entered ahead at the nightfall of where she was that evening ([placeOfNight]). */
    val all: List<Entry> =
        entries.map { e ->
            if (!enteredAhead(e)) return@map e
            val night = clock.entryDate(e.type, e.at, e.place)
            val there = placeOfNight(e, night)
            e.copy(at = nightfall(night, there), place = there)
        }

    private val split = all.partition { it.at > now && enteredAhead(it) }

    /** The mikvah whose nightfall is still ahead. */
    val waiting: Entry? = split.first.lastOrNull()

    /** The entries without one that waits. */
    val counted: List<Entry> = split.second

    /**
     * Where she was on the [night] of [mikvah], entered ahead: where an entry was made that is before nightfall at one
     * of the two places and after it at the other, so its order stays; else where she is, until dawn (ADR 0082).
     */
    private fun placeOfNight(
        mikvah: Entry,
        night: LocalDate,
    ): Place {
        val between =
            entries.lastOrNull { e ->
                val there = nightfall(night, e.place)
                !e.deleted && e.id != mikvah.id && e.place != mikvah.place &&
                    e.at in minOf(mikvah.at, there)..maxOf(mikvah.at, there)
            }
        val over = now >= clock.boundaries(night.dayOfNightAfter(), place).dawn
        return between?.place ?: if (over) mikvah.place else place
    }

    private fun nightfall(
        evening: LocalDate,
        where: Place,
    ) = clock.boundaries(evening, where).nightfall

    private fun enteredAhead(entry: Entry) = !entry.deleted && clock.enteredAhead(entry, settings.fixed)
}
