package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.parts.Explained
import app.fortyseah.ui.parts.plainTerms
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.res.how_to_hint
import app.fortyseah.ui.res.how_to_open_calendar
import app.fortyseah.ui.res.settings_deleted
import app.fortyseah.ui.res.settings_how_to
import app.fortyseah.ui.res.terms_hint
import app.fortyseah.ui.res.tour_coming_soon
import app.fortyseah.ui.settings.HowTo
import app.fortyseah.ui.settings.HowToGroup
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.TodayPicture
import app.fortyseah.ui.settings.WeeksPicture
import app.fortyseah.ui.text.Term
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Help, How to: its list, its pages, and the line on Today that points to it (ADR 0096). */
class HowToScreenshotTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))

    /** A phone with every card the pages have a row to. */
    private val phone =
        object : Platform {
            override val canPickFiles = true
            override val backupName = "Google"
        }

    private fun modelOn(platform: Platform) = AppModel(freshStore(clock), platform, clock).pastFirstRun()

    private val model = modelOn(phone)

    /** [card] with its terms underlined, as the app shows it. */
    @Composable
    private fun Shown(
        card: Card,
        on: AppModel = model,
    ) = Explained(Term.glossary, {}) { SettingCard(card, on, on.platform) }

    private fun pageOf(topic: HowTo) = Card(CardKind.HOW_TO_PAGE, howTo = topic)

    @Test
    fun everyPageShowsItsStepsAndAWayToWhatItSpeaksOf() =
        inEveryLanguage { language, rtl ->
            HowTo.entries.forEach { topic ->
                val page = @Composable { Shown(pageOf(topic)) }
                lightAndDark("how-to-${topic.name.lowercase()}-$language", rtl, content = page)
                val texts = textsDrawn(page)
                val expected = topic.steps.flatMap { (step, detail) -> listOfNotNull(step, detail) } + topic.title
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
            val list = @Composable { Shown(Card(CardKind.HOW_TO)) }
            lightAndDark("how-to-list-$language", rtl, content = list)
            val named =
                HowToGroup.entries.flatMap { g ->
                    listOf(g.title) +
                        HowTo.entries.filter { it.group == g }.map { it.title }
                }
            val texts = textsDrawn(list)
            assertEquals(named.map(::string), texts - string(Res.string.settings_how_to))
        }

    @Test
    fun aPageIsWholeOrAScrollAwayInEveryWindow() =
        wholeInEveryWindow(
            "how-to",
            mapOf(
                "today" to { Shown(pageOf(HowTo.TODAY)) },
                "calendar" to { Shown(pageOf(HowTo.CALENDAR)) },
                "steps" to { Shown(pageOf(HowTo.NEW_PHONE)) },
            ),
        )

    @Test
    fun aPhoneThatCannotSaveAFileOrBackUpIsNotToldToMoveThatWay() {
        val title = string(HowTo.NEW_PHONE.title)
        assertTrue(title in textsDrawn { Shown(Card(CardKind.HOW_TO)) })
        assertTrue(title !in textsDrawn { Shown(Card(CardKind.HOW_TO), modelOn(NoPlatform)) })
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
    fun aPictureIsSilentAndTakesNoTaps() =
        listOf<@Composable () -> Unit>({ TodayPicture() }, { WeeksPicture() }).forEach { picture ->
            val heard =
                nodesDrawn(content = picture) { node ->
                    // The tree tests read keeps what a screen reader is not told, under the node that hides it.
                    val hidden = generateSequence(node) { it.parent }.any { it.config.isClearingSemantics }
                    val tapped = listOf("a tap").filter { node.config.contains(SemanticsActions.OnClick) }
                    tapped + if (hidden) emptyList() else textsOf(node) + descriptionsOf(node)
                }
            assertEquals(emptyList(), heard, "heard or tapped in a picture")
        }

    @Test
    fun aRowIsOneStopForAScreenReader() {
        // The calendar's page also has a row for each color, and one for the hatch.
        val rows =
            mapOf(
                HowTo.ENTRY to HowTo.ENTRY.steps.size,
                HowTo.CALENDAR to HowTo.CALENDAR.steps.size + Tint.entries.size + 1,
            )
        rows.forEach { (topic, count) ->
            val merged =
                nodesDrawn(content = { Shown(pageOf(topic)) }) { node ->
                    val row = node.config.isMergingSemanticsOfDescendants && SemanticsActions.OnClick !in node.config
                    if (row) listOf(node) else emptyList()
                }
            assertEquals(count, merged.size, "rows read as one on $topic")
        }
    }

    @Test
    fun todayPointsToHowToUntilItIsOpened() =
        drawingApp(model) {
            render()
            val line = string(Res.string.how_to_hint)
            val terms = string(Res.string.terms_hint)
            assertTrue(line in texts() && terms !in texts(), "one hint at a time: ${texts()}")
            tap(line)
            tap(string(HowTo.FIX_ENTRY.title))
            tap(string(Res.string.settings_deleted))
            assertEquals(Page.Setting(Card(CardKind.DELETED)), model.pages.last())
            model.back()
            render()
            tap(string(Res.string.how_to_open_calendar))
            assertEquals(Page.Home(Tab.Calendar), model.pages.last())
            model.selectTab(Tab.Today)
            render()
            assertTrue(line !in texts() && terms in texts(), "the line is gone once How to was opened: ${texts()}")
        }

    @Test
    fun theTourSaysItIsComing() {
        assertTrue(string(Res.string.tour_coming_soon) in textsDrawn { Shown(Card(CardKind.TOUR)) })
    }

    private companion object {
        /** More than this is two pages. */
        const val MOST_STEPS = 4
    }
}
