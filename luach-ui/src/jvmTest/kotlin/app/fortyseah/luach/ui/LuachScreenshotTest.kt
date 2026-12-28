package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.zman_all_shitos
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.places.Place
import app.fortyseah.screenkit.FONT_SCALES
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
import app.fortyseah.testing.TestPlaces.nearThePole
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.TZEIS_SHITOS
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.library
import app.fortyseah.zmanim.ui.res.shita_ateret_torah
import app.fortyseah.zmanim.ui.res.zmanim_options
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app's screens in every language and both themes, and its pages whole in every window. */
class LuachScreenshotTest : ScreenshotTests(::luachPalette) {
    /** The app on [page], going by [place], with Jerusalem saved too. */
    private fun model(
        page: LuachPage = LuachPage.Home(LuachTab.ZMANIM),
        now: String = "2026-12-28T11:20",
        place: Place = brooklyn,
        followsPhone: Boolean = false,
    ) = TestApp(now).apply { phone.locationAllowed = followsPhone }.openAt(jerusalem).apply {
        if (followsPhone) followPhone(place) else pickPlace(place)
        if (page is LuachPage.Home) selectTab(page.tab) else pages.push(page)
    }

    @Test
    fun theAppDrawsInEveryLanguageAndTheme() =
        inEveryLanguage { suffix, rtl ->
            val pages = LuachTab.entries.map(LuachPage::Home) + LuachPage.Card.entries
            pages.forEach { page ->
                val name = if (page is LuachPage.Home) "tab-${page.tab}" else "card-$page"
                app("${name.lowercase()}-$suffix", rtl, model(page))
            }
            HelpTopic.entries.forEach { app("help-${it.name.lowercase()}-$suffix", rtl, model(LuachPage.Help(it))) }
            val zmanim = listOf(LuachZman.DAWN, LuachZman.MISHEYAKIR, LuachZman.LATEST_EATING_CHAMETZ)
            (zmanim.map(ZmanimTable::key) + CalendarTime.entries.map { it.key }).forEach { key ->
                app("${key.replace('.', '-')}-$suffix", rtl, model(LuachPage.OfZman(key)))
            }
            // The first night of Chanukah is a Friday's: before the Shabbos candles, after Shabbos, and a weekday.
            for (day in 4..6) {
                val evening = model(now = "2026-12-0${day}T15:00")
                app("chanukah-$day-$suffix", rtl, evening, height = WHOLE_CARD)
            }
            app("card-zmanim-changed-$suffix", rtl, changed(), height = WHOLE_CARD)
            app("place-of-the-phone-$suffix", rtl, model(LuachPage.Card.PLACE, followsPhone = true))
            val day = model(LuachPage.Home(LuachTab.LUACH)).apply { luachDay = LocalDate(2027, 4, 21) }
            app("day-card-$suffix", rtl, day, height = WHOLE_CARD)
            SetupStep.entries.forEach { step ->
                val asked = TestApp().open().apply { if (step != SetupStep.LANGUAGE) steps.push(step) }
                app("setup-${step.name.lowercase()}-$suffix", rtl, asked)
            }
            app("setup-answer-$suffix", rtl, answered())
        }

    /** Settings, Zmanim, with a tzeis and a misheyakir of his own that the library warns of. */
    private fun changed() =
        model(LuachPage.Card.ZMANIM).apply {
            val misheyakir = LuachZman.MISHEYAKIR
            shitos.choose(shitos.choice(CalendarTime.NIGHTFALL.key), TZEIS_SHITOS.of("50-minutes"))
            shitos.choose(shitos.choice(ZmanimTable.key(misheyakir)), misheyakir.library.of("66-seasonal-minutes"))
        }

    /** The first run, once it knows his place. */
    private fun answered() =
        TestApp().open().apply {
            pickPlace(brooklyn)
            steps.push(SetupStep.PLACE)
        }

    /** The app for [model], light and dark, as it is once whatever opens in it has come up. */
    private fun app(
        name: String,
        rtl: Boolean,
        model: LuachModel,
        height: Int = TestWindow.PHONE.height,
    ) = lightAndDark(name, rtl, height = height, frames = SETTLING_FRAMES) {
        LuachApp(model, dark = LocalPalette.current == luachPalette(dark = true))
    }

    /** What a tap opens on the Zmanim tab, and the first run's answer, whole at the usual text size and the largest. */
    @Test
    fun whatATapOpensIsWholeAtEveryTextSize() =
        inEveryLanguage { suffix, rtl ->
            FONT_SCALES.forEach { fontScale ->
                fun whole(
                    name: String,
                    model: LuachModel,
                    page: (@Composable (LuachModel) -> Unit)? = null,
                    open: (ImageComposeScene) -> Long = { it.settle(0) },
                ) = drawnWhole(
                    "$name-x${fontScale.toInt()}-$suffix",
                    TestWindow.PHONE,
                    rtl,
                    fontScale,
                    asPage = page != null,
                    open = open,
                    content = page?.let { named(model, it) } ?: { LuachApp(model, dark = false) },
                )
                whole("time-left", model()) {
                    listOf(
                        ZmanimRes.string.zmanim_options,
                        Res.string.zmanim_time_left,
                    ).fold(it.settle(0)) { time, icon ->
                        it.settle(it.tapOn(it.nodeNamed(string(icon)), time))
                    }
                }
                whole("passed", model()) { it.tapText(string(Res.string.zmanim_passed, "4"), it.settle(0)) }
                whole("answer", answered())
                val ateretTorah = string(ZmanimRes.string.shita_ateret_torah)
                whole("replace", changed(), page = { CardOf(LuachPage.Card.ZMANIM, it, brooklyn, it.now()) }) {
                    it.tapText(ateretTorah, it.settle(0))
                }
                val plag = ZmanimTable.key(LuachZman.PLAG_HAMINCHA)
                val others =
                    model()
                        .shitos
                        .choice(plag)
                        .others.size
                whole("all-shitos", model(), page = { CardPage("", {}) { ZmanPage(it, plag, brooklyn, it.now()) } }) {
                    it.tapText(string(Res.string.zman_all_shitos, "$others"), it.settle(0))
                }
            }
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
                "always-dark" to ("2026-12-21T08:00" to nearThePole),
            )
        wholeInEveryWindow(
            "tab",
            days.mapValues { (_, day) -> zmanim(day.first, day.second) } +
                mapOf(
                    "settings" to named(model()) { SettingsTab(it, Modifier) },
                    "place" to named(model()) { PlacePage(it, onBack = {}) },
                ) +
                listOf(LuachPage.Card.ZMANIM, LuachPage.Card.CHANUKAH, LuachPage.Card.HELP).associate { card ->
                    "$card".lowercase() to named(model()) { CardOf(card, it, brooklyn, it.now()) }
                } +
                mapOf(
                    "zmanim-changed" to named(changed()) { CardOf(LuachPage.Card.ZMANIM, it, brooklyn, it.now()) },
                    "help-chanukah" to named(model()) { CardPage("", {}) { HelpPage(HelpTopic.CHANUKAH) } },
                    "help-rounding" to named(model()) { CardPage("", {}) { HelpPage(HelpTopic.ROUNDING) } },
                    "preset" to named(model()) { PresetQuestion(it, it.progress(SetupStep.PRESET), onBack = {}) },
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
    ): @Composable () -> Unit = { FortySeahTheme(dark = false, ::luachPalette) { OwnZmanNames { page(model) } } }

    private companion object {
        /** Tall enough, in dp, for the card of a day with every zman. */
        const val WHOLE_CARD = 1400
    }
}
