package app.fortyseah.design.text

import app.fortyseah.zmanim.CalendarTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ZmanNamesTest {
    @Test
    fun everyTimeTheCalendarCountsByHasItsName() =
        CalendarTime.entries.forEach { assertEquals(it.key.replace('.', '_').replace('-', '_'), it.title.key) }
}
