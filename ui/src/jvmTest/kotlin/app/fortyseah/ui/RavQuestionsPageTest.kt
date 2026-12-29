package app.fortyseah.ui

import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.rav_take_back_confirm
import app.fortyseah.ui.res.settings_rav
import app.fortyseah.ui.settings.ravQuestionTitle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Her rav's answers from an earlier version of the app, and the page they are taken back on (ADR 0156). */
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
        assertTrue(
            model.settings
                .halachic()
                .ravAnswers
                .isEmpty(),
        )
    }
}
