package app.fortyseah.ui.model

import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.sampleCycle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class CalendarTintsTest {
    @Test
    fun eachDayOfTheGridHasWhatTheSnapshotSaysOfIt() {
        // The engine's answer on Saturday, Dec 12.
        val now = Instant.parse("2026-12-12T17:00:00Z")
        val snapshot = Engine.snapshot(sampleCycle().entries, Presets.of(PresetId.CHASSIDISH), brooklyn, now)
        val cells = tintedGrid(YearMonth(2026, 12).days, snapshot).weeks.flatten()
        assertTrue(cells.any { it.own.shades.isNotEmpty() }, "some day is tinted")
        cells.forEach {
            assertEquals(snapshot.tints(it.date), it.own, "${it.date}")
            assertEquals(snapshot.calendarDay(it.date), it.day, "${it.date}")
            assertEquals(snapshot.restTime(it.date), it.restTime, "${it.date}")
        }
        assertEquals(LocalDate(2026, 12, 12), cells.single { it.isToday }.date)
    }

    @Test
    fun aBandIsRoundedWhereItsStretchBeginsEndsOrMeetsTheWeeksEdge() {
        val niddah = Shade(0f, 0.76f, SeparatedBy.NIDDAH)
        val seven = Shade(0.76f, 1f, SeparatedBy.SEVEN_DAYS)
        val hefsekDay = listOf(niddah, seven)
        // Midweek the niddah band runs in from the day before and meets the seven days: square at both ends.
        assertEquals(
            BandEnds(start = false, end = false),
            bandEnds(hefsekDay, niddah, weekStart = false, weekEnd = false),
        )
        assertEquals(
            BandEnds(start = false, end = false),
            bandEnds(hefsekDay, seven, weekStart = false, weekEnd = false),
        )
        // On Shabbos the seven days' band reaches the end of the week's row, and on Sunday niddah starts one.
        assertEquals(BandEnds(start = false, end = true), bandEnds(hefsekDay, seven, weekStart = false, weekEnd = true))
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(hefsekDay, niddah, weekStart = true, weekEnd = false),
        )
        // An onah that starts at sunset and a sighting at midday begin inside the day, with nothing before them.
        val onah = Shade(0.68f, 1f, SeparatedBy.ONAH)
        assertEquals(
            BandEnds(start = true, end = false),
            bandEnds(listOf(onah), onah, weekStart = false, weekEnd = false),
        )
        val ending = Shade(0f, 0.3f, SeparatedBy.ONAH)
        assertEquals(
            BandEnds(start = false, end = true),
            bandEnds(listOf(ending), ending, weekStart = false, weekEnd = false),
        )
    }
}
