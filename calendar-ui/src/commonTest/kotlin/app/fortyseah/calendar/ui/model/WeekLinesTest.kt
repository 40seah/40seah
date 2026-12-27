package app.fortyseah.calendar.ui.model

import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What gives way in a week of the calendar, and in what order, on lines about as high as the app's own. */
class WeekLinesTest {
    private val times = WeekLines(number = 24f, time = 16f, timeWidth = 25f, holidays = true)
    private val hebrew = times.copy(parsha = 16f)
    private val mark = (Space.Tight + Sizes.Mark).value

    @Test
    fun theLeastWeekHasEveryLineButTheParsha() {
        assertEquals(WeekLines.LEAST_WEEK, times.whole)
        assertEquals(WeekLines.LEAST_WEEK + 16f, hebrew.whole)
    }

    @Test
    fun theParshaGoesBeforeAnyTextIsUnderItsNormalSize() {
        assertEquals(WeekLines.Fitted(scale = 1f, parsha = true), hebrew.fittedTo(hebrew.whole))
        val without = hebrew.fittedTo(hebrew.whole - 1f)
        assertFalse(without.parsha)
        assertTrue(without.scale > 1f, "the rest grows into its place")
        assertTrue(hebrew.fittedTo(WeekLines.LEAST_WEEK).scale >= 1f)
    }

    @Test
    fun textGrowsOnlyAsFarAsEveryLineFitsInsideTheWeek() =
        listOf(times, hebrew, hebrew.copy(second = 16f, time = 0f)).forEach { lines ->
            for (height in WeekLines.LEAST_WEEK.toInt()..160) {
                val fitted = lines.fittedTo(height.toFloat())
                val parsha = if (fitted.parsha) lines.parsha else 0f
                val text = (lines.number + lines.second + lines.time + parsha) * fitted.scale
                assertTrue(text + mark <= height + ROUNDING, "$text in $height of $lines")
            }
        }

    @Test
    fun theNumberStandsClearOfTheMarkOverItAndTheLinesUnderIt() =
        listOf(times, times.copy(second = 16f, time = 0f), times.copy(time = 0f)).forEach { lines ->
            for (height in WeekLines.LEAST_WEEK.toInt()..160) {
                val room = lines.dayRoom(height.toFloat())
                // The dates stand in the middle of what the room at their top and bottom leaves.
                val dates = room.number + lines.second
                val top = room.top + (height - room.top - room.bottom - dates) / 2
                val numberTop = top + (room.number - lines.number) / 2
                val over = if (room.pictures) (Space.Tight + Sizes.InlineIcon).value else mark
                assertTrue(numberTop >= over - ROUNDING, "$height: $numberTop under $over of $lines")
                val foot = height - lines.time - room.foot
                assertTrue(numberTop + lines.number + lines.second <= foot + ROUNDING, "$height: over $foot of $lines")
            }
        }

    @Test
    fun theCircleClosesInBeforeAPictureBecomesALine() {
        val rooms = (160 downTo WeekLines.LEAST_WEEK.toInt()).map { times.dayRoom(it.toFloat()) }
        val closesIn = rooms.indexOfFirst { it.circle < Sizes.DayMark.value }
        val picturesGo = rooms.indexOfFirst { !it.pictures }
        assertTrue(closesIn in 0 until picturesGo, "circle at $closesIn, pictures at $picturesGo")
        assertFalse(rooms.last().pictures)
    }

    @Test
    fun aTimeStandsAloneBeforeItIsTooSmallAndThenHasNoRoom() {
        val gaps = Space.Tight.value * 2
        val widthWithIcon = times.timeWidth + Sizes.TimeIcon.value + gaps
        val wide = assertNotNull(times.timeIn(widthWithIcon * 1.2f))
        assertTrue(wide.icon)
        val across = times.timeWidth * wide.scale + Sizes.TimeIcon.value + gaps
        assertEquals(widthWithIcon * 1.2f, across, 0.01f, "a gap is left between it and the next day's")
        val narrow = assertNotNull(times.timeIn(widthWithIcon - 1f))
        assertFalse(narrow.icon)
        assertTrue(narrow.scale >= 1f)
        assertNull(times.timeIn(times.timeWidth))
    }

    @Test
    fun aDayFitsWhereItIsAFingerTallAndItsTimeGoesAcross() {
        assertTrue(times.fit(width = 42f, height = WeekLines.LEAST_WEEK))
        assertFalse(times.fit(width = 42f, height = WeekLines.LEAST_WEEK - 1f))
        assertFalse(times.fit(width = times.timeWidth, height = 100f))
        assertTrue(times.copy(time = 0f, timeWidth = 0f).fit(width = 20f, height = 100f), "no time to fit")
    }

    private companion object {
        const val ROUNDING = 0.01f
    }
}
