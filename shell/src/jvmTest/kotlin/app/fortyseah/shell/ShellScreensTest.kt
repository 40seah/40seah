package app.fortyseah.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.topmost
import app.fortyseah.screenkit.type
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.language_system
import app.fortyseah.shell.res.notif_keep
import app.fortyseah.shell.res.notif_never_sleeping
import app.fortyseah.shell.res.settings_search_none
import app.fortyseah.shell.res.whats_new
import app.fortyseah.testing.TestClock
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The frame's own screens, with nothing of an app's on them. The changelog and the cards here are made up. */
class ShellScreensTest : ScreenshotTests() {
    private val changelogs = Changelogs({ "## 0.2.0\n\n- Something new\n" }, { "https://example.org/$it" })

    private class App : AppState(TestClock()) {
        override fun returnToApp() = Unit

        override fun leaveApp() = Unit
    }

    /** A phone whose page for [pausesWhenUnused] counts how often it [opened]. */
    private class Phone(
        override val notificationsAllowed: Boolean = true,
        override val pausesWhenUnused: Boolean? = true,
        override val hasNeverSleepingList: Boolean = false,
    ) : PhoneReminders {
        var opened = 0

        override fun openPauseSetting() {
            opened++
        }
    }

    private fun permissions(phone: PhoneReminders): @Composable () -> Unit =
        { App().ReminderPermissions(phone, ALLOW, isOnList = false, setOnList = {}) }

    private enum class Opened(
        override val title: StringResource,
        override val icon: LineIcon? = null,
        override val under: Opened? = null,
    ) : SettingTarget {
        LANGUAGE(Res.string.language_system, LineIcon.GLOBE),
        NEWS(Res.string.whats_new, under = LANGUAGE),
    }

    @Test
    fun whatsNewShowsTheRunningVersionsNotes() {
        val shown = textsDrawn(SETTLING_FRAMES) { WhatsNewSheet(WhatsNew("0.2.0"), changelogs) {} }
        assertTrue("Something new" in shown, "$shown")
    }

    @Test
    fun whatsNewClosesAtOnceWithNothingToShow() {
        var closed = false
        whileComposed(content = { WhatsNewSheet(WhatsNew("0.9.0"), changelogs) { closed = true } }) { it.settle(0) }
        assertTrue(closed)
    }

    @Test
    fun settingsShowsTheAppsRowsUntilSomethingIsTypedAndThenWhatWasFound() {
        val all = Opened.entries.map { SearchableSetting(it.title, it) }
        val row = "A row of the app's"
        var opened: Opened? = null
        whileComposed(
            content = { SettingsPage({ settingsFound(it, all) }, { opened = it }) { ListRow(row) } },
        ) { scene ->
            var time = scene.settle(0)
            assertTrue(row in scene.texts(), "${scene.texts()}")
            scene.type(0, "new")
            time = scene.settle(time)
            // What was found, and under it the page that has its row.
            val found = listOf(string(Res.string.whats_new), string(Res.string.language_system))
            assertTrue(scene.texts().containsAll(found), "${scene.texts()}")
            assertFalse(row in scene.texts())
            scene.tapText(found.first(), time)
            assertEquals(Opened.NEWS, opened)
        }
    }

    @Test
    fun settingsSaysSoWhenNothingIsFound() {
        val none =
            whileComposed(content = { SettingsPage<Opened>({ settingsFound(it, emptyList()) }, {}) {} }) { scene ->
                scene.type(0, "xyz")
                scene.settle(0)
                scene.texts()
            }
        assertTrue(string(Res.string.settings_search_none) in none, "$none")
    }

    @Test
    fun thePhonesOwnLinesComeOnceRemindersAreAllowed() {
        val keep = string(Res.string.notif_keep)
        val never = string(Res.string.notif_never_sleeping)

        fun lines(phone: PhoneReminders) =
            textsDrawn(content = permissions(phone)).filter { it in listOf(ALLOW, keep, never) }
        assertEquals(listOf(ALLOW), lines(Phone(notificationsAllowed = false, hasNeverSleepingList = true)))
        assertEquals(listOf(ALLOW, keep, never), lines(Phone(hasNeverSleepingList = true)))
        assertEquals(listOf(ALLOW, keep), lines(Phone()))
        // An iPhone, which never pauses the app, has nothing more to allow.
        assertEquals(listOf(ALLOW), lines(Phone(pausesWhenUnused = null)))
    }

    @Test
    fun aLineIsTappedUntilItIsDone() {
        fun lineOpens(pauses: Boolean): Int {
            val phone = Phone(pausesWhenUnused = pauses)
            whileComposed(content = permissions(phone)) {
                it.settle(it.tapOn(it.topmost(string(Res.string.notif_keep))!!, it.settle(0)))
            }
            return phone.opened
        }
        assertEquals(1, lineOpens(pauses = true))
        assertEquals(0, lineOpens(pauses = false), "done already")
    }

    @Test
    fun theLanguageCardNamesEachLanguageInItselfAndPicksIt() {
        var chosen: String? = null
        val phone =
            object : PhoneLanguage {
                override fun chooseLanguage(tag: String?) {
                    chosen = tag
                }
            }
        whileComposed(content = { Column { LanguageChoices(phone) } }) { scene ->
            val time = scene.settle(0)
            assertTrue(scene.texts().containsAll(listOf("English", "עברית", "ייִדיש")), "${scene.texts()}")
            assertEquals(
                APP_LANGUAGES.size + 1,
                scene.texts().toSet().size,
                "a name of its own for each, and the phone's",
            )
            scene.tapText("עברית", time)
        }
        assertEquals("he", chosen)
    }

    private companion object {
        /** What the made-up app calls its first line. */
        const val ALLOW = "Allow them"
    }
}
