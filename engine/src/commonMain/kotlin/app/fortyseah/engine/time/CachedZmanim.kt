package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import kotlinx.datetime.LocalDate

/**
 * Remembers results of another [Zmanim]. A day's zmanim take about half a millisecond on a laptop JVM, and the
 * engine asks for the same few days many times when it walks a history, so this keeps a timeline fast.
 *
 * Not thread-safe: use one per calculation or per thread. When a cache holds more than [capacity] entries it is
 * cleared, which keeps memory bounded without bookkeeping.
 */
class CachedZmanim(
    private val zmanim: Zmanim,
    private val capacity: Int = 4096,
) : Zmanim {
    private val days = HashMap<Pair<LocalDate, Place>, DayZmanim>()
    private val hebrewDates = HashMap<LocalDate, HebrewDate>()
    private val calendarDays = HashMap<Pair<LocalDate, Boolean>, CalendarDay>()

    init {
        require(capacity > 0) { "Capacity must be positive" }
    }

    override fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim = days.remember(date to place) { zmanim.day(date, place) }

    override fun hebrewDate(date: LocalDate): HebrewDate = hebrewDates.remember(date) { zmanim.hebrewDate(date) }

    override fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay = calendarDays.remember(date to inIsrael) { zmanim.calendarDay(date, inIsrael) }

    private inline fun <K, V> HashMap<K, V>.remember(
        key: K,
        compute: () -> V,
    ): V {
        get(key)?.let { return it }
        if (size >= capacity) clear()
        return compute().also { put(key, it) }
    }
}
