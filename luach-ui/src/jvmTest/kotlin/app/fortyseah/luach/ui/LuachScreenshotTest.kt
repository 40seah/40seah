package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.text.LocalZmanNames
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.text.ownZmanNames
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.places.Place
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.longyearbyen
import app.fortyseah.testing.TestPlaces.tromso
import kotlinx.datetime.LocalDate
import kotlin.test.Test

/** The app's screens in every language and both themes, and its pages whole in every window. */
class LuachScreenshotTest : ScreenshotTests(::luachPalette) {
    /** The app on [page], going by [place], with Jerusalem saved too. */
    private fun model(
        page: LuachPage = LuachPage.Home(LuachTab.ZMANIM),
        now: String = "2026-12-28T11:20",
        place: Place = brooklyn,
    ) = TestApp(now).openAt(jerusalem).apply {
        pickPlace(place)
        if (page is LuachPage.Home) selectTab(page.tab) else pages.push(page)
    }

    @Test
    fun theAppDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            val pages = LuachTab.entries.map(LuachPage::Home) + LuachPage.Card.entries
            pages.forEach { page ->
                val name = if (page is LuachPage.Home) "tab-${page.tab}" else "card-$page"
                listOf(false, true).forEach { dark ->
                    app("${name.lowercase()}-${if (dark) "dark" else "light"}-$suffix", rtl, model(page), dark)
                }
            }
            val day = model(LuachPage.Home(LuachTab.LUACH)).apply { luachDay = LocalDate(2027, 4, 21) }
            app("day-card-$suffix", rtl, day, height = WHOLE_CARD)
            SetupStep.entries.forEach { step ->
                val asked = TestApp().open().apply { if (step != SetupStep.LANGUAGE) steps.push(step) }
                app("setup-${step.name.lowercase()}-$suffix", rtl, asked)
            }
            val answered = TestApp().open().apply { pickPlace(brooklyn) }
            app("setup-answer-$suffix", rtl, answered.apply { steps.push(SetupStep.PLACE) })
        }

    /** The app for [model] as it is once whatever opens in it has come up. */
    private fun app(
        name: String,
        rtl: Boolean,
        model: LuachModel,
        dark: Boolean = false,
        height: Int = TestWindow.PHONE.height,
    ) = themed(name, rtl, dark, height = height, frames = SETTLING_FRAMES) { LuachApp(model, dark) }

    /** What a tap opens on the Zmanim tab: the time left in place of each time, and the zmanim that passed. */
    @Test
    fun theZmanimTabsOtherFacesDraw() =
        inEveryLanguage { suffix, rtl ->
            val model = model()
            drawnWhole(
                "zmanim-time-left-$suffix",
                TestWindow.PHONE,
                rtl,
                open = { it.settle(it.tapOn(it.nodeNamed(string(Res.string.zmanim_time_left)), 0)) },
            ) { LuachApp(model) }
            drawnWhole(
                "zmanim-passed-$suffix",
                TestWindow.PHONE,
                rtl,
                open = { it.tapText(string(Res.string.zmanim_passed, "4"), 0) },
            ) { LuachApp(model) }
        }

    /** Every zman of a day, on each kind of day the sun has, whole or a scroll away. */
    @Test
    fun theTabsAreWholeInEveryWindow() {
        val days =
            mapOf(
                "erev-pesach" to ("2027-04-21T08:00" to brooklyn),
                "never-dark" to ("2027-06-21T08:00" to helsinki),
                "late-shkiah" to ("2027-06-21T08:00" to fairbanks),
                "never-sets" to ("2027-06-21T08:00" to tromso),
                "never-rises" to ("2026-12-21T08:00" to tromso),
                "always-dark" to ("2026-12-21T08:00" to longyearbyen),
            )
        wholeInEveryWindow(
            "tab",
            days.mapValues { (_, day) -> zmanim(day.first, day.second) } +
                mapOf(
                    "settings" to named(model()) { SettingsTab(it, Modifier) },
                    "place" to named(model()) { PlacePage(it, onBack = {}) },
                ),
        )
    }

    private fun zmanim(
        now: String,
        place: Place,
    ) = named(model(now = now, place = place)) { ZmanimTab(it, place, it.now(), Modifier) }

    /** [page] of [model] with this app's names of the zmanim, as [LuachApp] draws it. */
    private fun named(
        model: LuachModel,
        page: @Composable (LuachModel) -> Unit,
    ): @Composable () -> Unit =
        {
            val names = ownZmanNames(LocalLocale.current.language)
            CompositionLocalProvider(LocalZmanNames provides names) { page(model) }
        }

    private companion object {
        /** Tall enough, in dp, for the card of a day with every zman. */
        const val WHOLE_CARD = 1400
    }
}
