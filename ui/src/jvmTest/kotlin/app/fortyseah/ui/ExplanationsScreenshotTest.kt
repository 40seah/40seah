package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.places.Place
import app.fortyseah.screenkit.FRAME_NANOS
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.middle
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.TestPlaces
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.onah_sooner_here
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.status_separated
import app.fortyseah.ui.res.terms_hint
import app.fortyseah.ui.res.why
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.text.Term
import app.fortyseah.ui.text.onahReasons
import app.fortyseah.ui.text.onahText
import app.fortyseah.ui.text.onahTimes
import app.fortyseah.ui.today.TodayScreen
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Underlined terms, the Why from Today's status word, the day card's folded reasons and the Terms list (ADR 0068). */
class ExplanationsScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val model = sampleModel(now)

    /** The two months of days from the sample's today. */
    private val days by lazy { (0..60).mapNotNull { model.calendar.day(LocalDate(2026, 12, 11).plusDays(it), now) } }

    /** [day]'s card in the app's explanations. */
    private fun dayCard(day: DayState) =
        @Composable { Explained(Term.glossary, {}) { DayCardContent(day, {}, {}, {}, {}) } }

    /** Today in the app's explanations, its hint showing, telling [onOpen] when a card opens. */
    @Composable
    private fun Today(onOpen: () -> Unit = {}) {
        val state = assertNotNull(model.calendar.today(now))
        Explained(Term.glossary, onOpen) {
            TodayScreen(
                state,
                {},
                onLine = { null },
                card = {},
                termsHint = true,
                today = { model.calendar.day(LocalDate(2026, 12, 11)) },
            )
        }
    }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val texts = textsDrawn { Today() }
        assertTrue(texts.none { '[' in it || "](" in it }, "a mark shows on Today: $texts")
        lightAndDark("explanations-today-$suffix", rtl) { Today() }

        // Tapping the status word opens the Why card.
        val words = listOf(string(Res.string.status_permitted), string(Res.string.status_separated))
        val middle = middleOf(rtl, { Today() }) { textsOf(it).firstOrNull() in words }
        var opened = 0
        themed("explanations-why-$suffix", rtl, tap = middle) { Today { opened++ } }
        assertEquals(1, opened, "the status word opens its Why")

        // The day card of a day with onahs shows each one's times, with its reasons folded under a Why.
        val day = days.first { it.onahs.isNotEmpty() }
        val dayCard = dayCard(day)
        lightAndDark("explanations-day-card-$suffix", rtl) { dayCard() }
        val parts = day.onahs.map { onah -> composed { keep -> keep(onahTimes(onah, day.place) to onahReasons(onah)) } }
        day.onahs.zip(parts).forEach { (onah, part) ->
            assertEquals(onah.why.size, part.second.lines().count { it.isNotEmpty() }, "one line for each reason")
            val why = composed { keep -> keep(onahText(onah, day.place.timeZone)) }
            assertEquals(1 + onah.why.size, why.lines().size, "Today's Why: the times, then one line for each reason")
        }
        val folded = textsDrawn(content = dayCard)
        parts.forEach { (times, reasons) ->
            assertTrue(times in folded, "folded, the onah's row shows its times: $folded")
            assertTrue(plainTerms(reasons) !in folded, "folded, its reasons wait for a tap: $folded")
        }

        // Tapping the first onah's Why opens its reasons in place.
        val why = string(Res.string.why)
        val open =
            whileComposed(rtl = rtl, content = dayCard) {
                it.tapText(why, 0)
                it.texts()
            }
        // Found in the window the images are drawn in, with its insets.
        val whyAt = { node: SemanticsNode -> listOfNotNull(node.boundsInRoot.takeIf { textsOf(node) == listOf(why) }) }
        val whys = nodesDrawn(rtl, content = dayCard, read = whyAt)
        lightAndDark("explanations-day-card-open-$suffix", rtl, tap = whys.first().middle()) { dayCard() }
        assertTrue(plainTerms(parts.first().second) in open, "open, the reasons show: $open")
        themed("explanations-terms-$suffix", rtl) {
            Explained(Term.glossary, {}) { SettingCard(CardKind.TERMS, model, NoPlatform) }
        }
    }

    @Test
    fun movingToAnotherDayFoldsItsOnahsAgain() {
        // A night onah that crosses midnight shows on two days in a row.
        val (first, second) =
            days.zipWithNext().first { (a, b) -> a.onahs.any { onah -> b.onahs.any { it.start == onah.start } } }
        var day by mutableStateOf(first)
        whileComposed(content = { dayCard(day)() }) { scene ->
            scene.nodesThatCan(SemanticsActions.Expand).forEach { it.perform(SemanticsActions.Expand) }
            scene.settle(0)
            assertTrue(scene.nodesThatCan(SemanticsActions.Collapse).isNotEmpty(), "the rows are open")
            day = second
            scene.settle(SETTLING_FRAMES * FRAME_NANOS)
            assertTrue(scene.nodesThatCan(SemanticsActions.Expand).isNotEmpty(), "the next day has rows to open")
            assertTrue(scene.nodesThatCan(SemanticsActions.Collapse).isEmpty(), "the next day's are folded")
        }
    }

    @Test
    fun todayHintsAtUnderlinedWordsUntilAnExplanationOpens() =
        drawingApp(sampleModel(now).pastFirstRun()) {
            render()
            val hint = string(Res.string.terms_hint)
            assertTrue(hint in texts(), "the hint shows: ${texts()}")
            val words = listOf(Res.string.status_permitted, Res.string.status_separated).map(::string)
            tap(texts().first { it in words })
            render()
            assertTrue(hint !in texts(), "the hint is gone once an explanation opened: ${texts()}")
        }

    @Test
    fun englishScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewScreens() = inLanguage("he", ::shots)

    @Test
    fun yiddishScreens() = inLanguage("yi", ::shots)

    @Test
    fun aDayCardAsksARavForAnOnahThatBeginsSoonerAfterTravel() {
        val note = plainTerms(string(Res.string.onah_sooner_here))
        val date = LocalDate(2026, 12, 28)

        fun shown(at: Place) =
            sampleModel(now).apply { locations.chooseDefaultPlace(at) }.let { model ->
                textsDrawn(content = dayCard(assertNotNull(model.calendar.day(date, now))))
            }
        assertTrue(note in shown(TestPlaces.jerusalem))
        assertTrue(note !in shown(TestPlaces.brooklyn))
    }
}
