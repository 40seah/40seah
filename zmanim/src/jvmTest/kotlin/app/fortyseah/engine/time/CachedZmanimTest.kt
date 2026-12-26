package app.fortyseah.engine.time

import app.fortyseah.testing.TestPlaces
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CachedZmanimTest {
    @Test
    fun aDayIsTheLibrarysWhetherKeptOrClearedAndAskedAgain() {
        val library = KosherZmanim()
        // A small capacity also exercises clearing the cache; the days are asked out of order, as callers ask.
        val cached = CachedZmanim(library, capacity = 5)
        val first = LocalDate(2026, 1, 1)
        for (offset in (0..12) + listOf(4, 11, 0, 7, 7)) {
            for (place in listOf(TestPlaces.brooklyn, TestPlaces.jerusalem)) {
                val date = first.plusDays(offset)
                assertEquals(library.day(date, place), cached.day(date, place), "$date ${place.label}")
            }
        }
    }
}
