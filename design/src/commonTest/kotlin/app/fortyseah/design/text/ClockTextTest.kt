package app.fortyseah.design.text

import app.fortyseah.design.res.Res
import app.fortyseah.design.res.am
import app.fortyseah.design.res.pm
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Clock times follow the phone's 12 or 24 hour setting. */
class ClockTextTest {
    private fun twelve(time: LocalTime) = clockText(time, is24Hour = false) to time.amOrPm

    private fun twentyFour(time: LocalTime) = clockText(time, is24Hour = true)

    @Test
    fun onTheTwelveHourClock() {
        assertEquals("4:29" to Res.string.pm, twelve(LocalTime(16, 29)))
        assertEquals("9:05" to Res.string.am, twelve(LocalTime(9, 5)))
        assertEquals("12:05" to Res.string.am, twelve(LocalTime(0, 5)))
        assertEquals("12:00" to Res.string.pm, twelve(LocalTime(12, 0)))
    }

    @Test
    fun onTheTwentyFourHourClock() {
        assertEquals("16:29", twentyFour(LocalTime(16, 29)))
        assertEquals("9:05", twentyFour(LocalTime(9, 5)))
        assertEquals("0:05", twentyFour(LocalTime(0, 5)))
    }
}
