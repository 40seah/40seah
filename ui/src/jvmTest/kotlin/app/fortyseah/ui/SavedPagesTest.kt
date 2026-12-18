package app.fortyseah.ui

import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Each page under the one on top is shown again where it was left: on Back, after the lock, after recreation. */
class SavedPagesTest {
    private val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))
    private val store = freshStore(clock)
    private val model =
        AppModel(store, object : Platform {}, clock).pastFirstRun().also { it.currentPlace = brooklyn }
    private val minhag = Card(CardKind.MINHAG)
    private val custom = Card(CardKind.CUSTOM)

    /** On Settings scrolled 300 px, with [cards] opened over it, the last scrolled 200 px when there are two. */
    private fun AppScene.settingsUnder(vararg cards: Card) {
        model.selectTab(Tab.Settings)
        render()
        scrollPageBy(300f)
        for (card in cards) {
            model.open(card)
            render()
        }
        if (cards.size > 1) scrollPageBy(200f)
    }

    /** Back as the page's own button does it, and the page under it drawn. */
    private fun AppScene.back() {
        model.back()
        render()
    }

    @Test
    fun settingsIsWhereItWasLeftAfterACardOverIt() =
        drawingApp(model) {
            settingsUnder(minhag)
            back()
            assertEquals(300f, pageScroll(), 1f)
        }

    @Test
    fun aCardUnderAnotherKeepsItsScroll() =
        drawingApp(model) {
            settingsUnder(minhag, custom)
            model.open(Card(CardKind.RULE, "vestos.during-the-onah"))
            render()
            back()
            assertEquals(200f, pageScroll(), 1f)
            back()
            back()
            assertEquals(300f, pageScroll(), 1f)
        }

    @Test
    fun pagesComeBackFromSavedStateWithTheirScroll() {
        val saved =
            drawingApp(model) {
                settingsUnder(minhag, custom)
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
    fun theLockKeepsEachPagesState() =
        drawingApp(model) {
            settingsUnder(minhag)
            model.setFlag(Flag.APP_LOCK, true)
            model.leaveApp()
            clock.time += AppModel.LOCK_GRACE
            model.returnToApp()
            render()
            assertTrue(model.locked)
            model.unlock()
            render()
            assertEquals(Page.Setting(minhag), model.pages.last())
            back()
            assertEquals(300f, pageScroll(), 1f)
        }
}
