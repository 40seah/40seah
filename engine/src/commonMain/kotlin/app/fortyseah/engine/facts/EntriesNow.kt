package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.enteredAhead
import app.fortyseah.engine.rules.entryDate
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.dayOfNightAfter
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.days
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
    private val ahead = entries.filter { !it.deleted && clock.enteredAhead(it, settings.fixed) }.map { it.id }.toSet()

    /** Every entry, a mikvah entered ahead at the nightfall of its night where she then was ([placeOfNight]). */
    val all: List<Entry> =
        entries.map { e ->
            if (e.id !in ahead) return@map e
            val night = clock.entryDate(e.type, e.at, e.place)
            val there = placeOfNight(e, night)
            e.copy(at = nightfall(night, there), place = there)
        }

    private val split = all.partition { it.at > now && it.id in ahead }

    /** The mikvah whose nightfall is still ahead. */
    val waiting: Entry? = split.first.lastOrNull()

    /** The entries without one that waits. */
    val counted: List<Entry> = split.second

    /**
     * The place whose nightfall [mikvah] is at: where she is until dawn after its [night] (ADR 0082), then its own. An
     * entry made before nightfall where it was made stays before the mikvah, and one made after it stays after.
     */
    private fun placeOfNight(
        mikvah: Entry,
        night: LocalDate,
    ): Place {
        val around = entries.filter { !it.deleted && it.id !in ahead && (it.at - mikvah.at).absoluteValue < 1.days }
        val over = now >= clock.boundaries(night.dayOfNightAfter(), place).dawn
        val places = listOfNotNull(place.takeUnless { over }, mikvah.place) + around.map { it.place }
        return places.firstOrNull { p ->
            around.all { e -> e.place == p || (e.at >= nightfall(night, e.place)) == (e.at >= nightfall(night, p)) }
        } ?: mikvah.place
    }

    private fun nightfall(
        evening: LocalDate,
        where: Place,
    ) = clock.boundaries(evening, where).nightfall
}
