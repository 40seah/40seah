package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_zman
import app.fortyseah.luach.ui.res.help_compass_phone_title
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.tour.TourCompass
import app.fortyseah.places.Place
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.scrollToFoot
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapInPullDown
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.melbourne
import app.fortyseah.testing.TestPlaces.nearThePole
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.common
import app.fortyseah.zmanim.ui.res.shita_ateret_torah
import app.fortyseah.zmanim.ui.res.zman_all_shitos
import app.fortyseah.zmanim.ui.res.zmanim_options
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app's screens in every language and both themes, and its pages whole in every window. */
class LuachScreenshotTest : LuachScreenshots() {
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
            val pages = LuachTab.entries.map(LuachPage::Home) + LuachPage.Card.entries - LuachPage.Card.NETZ_AND_SHKIAH
            pages.forEach { page ->
                val name = if (page is LuachPage.Home) "tab-${page.tab}" else "card-$page"
                app("${name.lowercase()}-$suffix", rtl, model(page))
            }
            alertPages().forEach { (name, open) -> app("$name-$suffix", rtl, open, height = WHOLE_PAGE) }
            HelpTopic.entries.forEach { topic ->
                app("help-${topic.name.lowercase()}-$suffix", rtl, model(LuachPage.Help(topic)), height = WHOLE_PAGE)
            }
            val zmanim = listOf(LuachZman.DAWN, LuachZman.MISHEYAKIR, LuachZman.LATEST_EATING_CHAMETZ)
            (zmanim.map(ZmanimTable::key) + CalendarTime.entries.map { it.key }).forEach { key ->
                app("${key.replace('.', '-')}-$suffix", rtl, model(LuachPage.OfZman(key)))
            }
            // The first night of Chanukah is a Friday's: before the Shabbos candles, after Shabbos, and a weekday.
            for (day in 4..6) {
                val evening = model(now = "2026-12-0${day}T15:00")
                app("chanukah-$day-$suffix", rtl, evening, height = WHOLE_PAGE)
            }
            app("card-zmanim-changed-$suffix", rtl, changed(), height = WHOLE_PAGE)
            app("card-zmanim-height-$suffix", rtl, onAMountain(), height = WHOLE_PAGE + WHOLE_PAGE)
            app("tab-zmanim-height-$suffix", rtl, erevShabbosOnAMountain(), height = WHOLE_PAGE)
            val sheet = erevShabbosOnAMountain().apply { openZman = Zman.SUNSET to LocalDate(2027, 1, 1) }
            app("sheet-height-$suffix", rtl, sheet)
            for (tzeis in listOf("72-minutes", "6-degrees")) {
                val havdalah = model(now = "2026-12-26T12:00").apply { goBy(tzeis) }
                havdalah.openZman = Zman.HAVDALAH to LocalDate(2026, 12, 26)
                app("sheet-havdalah-$tzeis-$suffix", rtl, havdalah)
            }
            OF_SHEETS.keys.forEach { app("$it-of-a-sheet-$suffix", rtl, ofASheet(it)) }
            app("compass-turned-$suffix", rtl, turned(), height = WHOLE_PAGE)
            app("compass-to-mizrach-$suffix", rtl, turned(90f, isRough = false), height = WHOLE_PAGE)
            // From here Yerushalayim is the large mark, and the other stands where the dial has a letter.
            app("compass-from-melbourne-$suffix", rtl, turned(0f, melbourne), height = WHOLE_PAGE)
            app("compass-in-eretz-yisroel-$suffix", rtl, model(LuachPage.Card.COMPASS, place = tzfat))
            app("compass-in-yerushalayim-$suffix", rtl, model(LuachPage.Card.COMPASS, place = jerusalem))
            app("place-of-the-phone-$suffix", rtl, model(LuachPage.Card.PLACE, followsPhone = true))
            val day = model(LuachPage.Home(LuachTab.LUACH)).apply { luachDay = LocalDate(2027, 4, 21) }
            app("day-card-$suffix", rtl, day, height = WHOLE_PAGE)
            SetupStep.entries.forEach { step ->
                val asked = TestApp().open().apply { if (step != SetupStep.LANGUAGE) steps.push(step) }
                app("setup-${step.name.lowercase()}-$suffix", rtl, asked)
            }
            app("setup-answer-$suffix", rtl, answered())
        }

    @Test
    fun whyACompassCanBeOffIsWholeAtEveryTextSizeAndOnTheSmallestPhone() =
        inEveryLanguage { suffix, rtl ->
            (FONT_SCALES.map { TestWindow.PHONE to it } + (TestWindow.TINY to 1f)).forEach { (window, fontScale) ->
                drawnWhole(
                    "compass-why-${window.name.lowercase()}-x${fontScale.toInt()}-$suffix",
                    window,
                    rtl,
                    fontScale,
                    open = {
                        val opened = it.settle(0)
                        val why = it.nodeNamed(string(Res.string.help_compass_phone_title))
                        risen(it, it.settle(it.tapOn(why, opened)))
                    },
                    content = named(turned(), page = showing(LuachPage.Card.COMPASS)),
                )
            }
        }

    /** The compass of a phone in [place] that points to so many [degrees] and may say that it [isRough]. */
    private fun turned(
        degrees: Float = 45f,
        place: Place = brooklyn,
        isRough: Boolean = true,
    ) = TestApp()
        .apply { phone.compass = TourCompass().apply { turnTo(degrees, isRough) } }
        .openAt(place)
        .apply { pages.push(LuachPage.Card.COMPASS) }

    /** Alerts with one of each kind, some asking for the phone's leave, and the page of a new one and of an old one. */
    private fun alertPages(): Map<String, LuachModel> {
        fun held(
            page: LuachPage,
            isAllowed: Boolean = true,
            isExact: Boolean = isAllowed,
        ) = TestApp()
            .apply {
                phone.notificationsAllowed = isAllowed
                phone.exactAlarmsAllowed = isExact
            }.openAt()
            .apply {
                ALERTS.forEach(alerts::save)
                pages.push(page)
            }
        return mapOf(
            "alerts" to held(LuachPage.Card.ALERTS),
            "alerts-not-allowed" to held(LuachPage.Card.ALERTS, isAllowed = false),
            "alerts-not-exact" to held(LuachPage.Card.ALERTS, isExact = false),
            "alert-new" to held(LuachPage.OfAlert(ALERTS.first(), isNew = true)),
            "alert-off-zman" to held(LuachPage.OfAlert(of(LuachZman.MISHEYAKIR), isNew = true)),
            "alert-never" to held(LuachPage.OfAlert(of(Zman.HAVDALAH), isNew = true)),
            "alert-by-another" to held(LuachPage.OfAlert(ALERTS[1], isNew = false)),
            "alert-at-the-time" to held(LuachPage.OfAlert(ALERTS[2], isNew = false)),
            "alert-omer" to held(LuachPage.OfAlert(ALERTS.first { it.of == AlertOf.OfOmer }, isNew = false)),
        )
    }

    /** The page that the sheet called [name] in [OF_SHEETS] opens, in a town where he can go by its height, and does. */
    private fun ofASheet(name: String) =
        onAMountain(LuachPage.Home(LuachTab.ZMANIM)).apply {
            openZman = OF_SHEETS.getValue(name)
            pages.push(openZman!!.first.setting!!)
        }

    private fun of(zman: DayZman) = ALERTS.first { it.of == AlertOf.OfZman(zman) }

    /** Settings, Zmanim, with a tzeis and a misheyakir of his own that the library warns of. */
    private fun changed() =
        model(LuachPage.Card.ZMANIM).apply {
            goBy("50-minutes")
            goBy("66-seasonal-minutes", LuachZman.MISHEYAKIR)
        }

    /** Settings, Zmanim, or another [page] in a town where he can go by its height, and does. */
    private fun onAMountain(
        page: LuachPage = LuachPage.Card.ZMANIM,
        now: String = "2026-12-28T11:20",
    ) = model(page, now).apply { goByHeightOf(tzfat) }

    /** The day's zmanim there, with candle lighting and a tzeis that are some minutes from the level shkiah. */
    private fun erevShabbosOnAMountain() =
        onAMountain(LuachPage.Home(LuachTab.ZMANIM), "2027-01-01T03:00").apply { goBy("120-minutes") }

    /** The first run, once it knows his place. */
    private fun answered() =
        TestApp().open().apply {
            pickPlace(brooklyn)
            steps.push(SetupStep.PLACE)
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
                    check = { if (page == null) timesAtTheEnd("$name-x$fontScale-$suffix", it) },
                    content = page?.let { named(model, page = it) } ?: { LuachApp(model, dark = false) },
                )
                whole("time-left", model()) {
                    val timeLeft = string(Res.string.zmanim_time_left)
                    it.tapInPullDown(string(ZmanimRes.string.zmanim_options), timeLeft, it.settle(0))
                }
                val newAlert = LuachPage.OfAlert(ALERTS.first(), isNew = true)
                whole("alert-picker", model(), page = showing(newAlert)) {
                    risen(it, it.tapText(string(Res.string.alert_zman), it.settle(0)))
                }
                whole("height", onAMountain(), page = showing(LuachPage.Card.ZMANIM, tzfat)) {
                    val opened = it.settle(0)
                    it.scrollToFoot()
                    it.settle(opened)
                }
                whole("passed", model()) { it.tapText(string(Res.string.zmanim_passed, "4"), it.settle(0)) }
                whole("answer", answered())
                val ateretTorah = string(ZmanimRes.string.shita_ateret_torah)
                whole("replace", changed(), page = showing(LuachPage.Card.ZMANIM)) {
                    it.tapText(ateretTorah, it.settle(0))
                }
                val plag = ZmanimTable.key(LuachZman.PLAG_HAMINCHA)
                val others =
                    model()
                        .shitos
                        .choice(plag)
                        .others.size
                whole("all-shitos", model(), page = showing(LuachPage.OfZman(plag))) {
                    it.tapText(string(ZmanimRes.string.zman_all_shitos, "$others"), it.settle(0))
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
        // Of candle lighting, + has no room at the largest text.
        val ofSheets = (OF_SHEETS.keys - "candles").associate { "$it-of-a-sheet" to ofASheet(it) }
        wholeInEveryWindow(
            "tab",
            days.mapValues { (_, day) -> zmanim(day.first, day.second) } +
                mapOf(
                    "settings" to named(model()) { SettingsTab(it, Modifier) },
                    "place" to named(model()) { PlacePage(it, onBack = {}) },
                ) +
                listOf(LuachPage.Card.ZMANIM, LuachPage.Card.CHANUKAH, LuachPage.Card.HELP).associate { card ->
                    "$card".lowercase() to named(onAMountain(), page = showing(card, tzfat))
                } +
                (alertPages() + ofSheets).mapValues { (_, model) ->
                    named(model, page = showing(model.pages.pages.last(), model.locations.place!!))
                } +
                mapOf(
                    "compass" to named(turned(), page = showing(LuachPage.Card.COMPASS)),
                    "zmanim-changed" to named(changed(), page = showing(LuachPage.Card.ZMANIM)),
                    "by-height" to named(erevShabbosOnAMountain()) { ZmanimTab(it, tzfat, it.now(), Modifier) },
                    "preset" to named(model()) { PresetQuestion(it, it.progress(SetupStep.PRESET), onBack = {}) },
                ) +
                HelpTopic.entries.associate { topic ->
                    "help-${topic.name.lowercase()}" to
                        named(model(), page = showing(LuachPage.Help(topic)))
                },
        ) { name, window, fontScale, scene ->
            // The largest text on the smallest phone leaves some words no room beside a time.
            val hasRoom = window != TestWindow.TINY || fontScale < LARGEST_FONT
            // A choice has a radio button at its end, and its time in its note.
            val isChoice = "chanukah" in name || "by-another" in name || "off-zman" in name || "of-a-sheet" in name
            if (hasRoom && !isChoice) timesAtTheEnd(name, scene)
        }
    }

    private fun zmanim(
        now: String,
        place: Place,
    ) = named(model(now = now, place = place)) { ZmanimTab(it, place, it.now(), Modifier) }

    private companion object {
        val JUNE = LocalDate(2027, 6, 10)

        /** Sheets whose pages differ, each of a day that is not today. */
        val OF_SHEETS: Map<String, Pair<DayZman, LocalDate>> =
            mapOf(
                "zman" to (LuachZman.DAWN to JUNE),
                "tzeis" to (Zman.NIGHTFALL to JUNE),
                "netz" to (Zman.SUNRISE to JUNE),
                "candles" to (Zman.CANDLE_LIGHTING to LocalDate(2027, 4, 21)),
                "kiddush-levana" to (LuachZman.EARLIEST_KIDDUSH_LEVANA to LocalDate(2027, 1, 14)),
            )

        /** One of each kind that Alerts lists: by his shita and by another, off, of a zman that is off, and never ringing. */
        val ALERTS: List<Alert> =
            listOf(
                AlertOf.OfZman(LuachZman.LATEST_SHEMA) to 20,
                AlertOf.OfZman(LuachZman.LATEST_SHEMA, LuachZman.LATEST_SHEMA.common.last()) to 35,
                AlertOf.OfZman(Zman.SUNSET) to 0,
                AlertOf.OfZman(Zman.CANDLE_LIGHTING) to 40,
                AlertOf.OfZman(LuachZman.MISHEYAKIR) to 10,
                AlertOf.OfZman(LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS) to 120,
                AlertOf.OfZman(Zman.HAVDALAH) to 60,
                AlertOf.OfOmer to 30,
            ).mapIndexed { i, (of, minutes) -> Alert("$i", of, minutes, isOn = of != AlertOf.OfZman(Zman.SUNSET)) }
    }
}
