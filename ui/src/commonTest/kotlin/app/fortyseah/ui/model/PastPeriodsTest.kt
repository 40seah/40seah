package app.fortyseah.ui.model

import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.Onah
import app.fortyseah.testing.TestPlaces.brooklyn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class PastPeriodsTest {
    @Test
    fun newestFirstNoDuplicatesAtMostSix() {
        var list = emptyList<PastPeriod>()
        (1..8).forEach { list = PastPeriods.add(list, PastPeriod(LocalDate(2026, it, 3), Onah.DAY)) }
        list = PastPeriods.add(list, PastPeriod(LocalDate(2026, 8, 3), Onah.NIGHT))
        assertEquals(6, list.size)
        assertEquals(LocalDate(2026, 8, 3), list.first().date)
        assertEquals(Onah.NIGHT, list.first().onah)
        assertEquals(list.sortedByDescending { it.date }, list)
    }

    @Test
    fun savedTimesFallInTheirOnah() {
        val rules = Presets.chassidish.time
        val clock = HalachicClock(rules)
        val date = LocalDate(2026, 11, 2)
        val day = clock.boundaries(date, brooklyn)
        val dayAt = PastPeriods.instant(PastPeriod(date, Onah.DAY), day)
        val nightAt = PastPeriods.instant(PastPeriod(date, Onah.NIGHT), day)
        assertEquals(Onah.DAY, clock.classify(dayAt, brooklyn).onah)
        assertEquals(Onah.NIGHT, clock.classify(nightAt, brooklyn).onah)
        assertEquals(date, nightAt.toLocalDateTime(brooklyn.timeZone).date)
    }
}
