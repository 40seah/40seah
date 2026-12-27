package app.fortyseah.shell

import androidx.compose.foundation.layout.Column
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.type
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.language_system
import app.fortyseah.shell.res.settings_search_none
import app.fortyseah.shell.res.whats_new
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The frame's own screens, with nothing of an app's on them. The changelog and the cards here are made up. */
class ShellScreensTest : ScreenshotTests() {
    private val changelogs = Changelogs({ "## 0.2.0\n\n- Something new\n" }, { "https://example.org/$it" })

    private enum class Kind(
        override val title: StringResource,
        override val icon: LineIcon? = null,
        override val under: Kind? = null,
    ) : SettingKind {
        LANGUAGE(Res.string.language_system, LineIcon.GLOBE),
        NEWS(Res.string.whats_new, under = LANGUAGE),
    }

    private data class Opened(
        override val kind: Kind,
    ) : SettingTarget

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
        val all = Kind.entries.map { SearchableSetting(it.title, Opened(it)) }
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
            assertEquals(Opened(Kind.NEWS), opened)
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
}
