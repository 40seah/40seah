package app.fortyseah.engine.time

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals

/** The cache counts days within Hebrew months and skips months with no Yom Tov; it must match the library. */
class CachedZmanimTest {
    @Test
    fun hebrewDatesAndCalendarDaysMatchTheLibrary() {
        val library = KosherZmanim()
        for (inIsrael in listOf(false, true)) {
            // A small capacity also exercises clearing the cache.
            val cached = CachedZmanim(library, capacity = 50)
            var date = LocalDate(2019, 9, 1)
            while (date < LocalDate(2031, 1, 1)) {
                assertEquals(library.hebrewDate(date), cached.hebrewDate(date), "$date")
                assertEquals(
                    library.calendarDay(date, inIsrael),
                    cached.calendarDay(date, inIsrael),
                    "$date in Israel: $inIsrael",
                )
                date = date.plus(DatePeriod(days = 1))
            }
            // Out of order, as the engine asks.
            for (offset in listOf(4000, 17, 2500, 3, 1200)) {
                val d = LocalDate(2019, 9, 1).plus(DatePeriod(days = offset))
                assertEquals(library.hebrewDate(d), cached.hebrewDate(d), "$d")
            }
        }
    }
}
