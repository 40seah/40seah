package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import kotlinx.datetime.LocalDate

/**
 * Callers ask for the same days many times, and a day's zmanim take over ten times as long as its Hebrew date, which is
 * not kept. Not thread-safe; a full cache is cleared, which bounds memory without bookkeeping.
 */
class CachedZmanim(
    private val zmanim: Zmanim,
    private val capacity: Int = CAPACITY,
) : Zmanim by zmanim {
    private val days = HashMap<Pair<LocalDate, Place>, DayZmanim>()

    init {
        require(capacity > 0) { "Capacity must be positive" }
    }

    override fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim {
        val key = date to place
        if (days.size >= capacity && key !in days) days.clear()
        return days.getOrPut(key) { zmanim.day(date, place) }
    }

    private companion object {
        /** By default, the days it holds before it is cleared. */
        const val CAPACITY = 4096
    }
}
