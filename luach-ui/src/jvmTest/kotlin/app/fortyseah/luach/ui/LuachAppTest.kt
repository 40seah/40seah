package app.fortyseah.luach.ui

import androidx.compose.material3.Text
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.res.ok
import app.fortyseah.design.res.remove
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.skip
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.about_learning
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_sunset
import app.fortyseah.luach.ui.res.help_chanukah
import app.fortyseah.luach.ui.res.help_chanukah_shitos
import app.fortyseah.luach.ui.res.help_rounding
import app.fortyseah.luach.ui.res.help_rounding_sides
import app.fortyseah.luach.ui.res.place_remove
import app.fortyseah.luach.ui.res.places_saved
import app.fortyseah.luach.ui.res.preset_replace_confirm
import app.fortyseah.luach.ui.res.preset_undo
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.siddur_soon
import app.fortyseah.luach.ui.res.sun_never_dark
import app.fortyseah.luach.ui.res.tab_luach
import app.fortyseah.luach.ui.res.tab_siddur
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.res.tzeis_shabbos
import app.fortyseah.luach.ui.res.undo
import app.fortyseah.luach.ui.res.zmanim_passed
import app.fortyseah.luach.ui.res.zmanim_time_left
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.headingsDrawn
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.shell.res.offer_dismiss
import app.fortyseah.shell.res.section_help
import app.fortyseah.shell.res.whats_new_in
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.testing.at
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.BundledPlaces
import app.fortyseah.zmanim.ui.res.location_allow
import app.fortyseah.zmanim.ui.res.place_use_current
import app.fortyseah.zmanim.ui.res.sun_no_time
import app.fortyseah.zmanim.ui.res.tab_zmanim
import app.fortyseah.zmanim.ui.res.time_hours
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.res.time_minutes
import app.fortyseah.zmanim.ui.res.travel_title
import app.fortyseah.zmanim.ui.res.travel_update
import app.fortyseah.zmanim.ui.res.where_title
import app.fortyseah.zmanim.ui.res.zman_all_shitos
import app.fortyseah.zmanim.ui.res.zman_latest_eating_chametz_about
import app.fortyseah.zmanim.ui.res.zman_yours
import app.fortyseah.zmanim.ui.res.zmanim_from_height
import app.fortyseah.zmanim.ui.res.zmanim_options
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import app.fortyseah.zmanim.ui.text.title
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app on screen, worked by taps. */
class LuachAppTest : ScreenshotTests(::luachPalette) {
    private val app = TestApp()

    @Test
    fun theFirstRunAsksTheLanguageThePlaceAndThePresetAndOpensToday() {
        val model = app.open()
        onScreen(model) {
            tap(string(DesignRes.string.setup_continue))
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            model.pickPlace(brooklyn)
            render()
            assertTrue("Shkiah" in texts(), "his place's times show that it is right: ${texts()}")
            tap(string(DesignRes.string.setup_continue))
            assertTrue(isChosen("Gra"))
            tap("Ba’al HaTanya")
            tap(string(DesignRes.string.setup_continue))
            tap(string(ShellRes.string.offer_dismiss))
            assertTrue(texts().any { brooklyn.label!! in it }, "${texts()}")
            assertOnToday()
        }
        assertFalse(app.open().settingUp)
        assertEquals(
            "baal-hatanya",
            app
                .open()
                .shitos.preset.authority.key,
        )
    }

    @Test
    fun thePresetQuestionCanBeSkipped() {
        val model = app.open().apply { pickPlace(brooklyn) }
        onScreen(model) {
            repeat(2) { tap(string(DesignRes.string.setup_continue)) }
            tap(string(DesignRes.string.skip))
            tap(string(ShellRes.string.offer_dismiss))
            assertOnToday()
        }
        assertEquals(
            "gra",
            app
                .open()
                .shitos.preset.authority.key,
        )
    }

    /** Settings, Zmanim, for [model], opened by the row that names his preset. */
    private fun onZmanimSettings(
        model: LuachModel,
        act: AppScene.() -> Unit,
    ) = onScreen(model.apply { selectTab(LuachTab.SETTINGS) }) {
        tap("Gra")
        act()
    }

    @Test
    fun aZmanHeChangesCountsUnderHisPresetAndGoesBackOnceHeSaysSo() =
        onZmanimSettings(app.openAt()) {
            assertFalse(string(Res.string.preset_undo) in texts())
            tap("Alos hashachar")
            // His own first, then the common ones by the clock.
            val shown = listOf("16.1°", "90 minutes", "72 minutes", "72 minutes zmaniyos")
            assertEquals(shown, shown.sortedBy { down(it) }, "${texts()}")
            assertTrue(isChosen("16.1°"))
            assertFalse("26°" in texts())
            tap(string(ZmanimRes.string.zman_all_shitos, "10"))
            tap("26°")
            assertTrue(isChosen("26°"))
            assertTrue(
                texts().any { it.startsWith(string(ZmanimRes.string.zman_yours)) && it.endsWith("Only l’chumra") },
                "${texts()}",
            )
            assertTrue(down("16.1°")!! < down("26°")!!, "no row moves under his finger")

            goBack()
            assertTrue("Gra, 1 changed" in texts(), "${texts()}")
            assertTrue("26° · Only l’chumra · Changed" in texts(), "${texts()}")
            tap("Alos hashachar")
            assertTrue(down("26°")!! < down("16.1°")!!, "his is first once he comes back")
            goBack()
            tap(string(Res.string.preset_undo))
            assertTrue("Alos hashachar · 26°" in texts(), "what goes back is told first: ${texts()}")
            tap(string(DesignRes.string.cancel))
            assertTrue("Gra, 1 changed" in texts())
            tap(string(Res.string.preset_undo))
            tap(string(Res.string.undo))
            assertFalse("Gra, 1 changed" in texts())
            assertFalse(string(Res.string.preset_undo) in texts())
        }

    @Test
    fun anotherPresetAsksBeforeItReplacesWhatHeChanged() {
        val model = app.openAt()
        onZmanimSettings(model) {
            tap("Ateret Torah")
            assertEquals("ateret-torah", model.shitos.preset.authority.key, "with nothing to replace, nothing is asked")
            model.shitos.saveRules(model.shitos.rules.copy(candleLightingMinutes = 40))
            render()
            tap("Ba’al HaTanya")
            assertTrue("Hadlakas neiros · 40 minutes before shkiah" in texts(), "${texts()}")
            tap(string(DesignRes.string.cancel))
            assertTrue(isChosen("Ateret Torah, 1 changed"))
            tap("Ba’al HaTanya")
            tap(string(Res.string.preset_replace_confirm))
        }
        assertEquals("baal-hatanya", model.shitos.preset.authority.key)
        assertEquals(emptyList(), model.shitos.changed())
    }

    @Test
    fun ateretTorahsTzeisIsToldByHisNameAndNotByMinutesThatChangeWithThePlace() {
        val model = app.openAt(by = Authority.ATERET_TORAH).onZmanim()
        onScreen(model) {
            assertTrue("Ateret Torah" in texts(), "${texts()}")
            assertFalse(texts().any { it.startsWith("Ateret Torah after") }, "${texts()}")
        }
    }

    @Test
    fun thePresetsAreUnderTheirGroups() {
        val model = app.openAt().apply { selectTab(LuachTab.SETTINGS) }
        onScreen(model) {
            tap("Gra")
            val headings = MinhagGroup.entries.map { string(it.title) }
            val list = listOf(headings[0], "Gra", headings[1], "Ba’al HaTanya", headings[2], "Ateret Torah")
            assertEquals(list, texts().filter { it in list }.distinct(), "${texts()}")
            tap("Ateret Torah")
        }
        assertEquals(Authority.ATERET_TORAH, model.shitos.preset.authority)
    }

    @Test
    fun aSettingLinksToItsHelp() =
        onScreen(app.openAt().apply { selectTab(LuachTab.SETTINGS) }) {
            tap("Gra")
            scrollPageBy(1000f)
            tap(string(Res.string.chanukah_candles))
            tap(string(Res.string.chanukah_sunset))
            assertTrue(isChosen(string(Res.string.chanukah_sunset)))
            tap(string(Res.string.help_chanukah))
            assertTrue(string(Res.string.help_chanukah_shitos) in texts())
            repeat(3) {
                goBack()
            }
            tap(string(ShellRes.string.section_help))
            tap(string(Res.string.help_rounding))
            assertTrue(string(Res.string.help_rounding_sides) in texts())
        }

    @Test
    fun whatPassedTodayIsOneLineThatOpens() =
        onScreen(app.openAt().onZmanim()) {
            // At 11:20 alos, netz, shema and tefillah are over: 5:46, 7:19, 9:38 and 10:25.
            val passed = string(Res.string.zmanim_passed, "4")
            assertTrue(passed in texts(), "${texts()}")
            assertFalse("Netz hachamah" in texts())
            tap(passed)
            assertTrue("Netz hachamah" in texts())
        }

    /** Last night's chatzos after 12 AM, and tomorrow's first once today's are over. */
    @Test
    fun aRowOpensTheSheetOfItsOwnDay() {
        val night = TestApp("2027-06-10T00:30").openAt().onZmanim()
        onScreen(night) { tapFirst("Chatzos halaylah") }
        assertEquals(LuachZman.MIDNIGHT to LocalDate(2027, 6, 9), night.openZman)
        val late = TestApp("2026-12-28T23:59").openAt().onZmanim()
        onScreen(late) { tap("Alos hashachar") }
        assertEquals(LuachZman.DAWN to LocalDate(2026, 12, 29), late.openZman)
    }

    @Test
    fun theNextZmanSaysHowLongIsLeft() =
        onScreen(app.openAt().onZmanim()) {
            val hours = string(ZmanimRes.string.time_hours, "5")
            val left = string(ZmanimRes.string.time_minutes, "37")
            assertEquals(1, texts().count { it == string(ZmanimRes.string.time_left_in, left) }, "${texts()}")
            assertFalse(texts().any { it.startsWith(hours) }, "the others have their clock times")

            tapOption(Res.string.zmanim_time_left)
            assertTrue(left in texts(), "${texts()}")
            assertTrue(texts().any { it.startsWith(hours) }, "every time is the time left: ${texts()}")
        }

    @Test
    fun anotherDayKeepsItsClockTimesWhileTodaySaysHowLongIsLeft() =
        onScreen(app.openAt().onZmanim()) {
            tapOption(Res.string.zmanim_time_left)
            assertFalse("2:41\u00A0PM" in texts(), "mincha ketanah, both days: ${texts()}")
            swipeToNextPage()
            assertTrue("2:41\u00A0PM" in texts(), "${texts()}")
            assertTrue(string(DesignRes.string.go_to_date) in icons(), "still pulled down")
            assertFalse(string(Res.string.zmanim_time_left) in icons(), "it would do nothing here")
        }

    @Test
    fun tomorrowsZmanimAreASwipeAwayAndNoneHasPassed() =
        onScreen(app.openAt().onZmanim()) {
            val today = string(DesignRes.string.tab_today)
            assertEquals(1, texts().count { it == today }, "the tab's name: the way back is only for another day")
            swipeToNextPage()
            assertOnShow("Tue, Dec 29")
            assertTrue("Alos hashachar" in texts())
            tapFirst(today)
            assertOnShow("Mon, Dec 28")
        }

    @Test
    fun heGoesFromOneSavedCityToAnother() {
        val model = app.openAt(london).apply { pickPlace(brooklyn) }
        onScreen(model) {
            tapOption(Res.string.settings_place)
            assertTrue(string(Res.string.places_saved) in texts())
            tap(london.label!!)
            assertEquals(london, model.locations.place)
            assertFalse(string(Res.string.places_saved) in texts(), "the page closes")

            tapOption(Res.string.settings_place)
            assertFalse(string(Res.string.place_remove, london.label!!) in icons(), "the times are for it")
            tapIcon(string(Res.string.place_remove, brooklyn.label!!))
            tap(string(DesignRes.string.cancel))
            assertTrue(brooklyn.label!! in texts())
            tapIcon(string(Res.string.place_remove, brooklyn.label!!))
            tap(string(DesignRes.string.remove))
            assertFalse(brooklyn.label!! in texts())
        }
        assertEquals(listOf(london), model.savedPlaces())
    }

    @Test
    fun theFirstRunFindsHimOnceHeAllowsIt() {
        app.phone.canChooseLanguage = false
        val model = app.open()
        app.phone.onRequest = {
            app.phone.locationAllowed = true
            model.locations.foundPlace(brooklyn)
        }
        onScreen(model) {
            tap(string(ZmanimRes.string.location_allow))
            assertTrue("Shkiah" in texts(), "${texts()}")
        }
        assertEquals(true, model.locations.followsPhone)
        assertEquals(emptyList(), model.savedPlaces())
    }

    @Test
    fun withLocationTurnedOffHeIsAskedWhereHeIs() {
        app.phone.locationAllowed = true
        val model = app.openAt().apply { followPhone(london) }
        app.phone.locationAllowed = false
        model.returnToApp()
        onScreen(model) {
            assertTrue(string(ZmanimRes.string.where_title) in texts())
            tap(brooklyn.label!!)
            assertOnToday()
        }
        assertEquals(brooklyn, model.locations.place)
    }

    @Test
    fun onAnotherClockHeIsAskedWhereHeIsAndNotDuringTheFirstRun() {
        app.phone.timeZone = london.timeZone
        onScreen(app.open()) { assertFalse(string(ZmanimRes.string.travel_title) in texts()) }
        val model = app.openAt()
        // The first city he picked answered it.
        onScreen(model) { assertFalse(string(ZmanimRes.string.travel_title) in texts()) }
        app.phone.timeZone = jerusalem.timeZone
        onScreen(model) {
            assertTrue(string(ZmanimRes.string.travel_title) in texts())
            tap(string(ZmanimRes.string.travel_update))
            assertTrue(string(Res.string.places_saved) in texts())
        }
    }

    @Test
    fun afterAnUpdateWhatIsNewComesUpOnce() {
        val running = app.phone.appVersion
        app.phone.appVersion = "0.1.0"
        app.openAt()
        app.phone.appVersion = running
        val title = string(ShellRes.string.whats_new_in, running)
        val model = app.open()
        onScreen(model) {
            assertTrue(title in texts(), "${texts()}")
            model.sawWhatsNew()
            render()
            assertFalse(title in texts())
        }
        onScreen(app.open()) { assertFalse(title in texts()) }
    }

    @Test
    fun hisTimesFollowThePhoneOnceHePicksWhereHeIs() {
        app.phone.locationAllowed = true
        val model = app.openAt(jerusalem)
        app.phone.onRequest = { model.locations.foundPlace(brooklyn) }
        val current = string(ZmanimRes.string.place_use_current)
        onScreen(model) {
            tapOption(Res.string.settings_place)
            assertTrue(isChosen(jerusalem.label!!))
            assertFalse(isChosen(current))
            tap(current)
            assertEquals(brooklyn, model.locations.place)
            tapOption(Res.string.settings_place)
            assertTrue(isChosen(current))
            assertFalse(isChosen(jerusalem.label!!))
        }
        assertEquals(listOf(jerusalem), model.savedPlaces(), "where he is now is not a city he saved")
    }

    @Test
    fun leftOnTomorrowItOpensTheNextMorningOnToday() {
        val model = app.openAt().onZmanim()
        onScreen(model) {
            swipeToNextPage()
            assertOnShow("Tue, Dec 29")
            model.leaveApp()
            render()
            app.clock.advance(1.days)
            model.returnToApp()
            render()
            assertOnShow("Tue, Dec 29")
        }
    }

    @Test
    fun theIconsAreOutOfTheWayUntilThePageIsPulledDown() =
        onScreen(app.openAt().onZmanim()) {
            val timeLeft = string(Res.string.zmanim_time_left)
            assertFalse(timeLeft in icons())
            tapIcon(string(ZmanimRes.string.zmanim_options))
            assertTrue(timeLeft in icons())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theZmanimTabShowsOnceThatItsIconsPullDown() {
        val model = app.openAt().onZmanim()
        val waits = UnconfinedTestDispatcher()
        val timeLeft = string(Res.string.zmanim_time_left)
        onScreen(model, waits) {
            waits.advance(1.seconds)
            render()
            assertTrue(timeLeft in icons())
            // Its own spring runs on the frames, so the second wait starts once it is open.
            waits.advance(2.seconds)
            render()
            assertFalse(timeLeft in icons())
        }
        assertNull(model.hint(LuachSetting.ZMANIM_STRIP_HINTED))
        assertNotNull(model.hint(LuachSetting.CALENDAR_STRIP_HINTED), "the calendar's is its own")
    }

    @Test
    fun aDatePickedInThePullDownShowsItsZmanim() =
        onScreen(app.openAt().onZmanim()) {
            tapOption(DesignRes.string.go_to_date)
            tap("Thursday, December 31, 2026")
            tap(string(DesignRes.string.ok))
            assertOnShow("Thu, Dec 31")
        }

    private fun AppScene.assertOnToday() = assertTrue(string(Res.string.today_options) in icons())

    private fun LuachModel.onZmanim() = apply { selectTab(LuachTab.ZMANIM) }

    private fun AppScene.tapOption(name: StringResource) =
        tapInPullDown(string(ZmanimRes.string.zmanim_options), string(name))

    /** The page headed [date] is the one on screen, not one the pager keeps beside it. */
    private fun AppScene.assertOnShow(date: String) = assertTrue(across(date)!! in 0f..100f, "${across(date)}")

    @Test
    fun aTimeThatIsNotOnTheDaysOwnDateSaysWhichItIsOn() {
        onScreen(TestApp("2027-06-21T10:00").openAt(fairbanks).onZmanim()) {
            val dated = texts().count { it == "Tue, Jun 22" }
            assertEquals(3, dated, "shkiah, chatzos halaylah and tzeis: ${texts()}")
        }
    }

    @Test
    fun theFirstRunShowsWhenShabbosEnds() =
        onScreen(TestApp("2026-12-26T21:00").open().apply { pickPlace(brooklyn) }) {
            tap(string(DesignRes.string.setup_continue))
            assertTrue("Havdalah" in texts(), "${texts()}")
        }

    @Test
    fun aDayTappedInTheMonthShowsItsZmanim() =
        onScreen(app.openAt()) {
            tap(string(Res.string.tab_luach))
            tap("25")
            assertTrue("Hadlakas neiros" in texts(), "25 December 2026 is a Friday: ${texts()}")
        }

    @Test
    fun theSiddurIsStillToCome() =
        onScreen(app.openAt()) {
            tap(string(Res.string.tab_siddur))
            assertTrue(string(Res.string.siddur_soon) in texts())
            tap(string(ZmanimRes.string.tab_zmanim))
            assertTrue("Shkiah" in texts())
        }

    @Test
    fun whereItIsNotDarkAllNightTheDaySaysSo() {
        val line = { zman: String -> string(Res.string.sun_never_dark, zman) }
        onScreen(TestApp("2027-06-21T10:00").openAt(helsinki)) {
            assertTrue(line("Tzeis hakochavim") in texts(), "${texts()}")
        }
        // By 72 minutes tzeis has a time, and only the end of Shabbos is not reached.
        for ((now, said) in listOf("2027-06-21T10:00" to false, "2027-06-19T10:00" to true)) {
            val model = TestApp(now).openAt(helsinki)
            model.goBy("72-minutes")
            onScreen(model) {
                assertFalse(line("Tzeis hakochavim") in texts(), "$now ${texts()}")
                assertEquals(said, line("Havdalah") in texts(), "$now ${texts()}")
            }
        }
    }

    /** [model]'s page of the zman with zmanim table [key]. */
    private fun onPageOf(
        key: String,
        model: LuachModel,
        act: AppScene.() -> Unit,
    ) = onScreen(model.apply { pages.push(LuachPage.OfZman(key)) }, act = act)

    @Test
    fun aZmansPageSaysWhyItHasNoTimeToday() {
        onPageOf(ZmanimTable.key(LuachZman.LATEST_EATING_CHAMETZ), app.openAt()) {
            assertTrue(string(ZmanimRes.string.zman_latest_eating_chametz_about) in texts(), "${texts()}")
            assertFalse(
                texts().any { string(ZmanimRes.string.sun_no_time) in it },
                "it is only not Erev Pesach: ${texts()}",
            )
        }
        onPageOf(ZmanimTable.key(LuachZman.DAWN), TestApp("2027-06-21T10:00").openAt(london)) {
            assertTrue(texts().any { string(ZmanimRes.string.sun_no_time) in it }, "${texts()}")
        }
    }

    @Test
    fun theTzeisPageSaysWhenShabbosEndsAndWhatTheLibraryWarnsOf() =
        onPageOf(CalendarTime.NIGHTFALL.key, app.openAt()) {
            assertTrue(string(Res.string.tzeis_shabbos, "8.5°") in texts(), "${texts()}")
            assertTrue(texts().any { it.endsWith("Only for around New York") }, "${texts()}")
            tap(string(ZmanimRes.string.zman_all_shitos, "24"))
            assertEquals(4, texts().count { it.endsWith("Not without asking a rav") }, "${texts()}")
        }

    @Test
    fun theLibrarysWarningIsAlsoOnTheDaysListAndInSettings() {
        val model = app.openAt().onZmanim()
        model.goBy("120-minutes")
        onScreen(model) { assertTrue("120 minutes after shkiah · Only l’chumra" in texts(), "${texts()}") }
        model.pages.push(LuachPage.Card.ZMANIM)
        onScreen(model) { assertTrue("120 minutes · Only l’chumra · Changed" in texts(), "${texts()}") }
    }

    @Test
    fun aboutSaysWhoseSchedulesTheLearningGoesBy() {
        val model = app.openAt()
        model.pages.push(LuachPage.Card.ABOUT)
        onScreen(model) { assertTrue(string(Res.string.about_learning) in texts(), "${texts()}") }
    }

    /** Read once a process, off the screen's thread; from there on a page reads a height from it by itself. */
    private fun readTheCityList() = runBlocking { BundledPlaces.service() }

    @Test
    fun inATownOnAMountainHePicksWhetherNetzAndShkiahGoByItsHeight() {
        readTheCityList()
        val model = app.openAt(tzfat)
        model.pages.push(LuachPage.Card.ZMANIM)
        val bySea = string(ZmanimRes.string.zmanim_sea_level)
        val byHeight = string(ZmanimRes.string.zmanim_from_height, "779")
        onScreen(model) {
            assertTrue(isChosen(bySea), "${texts()}")
            scrollToFoot()
            tap(byHeight)
            assertTrue(isChosen(byHeight))
        }
        val shown = onScreen(model) { texts() }
        assertTrue("18 minutes before shkiah · At sea level" in shown, "$shown")
        val times = shown.filter { "Shkiah: " in it }
        assertEquals(2, times.toSet().size, "each choice has its own times: $times")
        assertTrue(app.open().shitos.byHeight)
        model.pickPlace(brooklyn)
        onScreen(model) { assertFalse(bySea in texts(), "there is nothing to pick there: ${texts()}") }
    }

    @Test
    fun whileHeGoesByTheHeightTheNextTownsIsReadAsHeComesThere() {
        readTheCityList()
        val model = app.openAt(tzfat).apply { shitos.byHeight = true }
        onScreen(model) {
            assertNotNull(model.shitos.clock.heightOf(tzfat))
            model.pickPlace(jerusalem)
            render()
            assertNotNull(model.shitos.clock.heightOf(jerusalem))
        }
    }

    @Test
    fun byHeightATimeSomeMinutesFromShkiahSaysThatItIsBySeaLevel() {
        val model = TestApp("2026-12-11T08:00").openAt(tzfat).apply { goBy("120-minutes") }

        fun lines() = onScreen(model.onZmanim()) { texts().filter { "before shkiah" in it || "after shkiah" in it } }
        val level = lines()
        assertTrue(level.any { "before" in it } && level.any { "after" in it }, "$level")
        assertTrue(level.none { "sea level" in it }, "$level")
        model.goByHeightOf(tzfat)
        val high = lines()
        assertEquals(level.map { it.replace("shkiah", "shkiah · At sea level") }, high)
        model.openZman = Zman.SUNSET to LocalDate(2026, 12, 11)
        val seen = string(ZmanimRes.string.zmanim_from_height, "779")
        onScreen(model) { assertEquals(2, texts().count { it == seen }, "shkiah and its sheet: ${texts()}") }
    }

    @Test
    fun aScreenReaderCanGoFromOneQuestionOfTheHelpToTheNext() {
        for (topic in HelpTopic.entries) {
            assertEquals(topic.answers.map { string(it.first) }, headingsDrawn { HelpPage(topic) })
        }
    }

    /** By the names the list calls them. */
    @Test
    fun theHelpOnRoundingHasEveryZmanOnItsSide() {
        val moment = brooklyn.at("2026-12-28T12:00") + 1.seconds
        val later =
            Zman.entries.associate { it.title to (it.rounded(moment) > moment) } +
                LuachZman.entries.associate { it.title to (it.rounded(moment) > moment) } +
                (Res.string.chanukah_candles to true)
        inEveryLanguage { language, _ ->
            val (earlierHalf, laterHalf) = string(Res.string.help_rounding_sides).lowercase().split("\n\n")
            later.forEach { (zman, isLater) ->
                val name = textsDrawn { OwnZmanNames { Text(zmanName(zman)) } }.single().lowercase()
                assertEquals(
                    listOf(!isLater, isLater),
                    listOf(name in earlierHalf, name in laterHalf),
                    "$language $name",
                )
            }
        }
    }
}
