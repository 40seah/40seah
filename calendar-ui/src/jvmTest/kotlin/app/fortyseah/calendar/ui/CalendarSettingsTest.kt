package app.fortyseah.calendar.ui

import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.CalendarViewSetting
import app.fortyseah.calendar.ui.model.HolidayLevel
import app.fortyseah.calendar.ui.model.calendarView
import app.fortyseah.testing.freshStore
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the calendar shows, kept on the phone. */
class CalendarSettingsTest {
    private val settings = freshStore().settings

    @Test
    fun whatTheCalendarShowsIsKept() {
        assertEquals(CalendarView(), settings.calendarView, "before anything is chosen")
        val views =
            listOf(
                CalendarView(hebrew = true),
                CalendarView(otherDates = true, holidays = HolidayLevel.OFF),
                CalendarView(holidays = HolidayLevel.TIMES),
            )
        for (chosen in views) {
            settings.calendarView = chosen
            assertEquals(chosen, settings.calendarView)
        }
    }

    /** What a released app wrote must still be read, so the rows themselves are checked. */
    @Test
    fun theRowsStayAsReleased() {
        settings.calendarView = CalendarView(hebrew = true, otherDates = true, holidays = HolidayLevel.TIMES)
        val on = JsonPrimitive(true)
        val rows =
            mapOf(
                "calendar-hebrew" to on,
                "calendar-other-dates" to on,
                "calendar-holidays" to JsonPrimitive("times"),
            )
        assertEquals<Map<String, JsonElement>>(rows, settings.all())
        assertEquals(listOf("off", "pictures", "times"), HolidayLevel.entries.map { it.key })
    }

    @Test
    fun onlyWhatChangedIsWritten() {
        settings.calendarView = CalendarView(otherDates = true)
        assertEquals(setOf(CalendarViewSetting.OTHER_DATES.key), settings.all().keys)
    }
}
