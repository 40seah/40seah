package app.fortyseah.calendar.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions.CustomActions
import androidx.compose.ui.semantics.SemanticsActions.OnClick
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties.Selected
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.HolidayLevel
import app.fortyseah.calendar.ui.model.MonthGrid
import app.fortyseah.calendar.ui.model.monthAt
import app.fortyseah.calendar.ui.model.plainGrid
import app.fortyseah.calendar.ui.res.Res
import app.fortyseah.calendar.ui.res.calendar_hebrew
import app.fortyseah.calendar.ui.res.calendar_holidays
import app.fortyseah.calendar.ui.res.calendar_holidays_pictures
import app.fortyseah.calendar.ui.res.calendar_no_room
import app.fortyseah.calendar.ui.res.calendar_options
import app.fortyseah.calendar.ui.res.calendar_state_off
import app.fortyseah.calendar.ui.res.day_next
import app.fortyseah.calendar.ui.res.day_previous
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.civilMonthYear
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.screenkit.CLOCK_TIME
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.SampleFrame
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.pageRoom
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.scrollsUpAndDown
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whereDrawn
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The month calendar as every app built on it shows it, with nothing of an app's own on its days. */
class CalendarScreenshotTest : ScreenshotTests() {
    private val today = LocalDate(2026, 12, 11)

    private fun month(
        offset: Int,
        hebrew: Boolean = false,
    ): MonthGrid<Unit> = plainGrid(monthAt(today, offset, hebrew), today)

    /** The calendar opened on the month of [selected], with a legend of an app's. */
    @Composable
    private fun Calendar(
        selected: LocalDate?,
        view: CalendarView = CalendarView(),
        modifier: Modifier = Modifier,
    ) = CalendarScreen(today, selected, 0, { plainGrid(it, today) }, {}, modifier, view, legend = { Text(LEGEND) })

    @Test
    fun theCalendarDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            val page = @Composable { SampleFrame { Calendar(null, modifier = it) } }
            lightAndDark("plain-calendar-$suffix", rtl, content = page)
            val handle = DpOffset(TestWindow.PHONE.width.dp / 2, Space.Small + Sizes.HandleArea / 2)
            lightAndDark("calendar-strip-$suffix", rtl, tap = handle, content = page)
        }

    @Test
    fun anAppDrawsBehindEachDayAndHasItsLegendUnderTheWeeks() {
        val drawn = mutableListOf<Triple<LocalDate, Boolean, Boolean>>()
        val page =
            @Composable {
                CalendarScreen(
                    today,
                    null,
                    0,
                    { plainGrid(it, today) },
                    {},
                    legend = { Text(LEGEND) },
                ) { day, start, end ->
                    drawn += Triple(day.date, start, end)
                }
            }
        assertTrue(LEGEND in textsDrawn(content = page))
        val days = month(0).weeks.flatten().map { it.date }
        val edges = days.map { Triple(it, it.dayOfWeek == DayOfWeek.SUNDAY, it.dayOfWeek == DayOfWeek.SATURDAY) }
        assertEquals(edges, drawn.distinct().filter { it.first in days })
    }

    @Test
    fun aDayNamesItsHolidayAndGoesToTheNextOneAndTheOneBefore() {
        val moves = mutableListOf<Int>()
        val pesach = KosherZmanim().calendarDay(LocalDate(2027, 4, 22), inIsrael = false)
        val frame = @Composable {
            DayFrame(
                pesach,
                { moves += it },
                "a line",
                button = { Text("+") },
            ) { Text("times") }
        }
        val texts = textsDrawn(content = frame)
        assertTrue(texts.containsAll(listOf("Pesach", "a line", "+", "times")), "$texts")
        val actions = nodesDrawn(content = frame) { it.config.getOrElse(CustomActions) { emptyList() } }
        assertEquals(listOf(string(Res.string.day_previous), string(Res.string.day_next)), actions.map { it.label })
        actions.forEach { assertTrue(it.action()) }
        assertEquals(listOf(-1, 1), moves)
    }

    /**
     * The calendar on a five-week and a six-week month, civil and Hebrew, with the other calendar's dates or the times,
     * each opened on its month.
     */
    private val calendars: Map<String, @Composable () -> Unit> by lazy {
        listOf(false, true)
            .flatMap { hebrew ->
                val grid = if (hebrew) "hebrew" else "civil"
                listOf(5, 6).flatMap { weeks ->
                    val shown = (0..MONTHS_AHEAD).map { month(it, hebrew) }.first { it.weeks.size == weeks }
                    listOf(
                        "dates" to CalendarView(hebrew, otherDates = true),
                        "times" to CalendarView(hebrew, holidays = HolidayLevel.TIMES),
                    ).map { (what, view) -> "$grid-$weeks-weeks-$what" to @Composable { Calendar(shown.first, view) } }
                }
            }.toMap()
    }

    /**
     * One sweep for every check, as it draws hundreds of calendars. Upright, a screen has the whole month, its times
     * too; on its side or in half a screen it says instead that there is no room, where reading begins.
     */
    @Test
    fun inEveryWindowTheMonthIsWholeWithNoScrollingEachDayAFingerTallAndItsTimesShown() =
        wholeInEveryWindow("calendar", calendars) { name, window, fontScale, scene ->
            val (days, scrolling) = scene.whereDrawn({ Selected in it.config }, { it.scrollsUpAndDown() })
            assertTrue(scrolling.isEmpty(), "nothing scrolls: $name")
            assertEquals(window !in TOO_SHORT, days.isNotEmpty(), "room for the month: $name")
            if (days.isEmpty()) {
                val said = scene.nodeShowing(string(Res.string.calendar_no_room)).boundsInRoot
                val before = if (name.endsWith(ENGLISH)) said.left else window.pageRoom(1f).width - said.right
                assertTrue(before < 40, "says there is no room, where reading begins: $name, at $said")
            } else {
                assertTrue(days.size >= 35, "the month's days drawn: $name")
                assertTrue(days.all { it.height >= Sizes.Touch.value - 0.5f }, "a finger tall: $name")
                if ("-times" in name) scene.assertTimesShown(days.size / DayOfWeek.entries.size, name)
                val roomy = window == TestWindow.PHONE && fontScale == 1f
                if (roomy) assertTrue(LEGEND in scene.texts(), "the legend: $name")
            }
        }

    @Test
    fun aMonthOfFiveWeeksShowsWhereSixDoNotFit() =
        calendars.filterKeys { it.startsWith("civil") }.forEach { (name, page) ->
            whileComposed(height = 420, content = page) { scene ->
                val (days, _) = scene.whereDrawn({ Selected in it.config }, { false })
                assertEquals("5-weeks" in name, days.isNotEmpty(), name)
            }
        }

    /** Each of the [weeks] has its times, with a gap from one to the next; the sweep itself finds one cut short. */
    private fun ImageComposeScene.assertTimesShown(
        weeks: Int,
        name: String,
    ) {
        val (times, _) = whereDrawn({ node -> textsOf(node).any(CLOCK_TIME::matches) }, { false })
        assertTrue(times.size >= weeks * 2, "candle lighting and havdalah each week: $name has ${times.size}")
        val gap = Space.Tight.value - 0.5f
        assertTrue(times.none { a -> times.any { it != a && it.inflate(gap / 2).overlaps(a.inflate(gap / 2)) } }, name)
    }

    /** The strip takes from the page's height: the month then goes under the tabs, and no frame shows the note. */
    @Test
    fun pullingThePageDownOnTheSmallestPhoneKeepsTheMonth() =
        FONT_SCALES.forEach { fontScale ->
            calendars.filterKeys { "6-weeks" in it }.forEach { (name, page) ->
                whileInWindow(TestWindow.TINY, fontScale = fontScale, asPage = true, content = page) { scene ->
                    val strip = string(Res.string.calendar_holidays)
                    listOf(true, false).fold(0L) { from, down ->
                        val moves = scene.tapOn(scene.nodeNamed(string(Res.string.calendar_options)), from)
                        val still =
                            (1..SETTLING_FRAMES).fold(moves) { time, frame ->
                                val (days, _) = scene.whereDrawn({ Selected in it.config }, { false })
                                assertTrue(days.size >= 35, "$name at $fontScale, frame $frame, pulled down $down")
                                scene.settle(time, frames = 1)
                            }
                        assertEquals(down, scene.heard().any { it.startsWith(strip) }, "the strip: $name")
                        still
                    }
                }
            }
        }

    /**
     * Every parsha's name, in every language, on one line of its own right under its week's days, on an ordinary phone
     * at the largest text; the Shabbos square then shows its civil date, as every day does.
     */
    @Test
    fun everyParshaFitsOnTheLineUnderItsWeek() {
        val month = month(0, hebrew = true)
        // One Shabbos of each parsha, joined ones too, from as many years as it takes for all to come.
        val named =
            generateSequence(LocalDate(2026, 12, 12)) { it.plusDays(7) }
                .takeWhile { it.year < 2060 }
                .map { KosherZmanim().calendarDay(it, inIsrael = false) }
                .filter { it.parsha != null }
                .distinctBy { it.parsha }
                .toList()
        inEveryLanguage { suffix, rtl ->
            named.chunked(month.weeks.size).forEachIndexed { i, shabbosos ->
                val weeks =
                    month.weeks.mapIndexed { w, week ->
                        week.map {
                            if (it.day.isShabbos) it.copy(day = shabbosos.getOrElse(w) { _ -> it.day }) else it
                        }
                    }
                val grid = month.copy(weeks = weeks)
                val page =
                    @Composable {
                        val view = CalendarView(hebrew = true, otherDates = true)
                        CalendarScreen(month.first, null, 0, { grid }, {}, view = view)
                    }
                val name = "calendar-parshiyos-$i-$suffix"
                val shown = composed { keep -> keep(shabbosos.map { parshaText(it.parsha!!) }) }
                val check = { scene: ImageComposeScene ->
                    scene.assertUnderItsDays(shown, name)
                    if (i == 0) scene.assertShabbosShowsItsCivilDate(grid)
                }
                drawnWhole(name, TestWindow.PHONE, rtl, LARGEST_FONT, asPage = true, check = check, content = page)
            }
        }
    }

    /** Each of the parshiyos [shown] is on one line, right under the days of a week. */
    private fun ImageComposeScene.assertUnderItsDays(
        shown: List<String>,
        name: String,
    ) {
        val (lines, days) = whereDrawn({ textsOf(it).any(shown::contains) }, { Selected in it.config })
        assertEquals(shown.size, lines.size, "each parsha drawn: $name")
        assertTrue(lines.all { line -> days.any { abs(it.bottom - line.top) < 1 } }, "under its days: $name")
        val layouts = placedNodes().flatMap(::layoutsOf).filter { it.layoutInput.text.text in shown }
        assertTrue(layouts.all { it.lineCount == 1 }, "each on one line: $name")
    }

    /** The first Shabbos square of [grid], with the other calendar's dates on, holds its civil day of the month. */
    private fun ImageComposeScene.assertShabbosShowsItsCivilDate(grid: MonthGrid<Unit>) {
        val shabbos =
            grid.weeks
                .first()
                .single { it.date.dayOfWeek == DayOfWeek.SATURDAY }
                .date
        val square = composed { it(shortDateText(shabbos)) }
        val (squares, numbers) =
            whereDrawn({ isDescribedFrom(it, square) }, { shabbos.day.toString() in textsOf(it) })
        assertTrue(numbers.any { squares.single().contains(it.center) }, "$shabbos shows ${shabbos.day}")
    }

    /** What a screen reader says of each day of April 2027, with the whole of Pesach, and every text on it. */
    private fun april(holidays: HolidayLevel): Pair<List<String>, List<String>> {
        val view = CalendarView(holidays = holidays)
        val page = @Composable { Calendar(LocalDate(2027, 4, 7), view) }
        return nodesDrawn(content = page, read = ::descriptionsOf) to textsDrawn(content = page)
    }

    @Test
    fun eachTapOfTheCandlesShowsMoreOfAHoliday() =
        inLanguage("en") { _, _ ->
            val (plain, noTimes) = april(HolidayLevel.OFF)
            assertTrue(plain.none { "Pesach" in it }, "$plain")
            val (named, _) = april(HolidayLevel.PICTURES)
            assertEquals(4, named.count { it.endsWith("· Pesach") }, "$named")
            val (timed, times) = april(HolidayLevel.TIMES)
            // Pesach begins on Wednesday evening April 21, 18 minutes before sunset in Brooklyn.
            val lit = month(4).weeks.flatten().single { it.date == LocalDate(2027, 4, 21) }
            val at = composed { it(timeText(assertNotNull(lit.restTime).at)) }
            assertTrue(timed.any { "Candle lighting · $at" in it }, "$timed")
            assertTrue(at.substringBefore(' ') in times - noTimes.toSet(), "$times")
        }

    /** The app says nothing of the time in its revision, and leaves the calendar open over the end of the month. */
    @Test
    fun theCalendarGoesOnToTheNewMonthWithToday() {
        var day by mutableStateOf(today)
        val next = LocalDate(2027, 1, 1)
        val page = @Composable { CalendarScreen(day, null, 0, { plainGrid(it, day) }, {}) }
        whileComposed(TestWindow.PHONE.width, TestWindow.PHONE.height, content = page) { scene ->
            val drawn = scene.settle(0)
            assertTrue(composed { it(civilMonthYear(today)) } in scene.texts())
            day = next
            val _ = scene.settle(drawn)
            assertTrue(composed { it(civilMonthYear(next)) } in scene.texts(), "${scene.texts()}")
        }
    }

    /** The app keeps what was tapped, but does not draw it again in between. */
    @Test
    fun twoTapsBeforeTheCalendarIsDrawnAgainBothCount() {
        var kept = CalendarView()
        val page =
            @Composable {
                CalendarScreen(today, null, 0, { plainGrid(it, today) }, {}, onView = { change -> kept = change(kept) })
            }
        whileComposed(TestWindow.PHONE.width, TestWindow.PHONE.height, content = page) { scene ->
            val drawn = scene.settle(0)
            scene.nodeNamed(string(Res.string.calendar_options)).perform(OnClick)
            val _ = scene.settle(drawn)
            val candles = "${string(Res.string.calendar_holidays)}, ${string(Res.string.calendar_holidays_pictures)}"
            val hebrew = "${string(Res.string.calendar_hebrew)}, ${string(Res.string.calendar_state_off)}"
            listOf(candles, hebrew).forEach { scene.nodeNamed(it).perform(OnClick) }
        }
        assertEquals(CalendarView(otherDates = true, holidays = HolidayLevel.TIMES), kept)
    }

    /** Whether what a screen reader says for [node] starts with [start], as a day square's does with its date. */
    private fun isDescribedFrom(
        node: SemanticsNode,
        start: String,
    ) = descriptionsOf(node).any { it.startsWith(start) }

    private companion object {
        const val LEGEND = "what it means"

        /** On its side or in half a screen, a phone is too short for even five weeks a finger tall. */
        val TOO_SHORT =
            setOf(
                TestWindow.SIDE,
                TestWindow.SIDE_TURNED,
                TestWindow.SMALL_SIDE,
                TestWindow.TINY_SIDE,
                TestWindow.SPLIT,
                TestWindow.SPLIT_SIDE,
            )

        /** How many months on from today's to look for a five-week and a six-week month. */
        const val MONTHS_AHEAD = 6
    }
}
