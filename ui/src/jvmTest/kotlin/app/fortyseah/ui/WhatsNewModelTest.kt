package app.fortyseah.ui

import app.fortyseah.screenkit.string
import app.fortyseah.shell.WhatsNew
import app.fortyseah.shell.res.whats_new
import app.fortyseah.shell.res.whats_new_beta
import app.fortyseah.shell.res.whats_new_in
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PhoneValue
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.shell.res.Res as ShellRes

class WhatsNewModelTest {
    private val clock = TestClock(Instant.parse("2026-12-20T12:00:00Z"))
    private val store = freshStore(clock)

    private val phone = VersionedPhone("0.1.2+pr90.12")

    /** The app opened on this phone at [version]: again, after an update, when the store already has a run. */
    private fun reopened(version: String) = AppModel(store, phone.apply { appVersion = version }, clock)

    @Test
    fun aNewPhoneNeverSeesWhatsNewNorAfterRestarting() {
        val model = AppModel(store, phone, clock)
        assertNull(model.setup.whatsNew(), "not over the first run")
        model.pastFirstRun()
        assertNull(model.setup.whatsNew())
        assertNull(reopened("0.1.2").setup.whatsNew())
    }

    @Test
    fun anUpdateShowsItOnceFromTheVersionSeenUntilItIsClosed() {
        AppModel(store, phone, clock).pastFirstRun()
        val model = reopened("0.1.4+pr95.3")
        assertEquals(WhatsNew("0.1.4", "0.1.2"), model.setup.whatsNew())
        model.setup.sawWhatsNew()
        assertNull(model.setup.whatsNew())
        assertNull(reopened("0.1.4").setup.whatsNew())
    }

    @Test
    fun aPhoneSetUpBeforeWhatsNewSeesTheRunningVersionOnce() {
        // As 0.1.2 left it: setup done, and no version seen.
        store.settings.put(PhoneValue.SETUP_DONE, JsonPrimitive(true))
        assertNull(AppModel(store, NoPlatform, clock).setup.whatsNew(), "a build with no version shows nothing")
        assertEquals(WhatsNew("0.1.3"), reopened("0.1.3").setup.whatsNew())
    }

    @Test
    fun itWaitsForTheAppToBeUnlocked() {
        AppModel(store, phone, clock).pastFirstRun().setFlag(Flag.APP_LOCK, true)
        val model = reopened("0.1.3")
        assertNull(model.setup.whatsNew())
        model.unlock()
        assertEquals(WhatsNew("0.1.3", "0.1.2"), model.setup.whatsNew())
    }

    @Test
    fun todayShowsTheNotesOfEveryVersionSkippedAndBackClosesThemForGood() {
        reopened("0.1.0").pastFirstRun()
        val model = reopened("0.1.2")
        drawingApp(model) {
            render()
            assertTrue(listOf(string(ShellRes.string.whats_new), "0.1.2", "0.1.1").all { it in texts() })
            pressBack()
            render()
            assertFalse(string(ShellRes.string.whats_new) in texts())
        }
        assertNull(model.setup.whatsNew())
    }

    @Test
    fun anUpdateWithNoNotesClosesAtOnceAndWaitsForTheNext() {
        AppModel(store, phone, clock).pastFirstRun()
        val model = reopened("9.9.9")
        drawingApp(model) { render() }
        assertNull(model.setup.whatsNew())
    }

    @Test
    fun aboutOpensTheRunningVersionsNotesAtAnyTime() {
        val model = reopened("0.1.2").pastFirstRun()
        model.pages.selectTab(Tab.Settings)
        model.pages.open(Card(CardKind.ABOUT))
        drawingApp(model) {
            render()
            tap(string(ShellRes.string.whats_new))
            assertTrue(string(ShellRes.string.whats_new_in, "0.1.2") in texts())
        }
    }

    @Test
    fun aBetaReleasesNotesOpenWithTheBetaNote() {
        reopened("0.1.1").pastFirstRun()
        drawingApp(reopened("0.1.2")) {
            render()
            assertTrue(string(ShellRes.string.whats_new_beta) in texts())
        }
    }
}
