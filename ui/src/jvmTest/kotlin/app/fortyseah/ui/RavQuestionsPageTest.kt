package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.rav_open
import app.fortyseah.ui.res.rav_take_back_confirm
import app.fortyseah.ui.res.settings_rav
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.ravQuestionTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Her rav's answers from an earlier version of the app, and the page they are taken back on (ADR 0162). */
class RavQuestionsPageTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-06T18:00:00Z"))
    private val model = startedLater(freshStore(clock), clock)
    private val row by lazy { string(Res.string.settings_rav) }

    private fun AppScene.takeBack(question: RavQuestion) {
        tap(string(ravQuestionTitle(question)))
        tap(string(Res.string.rav_take_back_confirm))
    }

    @Test
    fun settingsNamesHerRavsAnswersOnlyWhileThereIsOneAndTheLastTakenBackClosesThePage() {
        drawnStill(model.apply { pages.selectTab(Tab.Settings) }) { assertFalse(row in texts()) }
        model.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "always")
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, "later-day")
        drawnStill(model) {
            tap(row)
            takeBack(RavQuestion.ONAH_BEFORE_BEINONIS)
            assertEquals(Page.Setting(CardKind.RAV), model.pages.stack.last(), "one is left")
            takeBack(RavQuestion.SIGHTING_AFTER_SUNSET)
            assertEquals(Page.Home(Tab.Settings), model.pages.stack.last())
            assertFalse(row in texts())
        }
        assertEquals(emptyMap(), model.settings.halachic().ravAnswers)
    }

    @Test
    fun thePageClosesWhenTheLastAnswerIsTakenBackOnAnotherPhone() {
        model.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "always")
        model.pages.selectTab(Tab.Settings)
        model.pages.open(CardKind.RAV)
        drawnStill(model) {
            assertEquals(Page.Setting(CardKind.RAV), model.pages.stack.last())
            // As the sync does it: not by a tap on the page.
            model.settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
            render()
            assertEquals(Page.Home(Tab.Settings), model.pages.stack.last())
        }
    }

    @Test
    fun aQuestionHeIsAskedEachTimeIsAnsweredOnThePageAndThenNoLongerRaised() {
        // Synthetic: a sighting in bein hashmashos, 15 minutes or so after sunset, by a minhag that counts the day after.
        val store = freshStore(clock).also { it.add(History(brooklyn).apply { sighting("2026-11-10T16:55") }) }
        val model = startedLater(store, clock).also { it.locations.chooseDefaultPlace(brooklyn) }
        model.settings.choosePreset(PresetId.SHULCHAN_ARUCH)
        val question = RavQuestion.SIGHTING_AFTER_SUNSET
        model.settings.answerRav(question, RAV_EACH_TIME)
        model.pages.open(CardKind.RAV)
        drawnStill(model) {
            assertTrue(string(Res.string.rav_open) in texts())
            // Its row under "To ask", above the one with his answer, which is taken back.
            tapFirst(string(ravQuestionTitle(question)))
            tap(string(optionLabel("earlier-day")))
            assertFalse(string(Res.string.rav_open) in texts())
        }
        assertEquals(mapOf(question to "earlier-day"), model.settings.halachic().ravAnswers)
    }
}
