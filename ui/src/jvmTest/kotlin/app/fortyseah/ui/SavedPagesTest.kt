package app.fortyseah.ui

import app.fortyseah.design.res.save
import app.fortyseah.design.text.shortDateText
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.past_add
import app.fortyseah.ui.res.past_not_yet
import app.fortyseah.ui.res.settings_sources
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** Each page under the one on top is shown again where it was left: on Back, after the lock, after recreation. */
class SavedPagesTest {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))
    private val store = freshStore(clock)
    private val model = AppModel(store, NoPlatform, clock).pastFirstRun()

    /** On Settings scrolled 300 px, with [cards] opened over it, the last scrolled 200 px when there are two. */
    private fun AppScene.settingsUnder(vararg cards: Card) {
        model.pages.selectTab(Tab.Settings)
        render()
        scrollPageBy(300f)
        for (card in cards) {
            model.pages.open(card)
            render()
        }
        if (cards.size > 1) scrollPageBy(200f)
    }

    /** Back as the page's own button does it, and the page under it drawn. */
    private fun AppScene.back() {
        model.pages.back()
        render()
    }

    @Test
    fun settingsIsWhereItWasLeftAfterACardOverIt() =
        drawingApp(model) {
            settingsUnder(CardKind.MINHAG)
            back()
            assertEquals(300f, pageScroll(), 1f)
        }

    @Test
    fun aCardUnderAnotherKeepsItsScroll() =
        drawingApp(model) {
            settingsUnder(CardKind.MINHAG, CardKind.CUSTOM)
            model.pages.open(Card.Rule("vestos.during-the-onah"))
            render()
            back()
            assertEquals(200f, pageScroll(), 1f)
            back()
            back()
            assertEquals(300f, pageScroll(), 1f)
        }

    @Test
    fun backFromAHalachaComesBackToWhereSheWas() {
        model.settings.choosePreset(PresetId.CUSTOM)
        val rule = Card.Rule("vestos.during-the-onah")
        drawingApp(model) {
            settingsUnder(CardKind.MINHAG, CardKind.CUSTOM)
            model.pages.open(rule)
            render()
            tapIcon(string(Res.string.settings_sources))
            assertEquals(Page.Setting(Card.Halacha(rule.key)), model.pages.stack.last())
            back()
            assertEquals(Page.Setting(rule), model.pages.stack.last())
            back()
            assertEquals(Page.Setting(CardKind.CUSTOM), model.pages.stack.last())
            assertEquals(200f, pageScroll(), 1f)
            back()
            assertEquals(Page.Setting(CardKind.MINHAG), model.pages.stack.last())
        }
    }

    @Test
    fun pagesComeBackFromSavedStateWithTheirScroll() {
        val saved =
            drawingApp(model) {
                settingsUnder(CardKind.MINHAG, CardKind.CUSTOM)
                save()
            }
        drawingApp(model, restored = saved) {
            render()
            assertEquals(200f, pageScroll(), 1f)
            back()
            back()
            assertEquals(300f, pageScroll(), 1f)
        }
    }

    @Test
    fun periodsNotYetSavedAreStillOnThePastPeriodsCardAfterASavedOnesEntryCloses() {
        val first = LocalDate(2026, 11, 8)
        val added = LocalDate(2026, 12, 4)
        model.withPastPeriod(first).pages.open(CardKind.PAST_PERIODS)
        val (add, notYet, save) =
            listOf(
                Res.string.past_add,
                Res.string.past_not_yet,
                DesignRes.string.save,
            ).map(::string)
        val rows = composed { keep -> keep(listOf(first, added).map { shortDateText(it) }) }
        val (saved, unsaved) = rows
        // The date picker's own name for the day, in the phone's language.
        val day = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).format(added.toJavaLocalDate())
        drawingApp(model) {
            tap(add)
            tap(day)
            tap(add)
            tap(notYet)
            tap(saved)
            assertEquals(Page.Entry, model.pages.stack.last())
            goBack()
            assertTrue(unsaved in texts(), "the period added is still there: ${texts()}")
            tap(save)
        }
        assertEquals(listOf(added, first), model.records.sightings().map { it.date })
    }

    @Test
    fun theLockKeepsEachPagesState() =
        drawingApp(model) {
            settingsUnder(CardKind.MINHAG)
            model.lockAfterAway(clock)
            render()
            model.unlock()
            render()
            assertEquals(Page.Setting(CardKind.MINHAG), model.pages.stack.last())
            back()
            assertEquals(300f, pageScroll(), 1f)
        }
}
