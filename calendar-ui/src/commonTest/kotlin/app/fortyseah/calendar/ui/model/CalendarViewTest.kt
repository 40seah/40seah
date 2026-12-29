package app.fortyseah.calendar.ui.model

import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarViewTest {
    @Test
    fun theOtherCalendarsIconCyclesOffOverlayMain() {
        val civil = CalendarView()
        assertEquals(civil, civil.calendarTapped(hebrew = false), "the main one, with no overlay, stays alone")
        val overlaid = civil.calendarTapped(hebrew = true)
        assertEquals(CalendarView(hebrew = false, otherDates = true), overlaid)
        val hebrew = overlaid.calendarTapped(hebrew = true)
        assertEquals(CalendarView(hebrew = true, otherDates = true), hebrew, "the civil one stays as the overlay")
        assertEquals(CalendarView(hebrew = true), hebrew.calendarTapped(hebrew = true), "the main one's turns it off")
    }

    @Test
    fun theCandlesGoFromThePicturesToTheTimesToOff() =
        assertEquals(
            listOf(HolidayLevel.PICTURES, HolidayLevel.TIMES, HolidayLevel.OFF, HolidayLevel.PICTURES),
            generateSequence(CalendarView()) { it.holidaysTapped() }.take(4).map { it.holidays }.toList(),
        )

    @Test
    fun theTimesOrTheOtherDatesShowNeverBoth() {
        val times = CalendarView(otherDates = true).holidaysTapped()
        assertEquals(CalendarView(holidays = HolidayLevel.TIMES), times, "the other dates go")
        val dates = times.copy(otherDates = true)
        assertEquals(HolidayLevel.PICTURES, dates.holidaysShown, "the times go")
        assertEquals(HolidayLevel.TIMES, dates.copy(otherDates = false).holidaysShown, "and come back")
        assertEquals(times, dates.holidaysTapped(), "from the pictures she sees, to the times")
    }
}
