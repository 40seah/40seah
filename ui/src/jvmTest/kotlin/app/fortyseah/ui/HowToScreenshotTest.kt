package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.skip
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.shows
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.shell.res.settings_tour
import app.fortyseah.testing.MemoryRelay
import app.fortyseah.testing.SharingTestPhone
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshDriver
import app.fortyseah.ui.calendar.TintKey
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.status
import app.fortyseah.ui.model.tint
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.res.how_to_open_calendar
import app.fortyseah.ui.res.settings_deleted
import app.fortyseah.ui.res.settings_how_to
import app.fortyseah.ui.res.tour_today_title
import app.fortyseah.ui.settings.HowTo
import app.fortyseah.ui.settings.HowToGroup
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.settings.TodayPicture
import app.fortyseah.ui.settings.WeeksPicture
import app.fortyseah.ui.settings.madeUpToday
import app.fortyseah.ui.settings.madeUpWeeks
import app.fortyseah.ui.setup.LockedReminder
import app.fortyseah.ui.text.Term
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes

/** Help, FAQ: its list, its pages, and where they lead (ADR 0096). */
class HowToScreenshotTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))

    /** A phone with every card the pages have a row to. */
    private val phone = ReminderPhone(canPickFiles = true, backupName = "Google")

    private fun modelOn(platform: Platform) = appOn(SharingTestPhone(clock) { MemoryRelay() }, clock, platform)

    private val model = modelOn(phone)

    /** [card] with its terms underlined, as the app shows it. */
    @Composable
    private fun Shown(
        card: Card,
        on: AppModel = model,
    ) = Explained(Term.glossary, {}) { SettingCard(card, on, on.platform) }

    @Test
    fun everyPageShowsItsStepsItsNoteAndAWayToWhatItSpeaksOf() =
        inEveryLanguage { language, rtl ->
            HowTo.entries.forEach { topic ->
                val page = @Composable { Shown(Card.Topic(topic)) }
                lightAndDark("how-to-${topic.name.lowercase()}-$language", rtl, content = page)
                val texts = textsDrawn(content = page)
                val steps = topic.steps.flatMap { (step, detail) -> listOf(step, detail) }
                val expected = (steps + topic.title + topic.note).filterNotNull()
                val missing = expected.map { plainTerms(string(it)) } - texts.toSet()
                assertEquals(emptyList(), missing, "missing from $topic in $language")
                val numbers = List(topic.steps.size) { "${it + 1}" }
                assertEquals(topic.picture == null, texts.containsAll(numbers), "$topic is numbered: $texts")
                assertTrue(topic.steps.size in 2..MOST_STEPS, "$topic has ${topic.steps.size} steps")
                assertTrue(topic.tab != null || topic.cards.isNotEmpty(), "$topic leads nowhere")
            }
        }

    @Test
    fun theListNamesEveryPageUnderItsHeading() =
        inEveryLanguage { language, rtl ->
            val list = @Composable { Shown(CardKind.HOW_TO) }
            lightAndDark("how-to-list-$language", rtl, content = list)
            val named =
                HowToGroup.entries.flatMap { g ->
                    listOf(g.title) +
                        HowTo.entries.filter { it.group == g }.map { it.title }
                }
            val texts = textsDrawn(content = list)
            assertEquals(named.map(::string), texts - string(Res.string.settings_how_to))
        }

    @Test
    fun aPageIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow(
            "how-to",
            mapOf(
                "today" to { Shown(Card.Topic(HowTo.TODAY)) },
                "calendar" to { Shown(Card.Topic(HowTo.CALENDAR)) },
                "steps" to { Shown(Card.Topic(HowTo.NEW_PHONE)) },
            ),
        )

    @Test
    fun aPhoneThatCannotSaveAFileOrBackUpIsNotToldToMoveThatWay() {
        val title = string(HowTo.NEW_PHONE.title)
        assertTrue(title in textsDrawn { Shown(CardKind.HOW_TO) })
        assertTrue(title !in textsDrawn { Shown(CardKind.HOW_TO, modelOn(NoPlatform)) })
    }

    @Test
    fun everyTextOfAPageBelongsToOne() {
        val steps = HowTo.entries.flatMap { topic -> topic.steps.flatMap { (step, detail) -> listOf(step, detail) } }
        val tints = Tint.entries.map { "how_to_tint_${it.name.lowercase()}" }
        val used = (steps + HowTo.entries.flatMap { listOf(it.note, it.heading) }).mapNotNull { it?.key } + tints
        val written =
            Res.allStringResources.keys.filter {
                Regex("how_to_.*(_\\d|_\\d_detail|_note|_parts)|how_to_tint_.*").matches(it)
            }
        assertEquals(emptyList(), written - used.toSet() - "how_to_colors_note", "texts no page shows")
    }

    @Test
    fun thePictureOfTheCalendarShowsEveryColorTheKeyNames() {
        val cells = madeUpWeeks().flatten()
        assertEquals(21, cells.size)
        assertEquals(Tint.entries.toSet(), cells.flatMap { it.own.shades }.map { it.tint }.toSet())
        assertTrue(cells.any { it.own.pending.isNotEmpty() }, "and the hatch")
        assertTrue(cells.any { it.own.bedikahNotClean }, "and the ring")
        assertTrue(cells.none { it.isToday }, "a circle the key says nothing of")
    }

    @Test
    fun theWaitForAHefsekHasItsLineInTheWeeksAndInTheKey() {
        val drawn = mapOf<String, @Composable () -> Unit>("weeks" to { WeeksPicture() }, "key" to { TintKey() })
        drawn.forEach { (name, content) ->
            lightAndDark("awaiting-$name", content = content, read = { palette, image ->
                assertTrue(image.shows(palette.status.awaitingHefsekOutline), "the line in the $name")
            })
        }
    }

    @Test
    fun thePictureOfTodayIsTheThirdOfTheSevenDays() {
        val today = madeUpToday()
        assertEquals(StatusLine.DayOfSeven(3), today.lines.first())
        val ring = today.ring as Ring.Segments
        assertEquals(3 to 7, ring.filled to ring.count)
    }

    @Test
    fun aPictureIsSilentAndTakesNoTaps() {
        val pictures =
            listOf<@Composable () -> Unit>(
                { TodayPicture() },
                { WeeksPicture() },
                { LockedReminder(HomeIcon.LETTERS) },
            )
        pictures.forEach { picture ->
            val heard =
                nodesDrawn(content = picture) { node ->
                    // The tree tests read keeps what a screen reader is not told, under the node that hides it.
                    val hidden = generateSequence(node) { it.parent }.any { it.config.isClearingSemantics }
                    val tapped = listOf("a tap").filter { node.config.contains(SemanticsActions.OnClick) }
                    tapped + if (hidden) emptyList() else textsOf(node) + descriptionsOf(node)
                }
            assertEquals(emptyList(), heard, "heard or tapped in a picture")
        }
    }

    @Test
    fun aRowIsOneStopForAScreenReader() {
        // The calendar's page also has a row for each color, one for the hatch and one for the ring.
        val rows =
            mapOf(
                HowTo.ENTRY to HowTo.ENTRY.steps.size,
                HowTo.CALENDAR to HowTo.CALENDAR.steps.size + Tint.entries.size + 2,
            )
        rows.forEach { (topic, count) ->
            val merged =
                nodesDrawn(content = { Shown(Card.Topic(topic)) }) { node ->
                    val row = node.config.isMergingSemanticsOfDescendants && SemanticsActions.OnClick !in node.config
                    if (row) listOf(node) else emptyList()
                }
            assertEquals(count, merged.size, "rows read as one on $topic")
        }
    }

    @Test
    fun aPageOpensTheCardsAndTheTabItSpeaksOf() =
        drawingApp(model) {
            model.pages.open(CardKind.HOW_TO)
            render()
            tap(string(HowTo.FIX_ENTRY.title))
            tap(string(Res.string.settings_deleted))
            assertEquals(Page.Setting(CardKind.DELETED), model.pages.stack.last())
            model.pages.back()
            render()
            tap(string(Res.string.how_to_open_calendar))
            assertEquals(Page.Home(Tab.Calendar), model.pages.stack.last())
        }

    @Test
    fun helpOpensTheTourAndClosingItGoesBackToHelp() {
        val model = modelOn(ReminderPhone(memoryDriver = ::freshDriver))
        drawingApp(model) {
            model.pages.selectTab(Tab.Settings)
            render()
            for (closed in listOf<AppScene.() -> Unit>({ tap(string(DesignRes.string.skip)) }, { pressBack() })) {
                model.pages.open(CardKind.TOUR)
                render()
                assertTrue(string(Res.string.tour_today_title) in texts(), "${texts()}")
                closed()
                assertEquals(Page.Home(Tab.Settings), model.pages.stack.last())
                render()
            }
        }
    }

    @Test
    fun aPhoneWithoutTheTourHasNoRowForIt() {
        val row = string(ShellRes.string.settings_tour)

        fun rows(phone: Platform) = textsDrawn { SettingsScreen(modelOn(phone), phone) }
        assertTrue(row in rows(ReminderPhone(memoryDriver = ::freshDriver)))
        assertFalse(row in rows(ReminderPhone()))
    }

    private companion object {
        /** More than this is two pages. */
        const val MOST_STEPS = 4
    }
}
