package app.fortyseah.ui

import app.fortyseah.data.SettingScope
import app.fortyseah.data.SettingsRepository
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.WhatsNew
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.whats_new
import app.fortyseah.ui.res.whats_new_beta
import app.fortyseah.ui.res.whats_new_in
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class WhatsNewModelTest {
    private val clock = TestClock(Instant.parse("2026-12-20T12:00:00Z"))
    private val store = freshStore(clock)

    private val phone = VersionedPhone("0.1.2+pr90.12")

    /** The app opened again on the same phone, as after an update. */
    private fun reopened(version: String) = AppModel(store, phone.apply { appVersion = version }, clock)

    @Test
    fun aNewPhoneNeverSeesWhatsNewNorAfterRestarting() {
        val model = AppModel(store, phone, clock)
        assertNull(model.whatsNew(), "not over the first run")
        model.pastFirstRun()
        assertNull(model.whatsNew())
        assertNull(reopened("0.1.2").whatsNew())
    }

    @Test
    fun anUpdateShowsItOnceFromTheVersionSeenUntilItIsClosed() {
        AppModel(store, phone, clock).pastFirstRun()
        val model = reopened("0.1.4+pr95.3")
        assertEquals(WhatsNew("0.1.4", "0.1.2"), model.whatsNew())
        model.sawWhatsNew()
        assertNull(model.whatsNew())
        assertNull(reopened("0.1.4").whatsNew())
    }

    @Test
    fun aPhoneSetUpBeforeWhatsNewSeesTheRunningVersionOnce() {
        // As 0.1.2 left it: setup done, and no version seen.
        store.settings.put(AppModel.SETUP_DONE_KEY, JsonPrimitive(true))
        assertNull(AppModel(store, NoPlatform, clock).whatsNew(), "a build with no version shows nothing")
        assertEquals(WhatsNew("0.1.3"), reopened("0.1.3").whatsNew())
    }

    @Test
    fun itWaitsForTheAppToBeUnlocked() {
        AppModel(store, phone, clock).pastFirstRun().setFlag(Flag.APP_LOCK, true)
        val model = reopened("0.1.3")
        assertNull(model.whatsNew())
        model.unlock()
        assertEquals(WhatsNew("0.1.3", "0.1.2"), model.whatsNew())
    }

    @Test
    fun todayShowsTheNotesOfEveryVersionSkippedAndBackClosesThemForGood() {
        AppModel(store, phone.apply { appVersion = "0.1.0" }, clock).pastFirstRun()
        val model = reopened("0.1.2")
        drawingApp(model) {
            render()
            assertTrue(listOf(string(Res.string.whats_new), "0.1.2", "0.1.1").all { it in texts() })
            pressBack()
            render()
            assertFalse(string(Res.string.whats_new) in texts())
        }
        assertNull(model.whatsNew())
    }

    @Test
    fun anUpdateWithNoNotesClosesAtOnceAndWaitsForTheNext() {
        AppModel(store, phone, clock).pastFirstRun()
        val model = reopened("9.9.9")
        drawingApp(model) { render() }
        assertNull(model.whatsNew())
    }

    @Test
    fun aboutOpensTheRunningVersionsNotesAtAnyTime() {
        val model = AppModel(store, phone.apply { appVersion = "0.1.2" }, clock).pastFirstRun()
        model.selectTab(Tab.Settings)
        model.open(Card(CardKind.ABOUT))
        drawingApp(model) {
            render()
            tap(string(Res.string.whats_new))
            assertTrue(runBlocking { getString(Res.string.whats_new_in, "0.1.2") } in texts())
        }
    }

    @Test
    fun aBetaReleasesNotesOpenWithTheBetaNote() {
        AppModel(store, phone.apply { appVersion = "0.1.1" }, clock).pastFirstRun()
        drawingApp(reopened("0.1.2")) {
            render()
            assertTrue(string(Res.string.whats_new_beta) in texts())
        }
    }

    @Test
    fun theVersionSeenStaysOnThePhone() {
        assertEquals(SettingScope.DEVICE, SettingsRepository.scopeOf(AppModel.WHATS_NEW_KEY))
    }
}
