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
    private val calendarDays = HashMap<Pair<LocalDate, Boolean>, CalendarDay>()

    /** Hebrew months already seen, by the epoch day of their first day. */
    private val months = ArrayList<MonthSpan>()

    private class MonthSpan(
        val firstEpochDay: Long,
        val length: Int,
        val first: HebrewDate,
    )

    init {
        require(capacity > 0) { "Capacity must be positive" }
    }

    override fun day(
        date: LocalDate,
        place: Place,
    ): DayZmanim = days.remember(date to place) { zmanim.day(date, place) }

    /**
     * Converting a date to the Hebrew calendar costs about a hundred times more than a day's zmanim, so this asks
     * the library once or twice per Hebrew month and counts days within a month it has seen.
     */
    override fun hebrewDate(date: LocalDate): HebrewDate {
        val epochDay = date.toEpochDays()
        months.firstOrNull { epochDay >= it.firstEpochDay && epochDay < it.firstEpochDay + it.length }?.let {
            return it.first.copy(day = (epochDay - it.firstEpochDay).toInt() + 1)
        }
        val hebrew = zmanim.hebrewDate(date)
        val firstEpochDay = epochDay - (hebrew.day - 1)
        val day30 = zmanim.hebrewDate(LocalDate.fromEpochDays(firstEpochDay + 29))
        val length = if (day30.day == 30) 30 else 29
        if (months.size >= capacity) months.clear()
        months += MonthSpan(firstEpochDay, length, hebrew.copy(day = 1))
        return hebrew
    }

    /**
     * Only Tishrei, Nisan, Sivan and Av hold a Yom Tov or Tisha B'Av, so other months need no library call: their
     * days are Shabbos or plain days, which the date's weekday tells.
     */
    override fun calendarDay(
        date: LocalDate,
        inIsrael: Boolean,
    ): CalendarDay {
        val hebrew = hebrewDate(date)
        if (hebrew.month !in HOLIDAY_MONTHS) return CalendarDay(date, hebrew, yomTov = null, isTishaBav = false)
        return calendarDays.remember(date to inIsrael) { zmanim.calendarDay(date, inIsrael) }
    }

    private companion object {
        val HOLIDAY_MONTHS = setOf(HebrewMonth.TISHREI, HebrewMonth.NISAN, HebrewMonth.SIVAN, HebrewMonth.AV)
    }

    private inline fun <K, V> HashMap<K, V>.remember(
        key: K,
        compute: () -> V,
    ): V {
        get(key)?.let { return it }
        if (size >= capacity) clear()
        return compute().also { put(key, it) }
    }
}
