package app.fortyseah.design.text

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Clock times follow the phone's 12 or 24 hour setting, in whichever language's words for AM and PM. */
class ClockTextTest {
    private fun twelve(
        time: LocalTime,
        am: String = "AM",
        pm: String = "PM",
    ) = clockText(time, is24Hour = false, am = am, pm = pm)

    private fun twentyFour(time: LocalTime) = clockText(time, is24Hour = true, am = "AM", pm = "PM")

    @Test
    fun onTheTwelveHourClock() {
        assertEquals("4:29 PM", twelve(LocalTime(16, 29)))
        assertEquals("9:05 AM", twelve(LocalTime(9, 5)))
        assertEquals("12:05 AM", twelve(LocalTime(0, 5)))
        assertEquals("12:00 PM", twelve(LocalTime(12, 0)))
        assertEquals("4:29 אחה״צ", twelve(LocalTime(16, 29), am = "לפנה״צ", pm = "אחה״צ"))
    }

    @Test
    fun onTheTwentyFourHourClock() {
        assertEquals("16:29", twentyFour(LocalTime(16, 29)))
        assertEquals("9:05", twentyFour(LocalTime(9, 5)))
        assertEquals("0:05", twentyFour(LocalTime(0, 5)))
    }
}
