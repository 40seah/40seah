package app.fortyseah.ui

import app.fortyseah.design.res.cancel
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.icon_confirm
import app.fortyseah.ui.res.icon_title
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.setup.FirstRun
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The app's icon on the phone: its card in Settings, and setup's question on an iPhone (ADR 0167). */
class AppIconTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-30T17:00:00Z")
    private val android = ReminderPhone(homeIcon = HomeIcon.RING, closesForIcon = true)
    private val iPhone = ReminderPhone(homeIcon = HomeIcon.LETTERS)
    private val title = string(CardKind.APP_ICON.title)
    private val asks = string(Res.string.icon_title)

    /** The card on [phone], while [act] works it. */
    private fun onCard(
        phone: Platform,
        act: AppScene.() -> Unit,
    ) {
        val model = sampleModel(now, phone = phone)
        model.pages.selectTab(Tab.Settings)
        model.pages.open(CardKind.APP_ICON)
        drawnStill(model, act = act)
    }

    @Test
    fun aPhoneThatClosesTheAppForItIsAskedFirst() =
        onCard(android) {
            tap(string(HomeIcon.LETTERS.title))
            assertTrue(asks in texts())
            tap(string(DesignRes.string.cancel))
            assertEquals(HomeIcon.RING, android.homeIcon)
            tap(string(HomeIcon.LETTERS.title))
            tap(string(Res.string.icon_confirm))
            assertEquals(HomeIcon.LETTERS, android.homeIcon)
        }

    @Test
    fun theIconSheHasAsksNothing() =
        onCard(android) {
            tap(string(HomeIcon.RING.title))
            assertFalse(asks in texts())
        }

    @Test
    fun anIphoneChangesItAtOnce() =
        onCard(iPhone) {
            tap(string(HomeIcon.PAGE.title))
            assertFalse(asks in texts())
            assertEquals(HomeIcon.PAGE, iPhone.homeIcon)
        }

    @Test
    fun aPhoneThatCannotChangeItHasNoRowForIt() {
        val model = sampleModel(now, phone = ReminderPhone())
        model.pages.selectTab(Tab.Settings)
        drawnStill(model) { assertFalse(title in texts()) }
    }

    /** The steps of a first run on [phone], in order, of a calendar of its own or [fromAnotherPhone]. */
    private fun steps(
        phone: Platform,
        fromAnotherPhone: Boolean = false,
    ): List<SetupStep> {
        val model = AppModel(freshStore(TestClock(now)), phone, TestClock(now))
        model.locations.chooseDefaultPlace(brooklyn)
        return buildList {
            while (true) {
                val step = model.setup.current ?: break
                add(step)
                model.setup.nextStep(step, fromAnotherPhone)
            }
        }
    }

    @Test
    fun onlySetupOfHerOwnCalendarOnAnIphoneAsksForIt() {
        val steps = steps(iPhone)
        assertEquals(SetupStep.REMINDERS, steps[steps.indexOf(SetupStep.ICON) + 1])
        assertFalse(SetupStep.ICON in steps(android))
        assertFalse(SetupStep.ICON in steps(ReminderPhone()))
        assertFalse(SetupStep.ICON in steps(iPhone, fromAnotherPhone = true))
    }

    @Test
    fun theCardAndTheQuestionInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            val model = sampleModel(now, phone = android)
            lightAndDark("app-icon-card-$suffix", rtl) { SettingCard(CardKind.APP_ICON, model, android) }
            lightAndDark("app-icon-setup-$suffix", rtl) { FirstRun(SetupStep.ICON, model, iPhone, now) }
        }
}
