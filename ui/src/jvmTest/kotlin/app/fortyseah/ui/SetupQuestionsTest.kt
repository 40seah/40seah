package app.fortyseah.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.model.Progress
import app.fortyseah.design.res.back
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.skip
import app.fortyseah.design.text.timeText
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.pageScroll
import app.fortyseah.screenkit.scrollToFoot
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.shell.res.offer_dismiss
import app.fortyseah.shell.res.setup_done
import app.fortyseah.shell.res.tour_show
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.boston
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.testing.add
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.freshDriver
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.restoreFrom
import app.fortyseah.testing.sampleSighting
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.minhag_switch_confirm
import app.fortyseah.ui.res.offer_reminders_title
import app.fortyseah.ui.res.preset_chabad
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.times_approximate
import app.fortyseah.ui.res.tour_today_title
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.tour.TourPage
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.ui.model.keyRows
import app.fortyseah.zmanim.ui.place.Location
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.res.change_location
import app.fortyseah.zmanim.ui.res.moved_title
import app.fortyseah.zmanim.ui.res.place_current
import app.fortyseah.zmanim.ui.res.place_search_hint
import app.fortyseah.zmanim.ui.text.title
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The one list of questions, asked in setup and once after an update. The entries are synthetic. */
class SetupQuestionsTest {
    private val now = Instant.parse("2026-12-24T17:00:00Z")
    private val clock = TestClock(now)
    private val store = freshStore(clock)
    private val phone = ReminderPhone()

    /** The app opened on this phone, which comes after the model as on real ones: again, when the store has a run. */
    private fun opened(phone: Platform = this.phone) = AppModel(store, clock = clock).also { it.platform = phone }

    /** The phone as 0.1.3 left it: set up in Brooklyn, its What's new seen, and never asked about reminders. */
    private fun fromBefore() =
        store.settings.run {
            put(PhoneValue.SETUP_DONE, JsonPrimitive(true))
            put(PhoneValue.WHATS_NEW_SEEN, JsonPrimitive("0.1.3"))
            putPlace(LocationSource.CHOSEN.setting, brooklyn)
        }

    @Test
    fun aNewPhoneIsAskedAboutRemindersLastAndNeverAgain() {
        phone.notificationsAllowed = false
        val model = onWhere().apply { locations.chooseDefaultPlace(brooklyn) }
        model.nextStep()
        assertEquals(
            listOf(SetupStep.WELCOME, SetupStep.MINHAG, SetupStep.WHERE, SetupStep.REMINDERS),
            model.setup.stack,
        )
        model.nextStep()
        assertNull(model.setup.current)
        assertAsksNothing()
    }

    @Test
    fun anIphoneSetUpBeforeThereWasAChoiceOfIconsIsNotAskedForOne() {
        phone.homeIcon = HomeIcon.LETTERS
        phone.pausesWhenUnused = null
        fromBefore()
        val model = opened()
        model.setup.sawWhatsNew()
        model.setup.askNew()
        assertNull(model.setup.current)
    }

    @Test
    fun aFirstRunStoppedWhileItsEndIsSavedIsAskedAgain() {
        val model = onWhere().apply { locations.chooseDefaultPlace(brooklyn) }
        model.nextStep()
        // The version is the last thing saved.
        model.platform =
            object : Platform {
                override val appVersion: String get() = error("Stopped")
            }
        assertFailsWith<IllegalStateException> { model.nextStep() }
        val again = opened()
        again.setup.askNew()
        assertEquals(SetupStep.WELCOME, again.setup.current)
    }

    /** The app opened once more asks nothing. */
    private fun assertAsksNothing() {
        val again = opened()
        again.setup.askNew()
        assertNull(again.setup.current)
    }

    /** A new phone's app that has the tour, on the page after the last question. */
    private fun onFinish(): AppModel {
        phone.memoryDriver = ::freshDriver
        return onWhere().apply {
            locations.chooseDefaultPlace(brooklyn)
            repeat(2) { nextStep() }
        }
    }

    @Test
    fun aNewPhoneIsOfferedTheTourLast() {
        val model = onFinish()
        assertEquals(listOf(SetupStep.FINISH), model.setup.stack, "with nothing to go back to")
        assertNull(model.setup.stepBack())
        assertNotNull(model.setup.stepBack(SetupStep.REMINDERS), "as Reminders slides away")
        assertEquals(Progress(3, 3), model.setup.progress(SetupStep.REMINDERS), "as Reminders slides away")
    }

    @Test
    fun notNowOpensTodayAndNeverAsksAgain() {
        val model = onFinish()
        drawingApp(model) {
            render()
            tap(string(ShellRes.string.offer_dismiss))
            assertNull(model.setup.current)
            assertTrue(string(Res.string.status_permitted) in texts(), "${texts()}")
        }
        assertAsksNothing()
    }

    @Test
    fun showMeAroundOpensTheTourAndSkipClosesItForGood() {
        val model = onFinish()
        drawingApp(model) {
            render()
            tap(string(ShellRes.string.tour_show))
            assertEquals(listOf(SetupStep.TOUR), model.setup.stack)
            assertTrue(string(Res.string.tour_today_title) in texts(), "${texts()}")
            tap(string(DesignRes.string.skip))
            assertNull(model.setup.current)
        }
        assertEquals(Offer.PAST_PERIODS, model.offer(), "a first run still offers past periods")
        assertAsksNothing()
    }

    /** The one page of the tour on screen, by its title. */
    private fun AppScene.tourPage(): TourPage = TourPage.entries.single { string(it.title) in texts() }

    /** The phone keeps one number, so a step after another cannot have a lower one. */
    @Test
    fun theNumbersOfTheStepsNeverGoDown() = SetupStep.entries.map { it.number }.let { assertEquals(it.sorted(), it) }

    @Test
    fun aDoubleTapPassesNoPageOfTheTourBy() {
        val model = onFinish()
        drawingApp(model) {
            render()
            doubleTap(string(ShellRes.string.tour_show))
            TourPage.entries.dropLast(1).forEach { page ->
                assertEquals(page, tourPage())
                doubleTap(string(DesignRes.string.setup_continue))
            }
            assertEquals(TourPage.entries.last(), tourPage())
            assertEquals(SetupStep.TOUR, model.setup.current)
            doubleTap(string(ShellRes.string.setup_done))
            assertNull(model.setup.current)
        }
    }

    @Test
    fun theLockKeepsHerPlaceInTheTour() {
        val model = onFinish()
        drawingApp(model) {
            render()
            tap(string(ShellRes.string.tour_show))
            tap(string(DesignRes.string.setup_continue))
            val page = tourPage()
            model.lockAfterAway(clock)
            render()
            model.unlock()
            render()
            assertEquals(page, tourPage())
        }
    }

    @Test
    fun leavingTheAppOnTheLastPageDoesNotAskSetupAgain() {
        onFinish()
        val again = opened()
        assertNull(again.setup.current)
        assertNull(again.setup.whatsNew(), "nothing is new on a new phone")
        again.setup.askNew()
        assertEquals(listOf(SetupStep.TOUR), again.setup.stack)
    }

    @Test
    fun aPhoneSetUpBeforeGetsTheTourOnceAfterWhatsNew() {
        phone.memoryDriver = ::freshDriver
        for (remindersDue in listOf(true, false)) {
            fromBefore()
            store.settings.remove(PhoneValue.ASKED)
            phone.pausesWhenUnused = remindersDue
            val model = opened()
            model.setup.askNew()
            assertNull(model.setup.current, "What's new comes first")
            model.setup.sawWhatsNew()
            model.setup.askNew()
            if (remindersDue) {
                assertEquals(SetupStep.REMINDERS, model.setup.current)
                model.nextStep()
            }
            assertEquals(listOf(SetupStep.TOUR), model.setup.stack)
            drawingApp(model) {
                render()
                assertFalse(pressBack(), "Back on its first page closes it")
                assertNull(model.setup.current)
            }
            assertNull(model.offer(), "only a first run offers past periods")
            assertAsksNothing()
        }
    }

    @Test
    fun aTourCutShortComesAgainAlone() {
        phone.memoryDriver = ::freshDriver
        fromBefore()
        opened().apply {
            setup.sawWhatsNew()
            setup.askNew()
            nextStep()
            assertEquals(SetupStep.TOUR, setup.current)
        }
        val again = opened()
        again.setup.askNew()
        assertEquals(SetupStep.TOUR, again.setup.current, "without the question she has answered")
    }

    @Test
    fun theBarHasAPartForEachQuestionAndNoneForWelcomeOrTheTour() {
        fun bars(language: Boolean): List<Progress?> {
            phone.canChooseLanguage = language
            val steps = SetupStep.entries.filter { it.over == null } - setOf(SetupStep.CODE, SetupStep.ICON)
            return steps.map(opened().setup::progress)
        }
        phone.memoryDriver = ::freshDriver
        val afterThem = listOf(null, null)
        assertEquals(listOf(null) + (1..4).map { Progress(it, 4) } + afterThem, bars(language = true))
        assertEquals(listOf(null, null) + (1..3).map { Progress(it, 3) } + afterThem, bars(language = false))
    }

    /** A new phone's app on the minhag question, while [act] works it. */
    private fun onMinhag(act: AppScene.(AppModel) -> Unit) {
        val model = opened()
        model.nextStep()
        drawingApp(model) {
            render()
            assertEquals(SetupStep.MINHAG, model.setup.current)
            act(model)
        }
    }

    @Test
    fun skippingTheMinhagKeepsGeneralAshkenazi() =
        onMinhag { model ->
            tap(string(DesignRes.string.skip))
            assertEquals(PresetId.GENERAL_ASHKENAZI, model.settings.halachic().preset)
            assertEquals(SetupStep.WHERE, model.setup.current)
        }

    /** Restores a backup in which she had picked Chabad, the day before, on a phone with an entry of its own. */
    private fun restoreAnOlderPick() {
        store.add(sampleSighting())
        store.restoreFrom(
            freshStore(TestClock(now - 1.days)).apply { settings.saveHalachic(Presets.of(PresetId.CHABAD)) },
        )
    }

    @Test
    fun tappingTheMinhagMarkedMakesItHerPick() =
        onMinhag { model ->
            pickMinhag(PresetId.GENERAL_ASHKENAZI)
            tap(string(DesignRes.string.skip))
            restoreAnOlderPick()
            assertEquals(PresetId.NEW_PHONE, model.settings.halachic().preset)
        }

    @Test
    fun goingOnWithTheMinhagMarkedMakesItHerPick() =
        onMinhag { model ->
            tap(string(DesignRes.string.setup_continue))
            restoreAnOlderPick()
            assertEquals(PresetId.NEW_PHONE, model.settings.halachic().preset)
        }

    @Test
    fun skippingTheMinhagLeavesItToAnOlderPick() =
        onMinhag { model ->
            tap(string(DesignRes.string.skip))
            restoreAnOlderPick()
            assertEquals(PresetId.CHABAD, model.settings.halachic().preset)
        }

    @Test
    fun anUpdatedPhoneThatNeverPickedAMinhagStaysOnChassidish() {
        fromBefore()
        assertEquals(PresetId.CHASSIDISH, opened().settings.halachic().preset)
        // Set up from a backup: it has entries, and was never asked anything here.
        val restored = freshStore(clock).apply { add(sampleSighting()) }
        assertEquals(PresetId.CHASSIDISH, AppModel(restored, clock = clock).settings.halachic().preset)
    }

    @Test
    fun skipLeavesTheMinhagSheMarked() =
        onMinhag { model ->
            pickMinhag(PresetId.CHABAD)
            tap(string(DesignRes.string.skip))
            assertEquals(PresetId.CHABAD, model.settings.halachic().preset)
            assertEquals(SetupStep.WHERE, model.setup.current)
        }

    @Test
    fun aMinhagPickedInSetupIsTheOneSettingsMarks() {
        onMinhag { pickMinhag(PresetId.CHABAD) }
        val marked =
            nodesDrawn(content = { SettingCard(Card.Minhagim(MinhagGroup.CHASSIDISH), opened(), phone) }) { node ->
                if (node.config.getOrNull(SemanticsProperties.Selected) == true) {
                    node.children.flatMap(::textsOf)
                } else {
                    emptyList()
                }
            }
        assertEquals(listOf(string(Res.string.preset_chabad)), marked)
    }

    @Test
    fun setupGoesBackToItsQuestionAfterAPick() =
        onMinhag { model ->
            tap(string(MinhagGroup.SEPHARDI.title))
            assertEquals(SetupStep.MINHAG_GROUP, model.setup.current)
            assertFalse(pressBack())
            render()
            assertEquals(SetupStep.MINHAG, model.setup.current)
            assertEquals(PresetId.GENERAL_ASHKENAZI, model.settings.halachic().preset)
            pickMinhag(PresetId.OVADIA_YOSEF)
            assertEquals(SetupStep.MINHAG, model.setup.current)
            assertTrue(string(presetTitle(PresetId.OVADIA_YOSEF)) in texts(), "on its group's row: ${texts()}")
            assertEquals(PresetId.OVADIA_YOSEF, model.settings.halachic().preset)
            tap(string(DesignRes.string.setup_continue))
            assertEquals(SetupStep.WHERE, model.setup.current)
        }

    @Test
    fun setupPicksEveryMinhagWithNoQuestionAsked() =
        onMinhag { model ->
            PresetId.bases.forEach { preset ->
                pickMinhag(preset)
                assertEquals(SetupStep.MINHAG, model.setup.current, "$preset")
                assertEquals(preset, model.settings.halachic().preset)
                assertFalse(string(Res.string.minhag_switch_confirm) in texts(), "$preset")
            }
        }

    @Test
    fun customIsPickedInSetupAndSetupGoesOn() =
        onMinhag { model ->
            val pages = model.pages.stack.toList()
            scrollToFoot()
            tap(string(presetTitle(PresetId.CUSTOM)))
            assertEquals(Presets.custom(PresetId.GENERAL_ASHKENAZI), model.settings.halachic())
            assertEquals(pages, model.pages.stack.toList())
            assertFalse(string(Res.string.settings_custom) in texts(), "its rules are set in Settings")
            tap(string(DesignRes.string.setup_continue))
            assertEquals(SetupStep.WHERE, model.setup.current)
        }

    @Test
    fun aDoubleTapDoesNotPassTheMinhagBy() {
        phone.canChooseLanguage = true
        val model = opened()
        model.nextStep()
        drawingApp(model) {
            render()
            assertEquals(SetupStep.LANGUAGE, model.setup.current)
            doubleTap(string(DesignRes.string.setup_continue))
            assertEquals(SetupStep.MINHAG, model.setup.current)
        }
    }

    @Test
    fun aDoubleTapOnBackGoesBackOnePage() {
        phone.canChooseLanguage = true
        val model = opened()
        repeat(2) { model.nextStep() }
        whileComposed(content = { FirstRun(SetupStep.MINHAG, model, phone, now) }) { scene ->
            fun back(time: Long) = scene.settle(scene.tapOn(scene.nodeNamed(string(DesignRes.string.back)), time))
            // The second tap, on the page that the first brought.
            val time = back(scene.settle(0L, frames = 6))
            assertEquals(SetupStep.MINHAG, model.setup.current)
            back(time)
            assertEquals(SetupStep.LANGUAGE, model.setup.current)
        }
    }

    @Test
    fun aPageOnItsWayOutKeepsItsBackAndDoesNothing() {
        phone.canChooseLanguage = true
        val model = opened()
        val steps = listOf(SetupStep.WELCOME, SetupStep.LANGUAGE, SetupStep.MINHAG)
        for ((leaving, coming) in steps.zipWithNext() + steps.zipWithNext { a, b -> b to a }.reversed()) {
            whileComposed(content = { FirstRun(leaving, model, phone, now) }) { scene ->
                fun canGoBack() = string(DesignRes.string.back) in scene.heard()
                var time = scene.settle(0L)
                val had = canGoBack()
                assertEquals(leaving != SetupStep.WELCOME, had, "$leaving")
                if (coming > leaving) model.nextStep() else model.setup.stepBack()!!()
                time = scene.settle(time)
                assertEquals(had, canGoBack(), "$leaving on its way to $coming")
                if (had) time = scene.tapOn(scene.nodeNamed(string(DesignRes.string.back)), time)
                val first = leaving == SetupStep.WELCOME
                val proceed = if (first) Res.string.welcome_start else DesignRes.string.setup_continue
                scene.settle(scene.tapText(string(proceed), time))
                assertEquals(coming, model.setup.current, "$leaving tapped on its way out")
            }
        }
    }

    @Test
    fun backFromTheCityReturnsToTheMinhag() =
        onMinhag { model ->
            tap(string(DesignRes.string.setup_continue))
            assertEquals(SetupStep.WHERE, model.setup.current)
            assertFalse(pressBack())
            assertEquals(SetupStep.MINHAG, model.setup.current)
        }

    /** The sunrise, sunset and nightfall of today in [model]'s place, as the day card has them, by that place's clock. */
    private fun timesIn(model: AppModel): List<String> {
        val day = model.calendar.day(model.calendar.today()!!.date)!!
        return textsDrawn {
            day.zmanim.keyRows().forEach { Text(timeText(it.at!!, day.place.timeZone)) }
        }
    }

    /** What the city page says once [model] knows its place: a greeting and today's times there. */
    private fun cityPage(model: AppModel) = textsDrawn { FirstRun(SetupStep.WHERE, model, model.platform, now) }

    private val searchHint by lazy { string(ZmanimRes.string.place_search_hint) }

    @Test
    fun theCityPageShowsTodaysTimesThere() {
        for (place in listOf(brooklyn, jerusalem)) {
            val model = opened(LocationPhone()).apply { locations.chooseDefaultPlace(place) }
            val page = cityPage(model)
            assertTrue(string(ZmanimRes.string.moved_title, place.label!!) in page, "$page")
            assertTrue(page.containsAll(timesIn(model)), "${timesIn(model)} in $page")
            assertFalse(searchHint in page)
        }
    }

    @Test
    fun theCityPagesNightfallFollowsTheRules() {
        val model = opened(LocationPhone()).apply { locations.chooseDefaultPlace(brooklyn) }
        val before = timesIn(model).last()
        model.settings.setCalendarTimes(degreesClock.rules)
        val after = timesIn(model).last()
        assertNotEquals(before, after)
        val page = cityPage(model)
        assertTrue(after in page && before !in page, "$page")
    }

    @Test
    fun farNorthTheCityPageSaysTheTimesAreApproximate() {
        val approximate = string(Res.string.times_approximate)
        assertTrue(approximate in cityPage(opened(LocationPhone()).apply { locations.chooseDefaultPlace(tromso) }))
        assertFalse(approximate in cityPage(opened(LocationPhone()).apply { locations.chooseDefaultPlace(brooklyn) }))
    }

    /** Setup's city page in Brooklyn, once she asked for another city; [act] works the app and closes the search. */
    private fun changingCity(act: AppScene.(AppModel) -> Unit) =
        onMinhag { model ->
            tap(string(DesignRes.string.setup_continue))
            model.locations.chooseDefaultPlace(brooklyn)
            render()
            tap(string(ZmanimRes.string.change_location))
            assertTrue(searchHint in texts())
            assertEquals(Progress(2, 3), model.setup.progress(model.setup.current!!))
            act(model)
            render()
            assertEquals(SetupStep.WHERE, model.setup.current)
            assertFalse(searchHint in texts(), "${texts()}")
            assertTrue(string(ZmanimRes.string.moved_title, model.calendar.place()!!.label!!) in texts())
            assertTrue(texts().containsAll(timesIn(model)))
        }

    @Test
    fun backFromTheSearchReturnsToTheCityKept() =
        changingCity { model ->
            tap(string(DesignRes.string.setup_continue))
            assertEquals(SetupStep.ANOTHER_CITY, model.setup.current, "Continue waits for a city")
            assertFalse(pressBack())
            assertEquals(brooklyn, model.calendar.place())
        }

    @Test
    fun aPlaceThePhoneFindsWhileSheChoosesIsTaken() =
        changingCity { model ->
            model.locations.foundPlace(boston)
            render()
            assertFalse(pressBack())
            assertEquals(Location(boston, LocationSource.PHONE), model.locations.location)
        }

    /** Has setup offer [place] with no search, from an entry made there, on a phone still new. */
    private fun offer(place: Place) {
        store.entries.add(EntryType.SIGHTING, now, place)
        // An entry alone would be a phone already set up.
        store.settings.put(PhoneValue.ASKED, JsonPrimitive(0))
    }

    /** A new phone's app on "Where are you?", past Welcome and the minhag. */
    private fun onWhere(phone: Platform = this.phone) = opened(phone).apply { repeat(2) { nextStep() } }

    @Test
    fun aDoubleTapOnACityDoesNotOpenTheSearchAgain() {
        offer(boston)
        val model = onWhere(LocationPhone())
        whileComposed(content = { FirstRun(SetupStep.WHERE, model, model.platform, now) }) { scene ->
            var time = scene.tapOn(scene.nodeShowing(boston.label!!), scene.settle(0L))
            time = scene.settle(time, frames = 6)
            time = scene.tapText(string(ZmanimRes.string.change_location), time)
            assertEquals(SetupStep.WHERE, model.setup.current)
            scene.tapText(string(ZmanimRes.string.change_location), scene.settle(time))
            assertEquals(SetupStep.ANOTHER_CITY, model.setup.current, "a tap of its own opens it")
        }
    }

    @Test
    fun aSearchOnItsWayOutKeepsTheCityShown() {
        offer(boston)
        val model = onWhere(LocationPhone()).apply { locations.chooseDefaultPlace(brooklyn) }
        model.setup.changeCity()
        whileComposed(content = { FirstRun(SetupStep.ANOTHER_CITY, model, model.platform, now) }) { scene ->
            val time = scene.settle(0L)
            model.setup.stepBack()!!()
            scene.settle(scene.tapText(boston.label!!, scene.settle(time)))
            assertEquals(brooklyn, model.calendar.place())
        }
    }

    @Test
    fun aPlaceWithNoNameIsCalledOneThingOnItsPage() {
        val nameless = brooklyn.copy(label = null)
        val page = cityPage(opened(LocationPhone()).apply { locations.chooseDefaultPlace(nameless) })
        val name = string(ZmanimRes.string.place_current)
        assertTrue(name in page, "$page")
        assertFalse(page.any { "40." in it }, "$page")
    }

    @Test
    fun theAnswerStartsAtItsTop() {
        offer(boston)
        val model = onWhere(LocationPhone())
        val where = @Composable { FirstRun(SetupStep.WHERE, model, model.platform, now) }
        whileInWindow(TestWindow.TINY, fontScale = 2f, content = where) { scene ->
            var time = scene.settle(0L)
            scene.scrollToFoot()
            time = scene.settle(time)
            assertTrue(scene.pageScroll() > 0f)
            scene.settle(scene.tapText(boston.label!!, time))
            assertTrue(string(ZmanimRes.string.moved_title, boston.label!!) in scene.texts())
            assertEquals(0f, scene.pageScroll())
        }
    }

    @Test
    fun theTimesMoveOnWithTheDay() {
        val model = opened(LocationPhone()).apply { locations.chooseDefaultPlace(brooklyn) }
        var at by mutableStateOf(now)
        whileComposed(content = { FirstRun(SetupStep.WHERE, model, model.platform, at) }) { scene ->
            val time = scene.settle(0L)
            val before = scene.texts()
            at = now + 14.days
            scene.settle(time)
            assertNotEquals(before, scene.texts())
        }
    }

    @Test
    fun theSearchKeepsItsBackAndBarOnItsWayOut() {
        val model = onWhere().apply { locations.chooseDefaultPlace(brooklyn) }
        model.setup.changeCity()
        val bar = model.setup.progress(SetupStep.ANOTHER_CITY)
        model.setup.stepBack()!!()
        assertEquals(SetupStep.WHERE, model.setup.current)
        assertEquals(bar, model.setup.progress(SetupStep.ANOTHER_CITY))
        assertNotNull(model.setup.stepBack(SetupStep.ANOTHER_CITY))()
        assertEquals(SetupStep.WHERE, model.setup.current)
    }

    @Test
    fun aCityPickedInTheSearchClosesIt() {
        for (place in listOf(boston, brooklyn)) {
            offer(place)
            changingCity { model ->
                tap(place.label!!)
                assertEquals(Location(place, LocationSource.CHOSEN), model.locations.location)
            }
        }
    }

    @Test
    fun theCityFieldIsInViewAboveTheKeyboard() {
        val model = opened(LocationPhone())
        val field =
            whileInWindow(
                TestWindow.TYPING,
                content = { FirstRun(SetupStep.WHERE, model, model.platform, now) },
            ) { it.nodeShowing(searchHint).boundsInRoot }
        val keyboard = TestWindow.TYPING.run { height - insets.keyboard.value }
        assertTrue(!field.isEmpty && field.bottom <= keyboard, "$field above $keyboard")
    }

    @Test
    fun aQuestionAskedAloneHasNoBar() {
        fromBefore()
        val model = opened()
        model.setup.sawWhatsNew()
        model.setup.askNew()
        assertEquals(SetupStep.REMINDERS, model.setup.current)
        assertNull(model.setup.progress(SetupStep.REMINDERS))
        phone.pausesWhenUnused = false
        assertNull(model.setup.progress(SetupStep.REMINDERS), "answered, and still on screen")
    }

    @Test
    fun aPhoneAlreadySetUpIsAskedOnceAfterWhatsNew() {
        fromBefore()
        val model = opened()
        assertNull(model.setup.current)
        model.setup.askNew()
        assertNull(model.setup.current, "What's new comes first")
        model.setup.sawWhatsNew()
        model.setup.askNew()
        assertEquals(listOf(SetupStep.REMINDERS), model.setup.stack)
        assertNull(model.setup.stepBack(), "nothing before it")
        model.nextStep()
        assertNull(model.setup.current)
        assertNull(model.offer(), "only a first run offers past periods")
        val again = opened()
        again.setup.askNew()
        assertNull(again.setup.current)
    }

    @Test
    fun aQuestionThatDoesNotApplyIsPassedOverForGood() {
        val reasons =
            mapOf<String, (AppModel) -> Unit>(
                "notifications are not allowed" to { phone.notificationsAllowed = false },
                "the phone never pauses apps" to { phone.pausesWhenUnused = null },
                "the phone was told not to pause it" to { phone.pausesWhenUnused = false },
                "every reminder is off" to { model ->
                    model.settings.setNotificationPrefs(everyReminderOff)
                },
            )
        for ((why, set) in reasons) {
            fromBefore()
            store.settings.remove(PhoneValue.ASKED)
            store.settings.remove(PhoneValue.NOTIFICATIONS)
            phone.notificationsAllowed = true
            phone.pausesWhenUnused = true
            val model = opened().also(set)
            model.setup.sawWhatsNew()
            model.setup.askNew()
            assertNull(model.setup.current, why)
            assertEquals(JsonPrimitive(SetupStep.LATEST), store.settings[PhoneValue.ASKED], why)
        }
    }

    @Test
    fun aRestoredPhoneIsAskedThoughNotificationsAreNotAllowed() {
        // Android's backup brings back the entries, and none of this phone's settings.
        store.entries.add(EntryType.SIGHTING, now, brooklyn)
        phone.notificationsAllowed = false
        phone.pausesWhenUnused = null
        opened().locations.chooseDefaultPlace(brooklyn)
        val model = opened()
        assertNull(model.setup.current)
        model.setup.sawWhatsNew()
        model.setup.askNew()
        assertEquals(SetupStep.REMINDERS, model.setup.current)
        model.nextStep()
        assertNull(model.setup.current)
        assertFalse(model.flag(Flag.PAST_PERIODS_OFFER), "she has a history")
        val again = opened()
        again.setup.askNew()
        assertNull(again.setup.current)
    }

    @Test
    fun aQuestionCutShortComesAgain() {
        fromBefore()
        repeat(2) {
            val model = opened()
            model.setup.sawWhatsNew()
            model.setup.askNew()
            assertEquals(SetupStep.REMINDERS, model.setup.current)
        }
    }

    @Test
    fun aStepOnScreenStaysWhenItStopsApplying() {
        fromBefore()
        val model = opened()
        model.setup.sawWhatsNew()
        model.setup.askNew()
        phone.pausesWhenUnused = false
        assertEquals(listOf(SetupStep.REMINDERS), model.setup.stack)
        model.nextStep()
        assertNull(model.setup.current)
    }

    @Test
    fun theLockComesFirst() {
        fromBefore()
        opened().setFlag(Flag.APP_LOCK, true)
        val model = opened()
        model.setup.sawWhatsNew()
        model.setup.askNew()
        assertNull(model.setup.current)
        model.unlock()
        model.setup.askNew()
        assertEquals(SetupStep.REMINDERS, model.setup.current)
    }

    @Test
    fun todayAsksOnceWhatsNewIsClosedAndNothingWaits() {
        fromBefore()
        opened().apply {
            entry.press(Action.SIGHTING)
            entry.submit()
        }
        val model = opened()
        drawingApp(model) {
            render()
            assertNull(model.setup.current, "What's new is open")
            model.setup.sawWhatsNew()
            render()
            assertTrue(model.saves.confirming.isNotEmpty())
            assertNull(model.setup.current, "an entry waits to be confirmed")
            model.saves.confirmed()
            render()
            assertEquals(SetupStep.REMINDERS, model.setup.current)
        }
    }

    @Test
    fun aMoveFoundDuringAQuestionIsToldAfterIt() {
        fromBefore()
        phone.timeZone = jerusalem.timeZone
        val model = opened()
        model.setup.sawWhatsNew()
        model.setup.askNew()
        assertEquals(SetupStep.REMINDERS, model.setup.current)
        drawingApp(model) {
            model.locations.foundPlace(jerusalem)
            render()
            val told = string(ZmanimRes.string.moved_title, jerusalem.label!!)
            assertFalse(told in texts(), "one question at a time")
            model.nextStep()
            render()
            assertTrue(told in texts(), "${texts()}")
        }
    }

    @Test
    fun remindersTheAppNoLongerSendsAreSaidOnTodayUntilNotNow() {
        fromBefore()
        phone.pausesWhenUnused = false
        val model = opened()
        model.setup.sawWhatsNew()
        model.returnToApp()
        assertNull(model.offer())
        phone.notificationsAllowed = null
        assertNull(model.offer(), "the phone has not said yet")
        phone.notificationsAllowed = false
        drawingApp(model) { assertTrue(string(Res.string.offer_reminders_title) in texts(), "${texts()}") }
        assertEquals(Offer.REMINDERS_OFF, opened().offer(), "until she answers")
        model.dismiss(Offer.REMINDERS_OFF)
        model.returnToApp()
        assertNull(model.offer())
        // On again, as an iPhone tells it, then off: said again.
        phone.notificationsAllowed = true
        model.platformChanged()
        phone.notificationsAllowed = false
        assertEquals(Offer.REMINDERS_OFF, model.offer())
        model.settings.setNotificationPrefs(everyReminderOff)
        assertNull(model.offer(), "she turned every kind off in the app")
    }

    @Test
    fun remindersAllowedInSetupAndTurnedOffBeforeSheIsBackAreSaidToBeOff() {
        phone.notificationsAllowed = false
        val model = opened().pastFirstRun()
        model.returnToApp()
        // The prompt over the app: Android does not say that she is back from it.
        phone.notificationsAllowed = true
        model.leaveApp()
        phone.notificationsAllowed = false
        model.returnToApp()
        assertEquals(Offer.REMINDERS_OFF, model.offer())
    }

    @Test
    fun onlySetupBeforeTheNumbersCountsAsHavingAskedForNotifications() {
        phone.notificationsAllowed = false

        fun askedAfterItsQuestions(): Boolean {
            val model = opened().pastFirstRun()
            model.setup.sawWhatsNew()
            model.setup.askNew()
            return model.flag(Flag.NOTIFICATIONS_ASKED)
        }
        assertFalse(askedAfterItsQuestions(), "a new phone, whose prompt has still to show")
        store.settings.put(PhoneValue.ASKED, JsonPrimitive(1))
        assertFalse(askedAfterItsQuestions(), "set up since the numbers, and asked a newer question")
        store.settings.remove(PhoneValue.ASKED)
        store.settings.remove(PhoneValue.SETUP_DONE)
        store.add(sampleSighting())
        assertFalse(askedAfterItsQuestions(), "restored from a backup")
        store.settings.remove(PhoneValue.ASKED)
        fromBefore()
        assertTrue(askedAfterItsQuestions(), "0.1.3 asked it at the end of setup")
    }

    @Test
    fun remindersNeverAllowedAreNotSaidToBeOff() {
        fromBefore()
        phone.notificationsAllowed = false
        val model = opened()
        model.returnToApp()
        assertNull(model.offer())
    }
}
