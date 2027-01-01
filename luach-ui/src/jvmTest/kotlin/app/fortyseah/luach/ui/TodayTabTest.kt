package app.fortyseah.luach.ui

import androidx.compose.ui.geometry.Offset
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.res.add
import app.fortyseah.design.res.remove
import app.fortyseah.design.res.save
import app.fortyseah.design.res.step_of
import app.fortyseah.design.res.tab_today
import app.fortyseah.diagnostics.res.settings_advanced
import app.fortyseah.luach.ui.model.pinned
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_for_zman
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.card_next
import app.fortyseah.luach.ui.res.card_over
import app.fortyseah.luach.ui.res.chanukah
import app.fortyseah.luach.ui.res.erev_shabbos
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.kiddush_levana_last
import app.fortyseah.luach.ui.res.mevorchim
import app.fortyseah.luach.ui.res.mevorchim_shabbos
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.res.settings_home
import app.fortyseah.luach.ui.res.shabbos_ends
import app.fortyseah.luach.ui.res.tab_luach
import app.fortyseah.luach.ui.res.tile_add_off
import app.fortyseah.luach.ui.res.tile_add_title
import app.fortyseah.luach.ui.res.tile_added
import app.fortyseah.luach.ui.res.tile_coming_day
import app.fortyseah.luach.ui.res.tile_follow
import app.fortyseah.luach.ui.res.tile_move_down
import app.fortyseah.luach.ui.res.tile_over
import app.fortyseah.luach.ui.res.tile_parsha
import app.fortyseah.luach.ui.res.tile_pin
import app.fortyseah.luach.ui.res.tile_pinned
import app.fortyseah.luach.ui.res.tile_removed
import app.fortyseah.luach.ui.res.tile_shows_icon
import app.fortyseah.luach.ui.res.tile_shows_name
import app.fortyseah.luach.ui.res.tile_size_list
import app.fortyseah.luach.ui.res.tile_size_small
import app.fortyseah.luach.ui.res.tile_stays
import app.fortyseah.luach.ui.res.tiles_fade
import app.fortyseah.luach.ui.res.tiles_learning
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.res.today_share
import app.fortyseah.luach.ui.res.today_stay_on
import app.fortyseah.luach.ui.res.today_your_zmanim
import app.fortyseah.luach.ui.res.undo
import app.fortyseah.luach.ui.res.vesein_tal_umatar
import app.fortyseah.luach.ui.res.zman_may_lead
import app.fortyseah.luach.ui.res.zman_short_bein_hashmashos
import app.fortyseah.luach.ui.res.zman_short_nightfall
import app.fortyseah.luach.ui.res.zman_short_plag
import app.fortyseah.luach.ui.theme.SkyLight
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.drawingApp
import app.fortyseah.screenkit.keepsScreenOn
import app.fortyseah.screenkit.pixelsOf
import app.fortyseah.screenkit.string
import app.fortyseah.testing.EARLY_TZEIS
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.Limud
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.SunriseToTheSecond
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.res.sun_never_sets
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** Today on screen, worked by a finger and by a screen reader. */
@OptIn(ExperimentalCoroutinesApi::class)
class TodayTabTest : ScreenshotTests(::luachPalette) {
    /** At 11:20 netz, shema and tefillah are over, and chatzos is next. */
    private val model = TestApp().openAt()
    private val waits = UnconfinedTestDispatcher()

    private val plagPinned = StartingToday.TILES.pinned(LuachZman.PLAG_HAMINCHA)

    private fun onToday(
        model: LuachModel = this.model,
        act: AppScene.() -> Unit,
    ) = onScreen(model, waits, act)

    private fun AppScene.after(seconds: Double) {
        waits.advance(seconds.seconds)
        render()
    }

    /** Holds the tile [name] as long as a phone asks for, and lets it go on [target]. */
    private fun AppScene.hold(
        name: String,
        target: String,
    ) = drag(name, target) { waits.advance(HELD) }

    /** The tiles named [names], as they stand on the page. */
    private fun AppScene.inOrder(vararg names: String) =
        names.sortedBy { down(it)!! * WIDER_THAN_A_PAGE + across(it)!! }

    /** The zman on the banner, under the words that say how it stands. */
    private fun AppScene.leads(under: StringResource = Res.string.card_next) = under(under).first()

    /** What is said after [heading]. */
    private fun AppScene.under(heading: StringResource) = texts().let { it.drop(it.indexOf(string(heading)) + 1) }

    private fun pinned(): List<Tile> =
        model.todays.tiles
            .filter { it.isPinned }
            .map { it.tile }

    @Test
    fun aTapOnTheBannerOpensItsZmansSheetAndATileItsOwn() =
        onToday {
            tapFirst("Chatzos")
            assertEquals(LuachZman.MIDDAY, assertNotNull(model.openZman).first)
            goBack()
            assertEquals(null, model.openZman)
            tap("Plag")
            assertEquals(LuachZman.PLAG_HAMINCHA, assertNotNull(model.openZman).first)
        }

    @Test
    fun theOtherCardsAreGoneToByNameAndKiddushLevanaOpensItsNightOnTheLuachTab() =
        onKiddushLevana { _, model, levana ->
            tapFirst(levana)
            assertEquals(LuachTab.LUACH, model.tab)
            assertEquals(LocalDate(2027, 5, 16), model.luachDay)
        }

    @Test
    fun aZmanHeDoesNotLetTakeTheBannerIsPassedOver() =
        onToday {
            assertEquals("Chatzos", leads())
            tap("Chatzos")
            tap(string(Res.string.zman_may_lead))
            goBack()
            assertEquals("Shkiah", leads())
        }

    @Test
    fun aTileHeldAndDroppedOnThePinStaysAtTheTopAndUndoPutsItBack() =
        onToday {
            val before = model.todays.tiles
            hold("Plag", string(Res.string.tile_pin))
            assertEquals(listOf<Tile>(LuachZman.PLAG_HAMINCHA), pinned())
            assertEquals("Plag", inOrder("Plag", "Tefillah", "Tzeis").first())
            assertTrue(string(Res.string.tile_pinned) in texts(), "${texts()}")
            assertFalse(string(Res.string.tile_pin) in texts(), "what it drops on goes with it")
            tap(string(Res.string.undo))
            assertEquals(before, model.todays.tiles)
        }

    @Test
    fun aPinnedTileDroppedOnThePinFollowsTheDayAgain() {
        model.todays.put(plagPinned)
        onToday {
            hold("Plag", string(Res.string.tile_follow))
            assertEquals(emptyList(), pinned())
        }
    }

    @Test
    fun aTileDroppedOnAnotherTakesItsPlaceAndOneOnTheBinIsRemoved() {
        model.todays.put(plagPinned)
        onToday {
            hold("Tzeis", "Plag")
            assertEquals(listOf<Tile>(Zman.NIGHTFALL, LuachZman.PLAG_HAMINCHA), pinned())
            assertTrue(string(Res.string.tile_stays) in texts(), "${texts()}")

            hold("Tzeis", string(DesignRes.string.remove))
            assertFalse(model.todays.tiles.any { it.tile == Zman.NIGHTFALL })
            assertTrue(string(Res.string.tile_removed, "Tzeis hakochavim") in texts(), "${texts()}")
        }
    }

    /** Of the tiles that follow the day too: it stays there while the others move on. */
    @Test
    fun aTileKeepsThePlaceItIsDroppedOn() =
        onToday {
            hold("Tefillah", "Tzeis")
            assertEquals(listOf<Tile>(LuachZman.LATEST_SHACHARIS), pinned())
            val order = listOf("Plag", "Shkiah", "Tefillah", "Tzeis")
            assertEquals(order, inOrder(*order.sorted().toTypedArray()))
        }

    /** Where each of [names] stands on the page. */
    private fun AppScene.places(names: Collection<String>) = names.associateWith { down(it) to across(it) }

    /** His tiles in [size], the pull-down's hint gone, for [act] to hold. */
    private fun onSettledToday(
        size: TileSize = TileSize.LARGE,
        model: LuachModel = this.model,
        act: AppScene.() -> Unit,
    ) {
        model.todays.size = size
        onToday(model) {
            repeat(2) { after(seconds = 3.0) }
            act()
        }
    }

    /** What he sees while he holds one is what he gets, and the tile lands in the place left open. */
    @Test
    fun whileHeHoldsATileOverAnotherTheOthersAlreadyStandAsTheDropLeavesThem() =
        TileSize.entries.forEach { size ->
            onSettledToday(size) {
                for ((tile, target) in listOf("Plag" to "Tzeis", "Tzeis" to "Shkiah")) {
                    val others = TILES - tile
                    val before = places(others)
                    val place = down(target) to across(target)
                    var held = before
                    holding(tile, { waits.advance(HELD) }) {
                        moveTo(middle(target))
                        held = places(others)
                        assertNotEquals(before, held, "$size: nothing moved aside for $tile")
                    }
                    assertEquals(held, places(others), "$size: after $tile was dropped")
                    assertEquals(place, down(tile) to across(tile), "$size: $tile is where $target was")
                }
            }
        }

    /** His finger is over the open place then, or where the tile that made way has gone: neither moves anything. */
    @Test
    fun aFingerThatRestsOrMovesWithinOnePlaceLeavesTheOthersWhereTheyAre() {
        // One tile less, so that none is so near the page's edge that it scrolls.
        val his = StartingToday.TILES - PlacedTile(LuachZman.MIDDAY)
        model.todays.put(his.take(3) + PlacedTile(Widget.PARSHA) + his.drop(3))
        TileSize.entries.forEach { size ->
            onSettledToday(size) {
                val parsha = string(Res.string.tile_parsha)
                for ((tile, target) in listOf(
                    "Plag" to "Tzeis",
                    "Plag" to parsha,
                    "Tzeis" to parsha,
                    parsha to "Tzeis",
                )) {
                    val others = TILES + parsha - tile
                    holding(tile, { waits.advance(HELD) }) {
                        moveTo(middle(target))
                        val moved = places(others)
                        for (step in listOf(0f, 1f, -1f, 3f)) {
                            moveTo(at + Offset(step, step))
                            assertEquals(moved, places(others), "$size: $tile over $target, by $step")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun aTileBroughtBackToWhereItWasLiftedFromChangesNothing() =
        onSettledToday {
            val before = model.todays.tiles
            val stood = places(TILES)
            holding("Plag", { waits.advance(HELD) }) {
                val from = at
                moveTo(middle("Tzeis"))
                moveTo(from)
                assertEquals(stood - "Plag", places(TILES - "Plag"))
            }
            assertEquals(before, model.todays.tiles)
            assertEquals(stood, places(TILES))
            assertFalse(string(Res.string.tile_stays) in texts(), "${texts()}")
        }

    @Test
    fun overThePinAndTheBinTheOthersStandAsBeforeHeLiftedIt() =
        onSettledToday {
            val others = TILES - "Plag"
            for (over in listOf(Res.string.tile_pin, DesignRes.string.remove).map(::string)) {
                model.todays.put(StartingToday.TILES)
                render()
                val stood = places(others)
                holding("Plag", { waits.advance(HELD) }) {
                    moveTo(middle("Tzeis"))
                    moveTo(middle(over))
                    assertEquals(stood, places(others), over)
                }
            }
        }

    @Test
    fun aTileLetGoWhereNoTileIsLandsInTheOpenPlace() =
        onSettledToday {
            val place = down("Tzeis") to across("Tzeis")
            holding("Plag", { waits.advance(HELD) }) {
                moveTo(middle("Tzeis"))
                moveTo(middle(string(Res.string.today_your_zmanim)))
            }
            assertEquals(place, down("Plag") to across("Plag"))
        }

    @Test
    fun aFingerThatMovesAndLiftsAtOnceDropsTheTileWhereItLifted() =
        onSettledToday {
            val place = down("Tzeis") to across("Tzeis")
            holding("Plag", { waits.advance(HELD) }) { moveTo(middle("Tzeis"), frames = 0) }
            assertEquals(place, down("Plag") to across("Plag"))
        }

    /** Shkiah is still on its way out of the second place, and Tzeis on its way in, when his finger comes there. */
    @Test
    fun aTileOnItsWayCountsWhereItIsGoing() =
        onSettledToday {
            val second = middle("Shkiah")
            holding("Plag", { waits.advance(HELD) }) {
                moveTo(middle("Tzeis"), frames = 2)
                moveTo(second)
            }
            assertEquals(listOf("Shkiah", "Plag", "Tzeis"), inOrder("Plag", "Shkiah", "Tzeis"))
        }

    /** At 12:30 chatzos is over, and would go to the foot. */
    @Test
    fun aZmanThatPassesWhileHeHoldsATileMovesNothing() {
        val app = TestApp()
        val model = app.openAt()
        onSettledToday(model = model) {
            val others = TILES - "Tzeis"
            holding("Tzeis", { waits.advance(HELD) }) {
                moveTo(middle("Shkiah"))
                val moved = places(others)
                app.clock.advance(70.minutes)
                after(seconds = 70.0)
                assertEquals(moved, places(others))
            }
            assertEquals("Shkiah", leads())
            assertEquals(listOf("Plag", "Chatzos"), inOrder("Chatzos", "Plag"), "the page goes on once he lets go")
        }
    }

    /** The tiles pass under his finger at the page's edge, and the last one it meets makes way. */
    @Test
    fun aPageThatScrollsUnderARestingFingerComesToRestToo() =
        onSettledToday(TileSize.LIST) {
            val others = TILES - "Plag"
            holding("Plag", { waits.advance(HELD) }) {
                moveTo(Offset(EDGE, TestWindow.PHONE.height - PAST_THE_TABS))
                repeat(3) { render() }
                val moved = places(others)
                render()
                assertEquals(moved, places(others))
                assertTrue(pageScroll() > 0f, "it scrolled")
            }
            assertEquals("Plag", inOrder(*TILES.toTypedArray()).last())
        }

    @Test
    fun theHeldTileKeepsUnderHisFingerWhileTheOthersGlide() =
        onSettledToday {
            holding("Plag", { waits.advance(HELD) }) {
                val grip = at - middle("Plag")
                moveTo(middle("Tzeis"), frames = 2)
                repeat(FRAMES_OF_A_GLIDE) {
                    render(frames = 1)
                    val off = at - middle("Plag") - grip
                    assertTrue(off.getDistance() < 1f, "$off from his finger in frame $it")
                }
            }
        }

    /** They rise at the foot of the page, where his finger may be already. */
    @Test
    fun aTileHeldAndLetGoWhereItIsIsNotRemoved() =
        onSettledToday(TileSize.LIST) {
            val before = model.todays.tiles
            val names = listOf("Tefillah", "Plag", "Shkiah", "Tzeis", "Shema", "Netz").filter { it in texts() }
            names.forEach {
                hold(it, it)
                assertEquals(before, model.todays.tiles, it)
            }
        }

    @Test
    fun whileHeHoldsATileAnotherFingerOpensNothing() =
        onToday {
            // One on another tile, one on the banner and one on the chip that adds.
            for (other in listOf("Tzeis", string(Res.string.card_next), string(DesignRes.string.add))) {
                withTwoFingers("Plag", other, between = { waits.advance(HELD) })
                assertNull(model.openZman, other)
                assertFalse(string(Res.string.tile_add_title) in texts(), other)
            }
            // And with a finger already on the page no tile is lifted.
            withTwoFingers("Chatzos", "Plag") {
                after(HELD.toDouble(DurationUnit.SECONDS))
                assertFalse(string(Res.string.tile_pin) in texts())
            }
            model.openZman = null
            render()
            tap("Tzeis")
            assertEquals(Zman.NIGHTFALL, assertNotNull(model.openZman).first, "and once he let go it opens again")
        }

    @Test
    fun aShortTouchMovesNothing() =
        onToday {
            val before = model.todays.tiles
            tap("Plag")
            goBack()
            assertEquals(before, model.todays.tiles)
        }

    /** A finger is not the only way: each step has a name of its own. */
    @Test
    fun aScreenReaderPinsMovesAndRemoves() =
        onToday {
            act("Plag", string(Res.string.tile_pin))
            act("Tzeis", string(Res.string.tile_pin))
            assertEquals(listOf(Zman.NIGHTFALL, LuachZman.PLAG_HAMINCHA), pinned())
            act("Tzeis", string(Res.string.tile_move_down))
            assertEquals(listOf(LuachZman.PLAG_HAMINCHA, Zman.NIGHTFALL), pinned())
            act("Plag", string(Res.string.tile_follow))
            assertEquals(listOf<Tile>(Zman.NIGHTFALL), pinned())
            act("Tzeis", string(DesignRes.string.remove))
            assertFalse("Tzeis" in texts())
        }

    /** Where his tiles stand in each of the frames in which they would glide as he comes back, [away] so long. */
    private fun AppScene.asHeComesBack(
        app: TestApp,
        model: LuachModel,
        away: Duration,
    ): List<Map<String, Pair<Float?, Float?>>> {
        app.comesBack(model, away)
        return List(FRAMES_OF_A_GLIDE) {
            render(frames = 1)
            places(TILES)
        }
    }

    @Test
    fun tilesStandStillAsHeComesBackAndMoveOnceWhenAZmanHasPassed() {
        val app = TestApp("2026-12-28T10:10")
        val model = app.openAt()
        onSettledToday(model = model) {
            val stood = places(TILES)
            assertEquals(listOf("Plag", "Shema"), inOrder("Shema", "Plag"), "what has passed is at the foot at once")
            assertEquals(setOf(stood), asHeComesBack(app, model, 1.minutes).toSet())

            asHeComesBack(app, model, 70.minutes)
            render()
            assertEquals(listOf("Plag", "Tefillah", "Shema"), inOrder("Shema", "Plag", "Tefillah"))
            val passed = places(TILES)
            assertNotEquals(stood, passed)
            after(seconds = 3.0)
            assertEquals(passed, places(TILES), "they moved once")
        }
    }

    /** At [now], with the banner brought from the card that [leads] to [his], for [act], which is told its name. */
    private fun onHisCard(
        now: String,
        leads: String,
        his: StringResource,
        act: AppScene.(TestApp, LuachModel, his: String) -> Unit,
    ) {
        val app = TestApp(now)
        val model = app.openAt()
        onToday(model) {
            act(leads, string(his))
            assertTrue(texts().any { string(his) in it }, "${texts()}")
            act(app, model, string(his))
        }
    }

    /** A night of the Omer, whose count leads. */
    private fun onKiddushLevana(act: AppScene.(TestApp, LuachModel, his: String) -> Unit) =
        onHisCard("2027-05-16T21:40", string(Res.string.omer_count), Res.string.kiddush_levana, act)

    /** A day of Chanukah, whose card leads from an hour before its candles; this one goes once he has seen it. */
    private fun onVeseinTalUmatar(act: AppScene.(TestApp, LuachModel, his: String) -> Unit) =
        onHisCard("2026-12-06T12:30", string(Res.string.card_next), Res.string.vesein_tal_umatar, act)

    @Test
    fun theBannerStaysOnHisCardWhereverHeGoesAndComesBackFrom() =
        onKiddushLevana { app, model, levana ->
            app.comesBack(model, 30.minutes)
            render()
            assertTrue(levana in texts(), "after he left the app: ${texts()}")
            for (page in listOf(LuachPage.Card.ALERTS, LuachPage.Home(LuachTab.LUACH))) {
                model.pages.push(page)
                render()
                goBack()
                assertTrue(levana in texts(), "back from $page: ${texts()}")
            }
        }

    @Test
    fun theBannerIsOnTheOneThatLeadsOnceHisCardIsOver() =
        onKiddushLevana { app, model, levana ->
            app.comesBack(model, 12.hours)
            render()
            assertTrue(string(Res.string.card_next) in texts(), "${texts()}")
            assertFalse(levana in texts(), "${texts()}")
        }

    @Test
    fun aCardThatGoesOnceItWasSeenStaysWhileHeIsOnItAndIsGoneOnceHeLeftIt() =
        onVeseinTalUmatar { app, model, vesein ->
            app.comesBack(model, 1.minutes)
            render()
            assertTrue(vesein in texts(), "${texts()}")
            act(vesein, "Shkiah")
            app.comesBack(model, 1.minutes)
            render()
            assertIsGone(vesein)
        }

    /** That no more than the next zman and Chanukah are on the banner. */
    private fun AppScene.assertIsGone(vesein: String) {
        assertFalse(vesein in texts(), "${texts()}")
        assertTrue((1..2).any { string(DesignRes.string.step_of, "$it", "2") in icons() }, "${icons()}")
    }

    /** Four hours on Chanukah has taken the lead, and a day on it is another day. */
    @Test
    fun aCardThatGoesOnceItWasSeenIsGoneWhenTheBannerDoesNotStayOnIt() =
        listOf(4.hours, 24.hours).forEach { away ->
            onVeseinTalUmatar { app, model, vesein ->
                app.comesBack(model, away)
                render()
                assertIsGone(vesein)
            }
        }

    /** The clock of [app] goes on by [time] while he looks at the page. */
    private fun AppScene.goesOn(
        app: TestApp,
        time: Duration,
    ) {
        app.clock.advance(time)
        after(seconds = 70.0)
    }

    @Test
    fun whatTakesTheLeadWhileHeLooksAtThePageIsBroughtOnceHisFingerIsOffTheBanner() =
        onVeseinTalUmatar { app, _, vesein ->
            val rested = across(vesein)
            holding(vesein, {}) {
                moveTo(at + Offset(A_LITTLE, 0f))
                val dragged = across(vesein)
                assertNotEquals(rested, dragged)
                goesOn(app, 4.hours)
                assertEquals(dragged, across(vesein))
            }
            render()
            assertFalse(vesein in texts(), "${texts()}")
            assertTrue(string(Res.string.chanukah) in texts().joinToString(), "${texts()}")
        }

    /** At dawn the Omer, where his finger began, no longer leads. */
    @Test
    fun aSwipeEndsOnTheCardItGoesToAlsoWhenAnotherTakesTheLeadInItsMiddle() {
        val app = TestApp("2027-05-19T03:50")
        onToday(app.openAt()) {
            holding(string(Res.string.omer_count), {}) {
                moveTo(at - Offset(A_LITTLE, 0f))
                goesOn(app, 10.minutes)
                moveTo(at - Offset(SCROLLED, 0f))
            }
            render()
            assertTrue(string(DesignRes.string.step_of, "3", "3") in icons(), "${icons()}")
        }
    }

    /** At 4:30 the candles are lit, their card goes, and the next zman leads again. */
    @Test
    fun theZmanThatIsNextIsATileWhileTheBannerIsOnAnotherCard() =
        onHisCard("2027-01-01T13:09", "Hadlakas neiros", Res.string.mevorchim) { app, model, mevorchim ->
            app.comesBack(model, 201.minutes)
            render()
            assertTrue(texts().any { mevorchim in it }, "${texts()}")
            assertTrue("Shkiah" in texts(), "${texts()}")
        }

    @Test
    fun aCardHeWasShownIsNotNewAgainAsHeComesBackToIt() =
        onKiddushLevana { app, model, _ ->
            app.comesBack(model, 1.minutes)
            val now = model.now()
            val cards = model.today(now, brooklyn, model.seenBefore(now, brooklyn)).cards
            assertEquals(CardLevel.QUIET, cards.single { it.coming == model.bannerPlace?.card }.level)
        }

    @Test
    fun theTodayButtonAlwaysBringsBackTheOneThatLeadsAtTheTopOfThePage() {
        val today = string(DesignRes.string.tab_today)
        for (from in listOf(null, string(Res.string.tab_luach))) {
            onKiddushLevana { _, _, levana ->
                scrollPageBy(SCROLLED)
                assertTrue(pageScroll() > 0f)
                from?.let { tap(it) }
                tap(today)
                assertAsItOpens(levana, "from $from")
            }
        }
    }

    @Test
    fun aTapOnAWidgetShowsTodayAsItOpensAlsoWhereItWasOnShow() =
        onKiddushLevana { _, model, levana ->
            scrollPageBy(SCROLLED)
            assertTrue(pageScroll() > 0f)
            model.openToday()
            render()
            assertAsItOpens(levana, "from a widget")
        }

    /** Android ends an app that was left, and starts it again with what it had saved. */
    @Test
    fun onceAndroidEndedTheAppTodayIsAsItOpensFromTheIconAndFromAWidget() {
        val title = string(Res.string.tile_add_title)

        fun <T> opened(
            saved: Map<String, List<Any?>>?,
            byWidget: Boolean,
            act: AppScene.() -> T,
        ): T {
            val model = TestApp().openAt().apply { if (byWidget) openToday() }
            return drawingApp(restored = saved, content = { LuachApp(model) }) {
                render()
                act()
            }
        }
        for (byWidget in listOf(false, true)) {
            val saved =
                opened(saved = null, byWidget) {
                    scrollPageBy(SCROLLED)
                    assertTrue(pageScroll() > 0f)
                    tap(string(DesignRes.string.add))
                    assertTrue(title in texts())
                    save()
                }
            opened(saved, byWidget) {
                assertFalse(title in texts(), "by a widget: $byWidget, ${texts()}")
                assertEquals(0f, pageScroll(), "by a widget: $byWidget")
            }
        }
    }

    @Test
    fun aTapOnAWidgetClosesTheSheetThatAddsATile() =
        onToday {
            tap(string(DesignRes.string.add))
            assertTrue(string(Res.string.tile_add_title) in texts())
            model.openToday()
            render()
            assertFalse(string(Res.string.tile_add_title) in texts(), "${texts()}")
        }

    /** That the night's count is on the banner, not [his] card, at the top of the page. */
    private fun AppScene.assertAsItOpens(
        his: String,
        from: String,
    ) {
        assertTrue(string(Res.string.omer_count) in texts(), "$from: ${texts()}")
        assertFalse(his in texts(), "$from: ${texts()}")
        assertEquals(0f, pageScroll(), from)
    }

    @Test
    fun whatHeAddsIsAtTheTopAndAZmanThatIsOffOpensItsShitosFirst() =
        onToday {
            tap(string(DesignRes.string.add))
            assertTrue(string(Res.string.tile_add_title) in texts())
            assertFalse("Shkiah" in texts().takeLastWhile { it != string(Res.string.tile_add_title) }, "he has it")
            tap("Alos hashachar")
            assertEquals(listOf<Tile>(LuachZman.DAWN), pinned())
            assertTrue(string(Res.string.tile_added, "Alos hashachar") in texts(), "${texts()}")

            tap(string(DesignRes.string.add))
            assertTrue(string(Res.string.tile_add_off) in texts(), "${texts()}")
            tap("Misheyakir")
            assertEquals(LuachPage.OfZman("zman.misheyakir"), model.pages.pages.last())
            assertEquals(listOf<Tile>(LuachZman.DAWN), pinned(), "not before he has picked one")
        }

    @Test
    fun allTheLearningIsOfferedAtFirst() =
        onToday {
            tap(string(DesignRes.string.add))
            assertEquals(
                listOf("Daf Yomi", "Daf Yomi Yerushalmi", "Amud Yomi (Dirshu)", "Mishna Yomis") +
                    listOf("Rambam, one perek a day", "Rambam, three perakim a day"),
                texts().takeLastWhile { it != string(Res.string.tiles_learning) },
            )
        }

    @Test
    fun aTileOfLearningShowsTheDaysPiece() {
        model.todays.put(Limud.entries.map(::PlacedTile))
        val pieces = listOf("Temurah 8", "Avodah Zarah 13", "Sukkah 37a", "Negaim 11:11-12", "Vows 5", "Rebels 1-3")
        onToday { assertEquals(emptyList(), pieces - texts().toSet(), "${texts()}") }
    }

    @Test
    fun aPieceHasTheWholeTileUnderItsNameHoweverLongItIs() {
        val model = TestApp(LONG_LEARNING).openAt()
        model.todays.put(listOf(PlacedTile(Limud.RAMBAM_THREE_PERAKIM), PlacedTile(Limud.RAMBAM_ONE_PEREK)))
        onToday(model) {
            for ((name, piece) in listOf(
                "Rambam, three perakim a day" to "Second Tithes",
                "Rambam, one perek a day" to "Sacrificial",
            )) {
                val whole = texts().single { it.startsWith(piece) }
                assertEquals(across(name), across(whole))
                assertTrue(down(whole)!! > down(name)!!)
            }
        }
    }

    @Test
    fun aTileOfAZmanThatIsOffIsOfferedToTurnItOn() {
        model.todays.put(StartingToday.TILES + PlacedTile(LuachZman.MISHEYAKIR))
        onToday {
            tap(string(DesignRes.string.add))
            assertTrue("Misheyakir" in texts(), "${texts()}")
        }
    }

    @Test
    fun aZmanThatIsOverByHisShitaAloneSaysByWhichItIsStillOpen() {
        val model = TestApp("2026-12-29T09:20").openAt().apply { goesByMagenAvraham() }
        onToday(model) {
            assertEquals("Sof zman Krias Shema", leads(under = Res.string.card_over))
            assertFalse(string(Res.string.card_next) in texts(), "it is over by his shita: ${texts()}")
            assertTrue("Until 9:36\u00A0AM · Ba’al HaTanya" in texts(), "${texts()}")
            assertTrue(string(Res.string.tile_over) in icons(), "${icons()}")
        }
        model.selectTab(LuachTab.ZMANIM)
        onScreen(model) {
            assertTrue("Until 9:36\u00A0AM · Ba’al HaTanya" in texts(), "not folded with what has passed: ${texts()}")
        }
    }

    @Test
    fun theLastNightOfKiddushLevanaSaysThatItsTimeIsTheEnd() =
        onToday(TestApp("2027-01-21T18:40").openAt()) {
            assertEquals("Kiddush Levana ends", leads(under = Res.string.kiddush_levana_last), "${texts()}")
        }

    /** What is after the molad is the first date of the picture. */
    @Test
    fun shabbosMevorchimSaysTheMonthAndItsMoladAlone() {
        fun says(
            now: String,
            language: String,
            month: String,
            molad: String,
            firstDate: String,
        ) = inLanguage(language) { _, _ ->
            val model = TestApp(now).openAt()
            model.todays.put(listOf(PlacedTile(Widget.MOLAD)))
            onToday(model) {
                act(string(Res.string.erev_shabbos), string(Res.string.mevorchim))
                val said = under(Res.string.mevorchim_shabbos)
                assertEquals(listOf(month, molad, firstDate), said.take(3))
                assertTrue(molad.substringAfter(": ") in said, "the tile has it under its own name: $said")
            }
        }
        val thursday = "2027-01-01T13:09"
        says(thursday, "en", "Shevat", "Molad: Thursday, 11:55\u00A0PM +\u00A05\u00A0chalakim", "Jan\u00A02")
        says(thursday, "he", "שבט", "מולד: יום חמישי, 11:55\u00A0אחה״צ ו־5\u00A0חלקים", "2\u00A0בינואר")
        says(thursday, "yi", "שבט", "מולד: דאנערשטאג, \u206611:55\u00A0PM\u2069 און 5\u00A0חלקים", "2\u00A0יאנואר")
        val saturday = "2028-03-24T13:09"
        says(saturday, "en", "Nissan", "Molad: Motzei Shabbos, 10:56\u00A0PM +\u00A02\u00A0chalakim", "Mar\u00A025")
        says(saturday, "he", "ניסן", "מולד: מוצאי שבת, 10:56\u00A0אחה״צ ו־2\u00A0חלקים", "25\u00A0במרץ")
        says(saturday, "yi", "ניסן", "מולד: מוצאי שבת, \u206610:56\u00A0PM\u2069 און 2\u00A0חלקים", "25\u00A0מערץ")
    }

    @Test
    fun anErevYomTovBeforeShabbosNamesTheDayItEnds() {
        fun ends(now: String): String {
            var said = ""
            onToday(TestApp(now).openAt()) { said = texts().first { it.startsWith("Shabbos ends") } }
            return said
        }
        val thursday = ends("2027-06-10T19:00")
        assertTrue(thursday.startsWith("Shabbos ends: Shabbos "), thursday)
        val friday = ends("2027-06-04T19:00")
        assertTrue(Regex("Shabbos ends: \\d.*") matches friday, friday)
    }

    @Test
    fun byIconsAloneATileIsNamedWhereItsIconIsAnothersToo() {
        model.todays.shows = TileShows.ICON
        val alike = listOf(Zman.NIGHTFALL, LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS)
        model.goBy("58.5-minutes", LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS)
        model.todays.put((alike + LuachZman.PLAG_HAMINCHA + Widget.NEXT_ZMAN).map(::PlacedTile))
        onToday {
            assertTrue(string(Res.string.zman_short_nightfall) in texts(), "${texts()}")
            assertTrue(string(Res.string.zman_short_bein_hashmashos) in texts(), "${texts()}")
            assertEquals(2, texts().count { it == "Chatzos" }, "on the banner, and on the next zman's own tile")
            assertFalse(string(Res.string.zman_short_plag) in texts(), "${texts()}")
        }
    }

    @Test
    fun theBellInThePullDownOpensAlerts() =
        onToday {
            tapInPullDown(string(Res.string.today_options), string(Res.string.alerts))
            assertEquals(LuachPage.Card.ALERTS, model.pages.pages.last())
        }

    @Test
    fun aZmansSheetOpensANewAlertForItAndIsThereWhenHeGoesBack() {
        onSheet(model, Zman.SUNRISE) {
            val sheet = model.openZman
            tap(string(Res.string.alert_for_zman))
            val page = assertIs<LuachPage.OfAlert>(model.pages.pages.last())
            assertTrue(page.isNew)
            assertEquals(AlertOf.OfZman(Zman.SUNRISE), page.alert.of)
            assertFalse(string(Res.string.alert_for_zman) in texts(), "the sheet does not lie over it: ${texts()}")
            scrollToFoot()
            tap(string(DesignRes.string.save))
            assertEquals(
                LuachPage.Card.ALERTS,
                model.pages.pages.last(),
                "where he sees it, and if the phone allows it",
            )
            goBack()
            model.assertNoPageOpen()
            assertEquals(sheet, model.openZman)
            assertTrue(string(Res.string.alert_for_zman) in texts(), "${texts()}")
        }
    }

    @Test
    fun aZmanWithAnAlertSaysHowLongBeforeAndOpensItAndWithTwoOpensAlerts() {
        fun alert(
            id: String,
            minutes: Int,
            isOn: Boolean = true,
        ) = Alert(id, AlertOf.OfZman(Zman.SUNSET), minutes, isOn).also(model.alerts::save)

        fun opens(
            said: String,
            page: LuachPage,
        ) {
            onSheet(model, Zman.SUNSET) {
                assertTrue(said in texts(), "${texts()}")
                tap(string(Res.string.alert_for_zman))
                assertEquals(page, model.pages.pages.last())
                goBack()
            }
        }
        model.alerts.save(Alert("shema", AlertOf.OfZman(LuachZman.LATEST_SHEMA), 35))
        opens("20 minutes before", LuachPage.OfAlert(alert("a", 20), isNew = false))
        opens("20 minutes before · Off", LuachPage.OfAlert(alert("a", 20, isOn = false), isNew = false))
        alert("b", 5)
        opens("20 minutes before · Off\n5 minutes before", LuachPage.Card.ALERTS)
    }

    @Test
    fun aZmansSheetSaysWhatItIsInTheAppsOwnWords() {
        onSheet(model, LuachZman.MINCHA_GEDOLAH) {
            assertTrue("The first time for Mincha, half an hour after chatzos." in texts(), "${texts()}")
        }
    }

    @Test
    fun hisOwnShitaThatIsOnlyLechumraSaysSoOnItsSheet() {
        val dawn = LuachZman.DAWN
        model.goBy("26-degrees", dawn)
        onSheet(model, dawn) { assertTrue(texts().any { it.startsWith("Only l’chumra · passed ") }, "${texts()}") }
    }

    /** What the marks on a tile say to who does not see them. */
    @Test
    fun aScreenReaderHearsThatATileStaysAndThatItIsOfAComingDay() {
        val model = TestApp("2026-12-28T21:00").openAt().apply { todays.put(plagPinned) }
        onToday(model) {
            assertTrue(
                icons().containsAll(listOf(Res.string.tile_stays, Res.string.tile_coming_day).map { string(it) }),
            )
        }
    }

    @Test
    fun theCountdownToNetzGoesOnToTheNextOne() {
        val app = TestApp("2026-12-29T07:00")
        val model = app.openAt().apply { todays.put(listOf(PlacedTile(Widget.SUNRISE_TO_THE_SECOND))) }
        val today = model.today(model.now(), brooklyn, seen = emptySet())
        val netz = (today.tiles.single().fact as SunriseToTheSecond).at
        app.clock.time = netz - 5.seconds
        onToday(model) {
            assertTrue("in 0:00:05" in texts(), "${texts()}")
            app.clock.advance(65.seconds)
            after(seconds = 65.0)
            assertTrue(texts().any { it.startsWith("in 23:59:") }, "${texts()}")
        }
    }

    @Test
    fun atNightTheHeadingIsTheNightsAndWhileShabbosIsOnItSaysWhenItEnds() {
        onToday(TestApp("2026-12-28T21:00").openAt()) { assertTrue("Monday night" in texts(), "${texts()}") }
        onToday(TestApp(EARLY_TZEIS).openAt(by = Authority.BAAL_HATANYA)) {
            assertTrue(string(Res.string.shabbos_ends, "5:26\u00A0PM") in texts(), "${texts()}")
        }
    }

    /** The banner has the next zman of the moment he comes back, not of when he left. */
    @Test
    fun whenHeComesBackTheBannerIsOfThatMoment() {
        val app = TestApp()
        val model = app.openAt()
        onToday(model) {
            assertEquals("Chatzos", leads())
            app.comesBack(model, 100.minutes)
            render()
            assertEquals("Shkiah", leads())
        }
    }

    /** How far across the page its last gold is, in px: the sun, unless a zman past it is lit. */
    private fun AppScene.sun(): Int = pixels { page -> page.pixelsOf(SkyLight.SUN).maxOf { it.x } }

    /** At 11:20 what is still ahead, from chatzos on, stands past the middle of the page and is not lit. */
    @Test
    fun theSunComesAcrossAsTheAppOpensAndStandsInItsPlaceAsHeComesBackToThePage() {
        val app = TestApp()
        val model = app.openAt()
        onToday(model) {
            render()
            val there = sun()
            assertTrue(there < TestWindow.PHONE.width / 2, "$there")
            model.selectTab(LuachTab.ZMANIM)
            render()
            model.selectTab(LuachTab.TODAY)
            render(frames = 1)
            assertEquals(there, sun())
            app.comesBack(model, 1.minutes)
            render(frames = 1)
            assertTrue(sun() < there / 2, "it starts again from the horizon: ${sun()} of $there")
        }
    }

    @Test
    fun withLessMotionTheSunIsInItsPlaceAtOnce() {
        val app = TestApp().apply { phone.reduceMotion = true }
        val model = app.openAt()
        drawingApp(content = { LuachApp(model) }) {
            render(frames = 0)
            val first = sun()
            render()
            assertEquals(sun(), first)
        }
    }

    @Test
    fun whereAnotherPictureLeadsTheSkyOpensOnceHeGoesToTheArc() =
        onToday(TestApp("2027-01-21T18:40").openAt()) {
            act(string(Res.string.kiddush_levana_last), "Chatzos halaylah")

            fun besideTheMoon() =
                pixels { page ->
                    val edge = page.pixelsOf(SkyLight.MOON).maxBy { it.x }
                    page.getColor(edge.x + IN_THE_GLOW, edge.y)
                }
            val glowing = besideTheMoon()
            render()
            assertNotEquals(besideTheMoon(), glowing, "it had come to rest before he saw it")
        }

    @Test
    fun theScreenStaysOnOnlyUntilHeLeavesThePage() =
        onToday {
            val staysOn = string(Res.string.today_stay_on)
            val options = string(Res.string.today_options)
            tapInPullDown(options, staysOn)
            assertTrue(isOn(staysOn))
            assertTrue(keepsScreenOn())
            model.selectTab(LuachTab.ZMANIM)
            render()
            model.selectTab(LuachTab.TODAY)
            render()
            if (staysOn !in icons()) tapIcon(options)
            assertFalse(isOn(staysOn))
            assertFalse(keepsScreenOn())
        }

    @Test
    fun thePullDownIsHintedOnlyWhileNoCardIsNew() {
        fun hintsAt(time: String): Boolean {
            val model = TestApp(time).openAt()
            onToday(model) { repeat(3) { after(seconds = 2.0) } }
            return model.hint(LuachSetting.TODAY_STRIP_HINTED) == null
        }
        assertTrue(hintsAt("2026-12-28T11:20"))
        assertFalse(hintsAt("2027-05-16T21:40"))
    }

    @Test
    fun aSmallTileIsNotOfferedAFullName() =
        onScreen(model.apply { selectTab(LuachTab.SETTINGS) }) {
            tap(string(Res.string.settings_home))
            assertTrue(string(Res.string.tile_shows_name) in texts())
            tap(string(Res.string.tile_size_small))
            assertFalse(string(Res.string.tile_shows_name) in texts())
        }

    @Test
    fun whereTheSunDoesNotSetWhatHeSharesSaysWhyATimeIsMissing() {
        val app = TestApp("2026-06-21T13:00")
        onToday(app.openAt(tromso)) {
            tapInPullDown(string(Res.string.today_options), string(Res.string.today_share))
            val shared = assertNotNull(app.phone.shared)
            assertTrue("Shkiah: ${string(ZmanimRes.string.sun_never_sets)}" in shared, shared)
        }
    }

    @Test
    fun heSharesTheDaysTimes() {
        val app = TestApp()
        onToday(app.openAt()) {
            tapInPullDown(string(Res.string.today_options), string(Res.string.today_share))
            val lines = assertNotNull(app.phone.shared).lines()
            assertEquals("Monday, Dec\u00A028 · 18\u00A0Teves · Brooklyn, NY", lines.first())
            assertTrue("Shkiah: 4:36\u00A0PM · At sea level" in lines, "$lines")
            assertTrue(lines.any { it.startsWith("Sof zman Krias Shema: 9:38\u00A0AM · ") }, "$lines")
        }
    }

    @Test
    fun aNewCardIsNamedOnceAndNotAgainOnceHeKnowsOfIt() {
        val app = TestApp("2027-05-16T21:40")
        val levana = string(Res.string.kiddush_levana)
        onToday(app.openAt()) {
            assertFalse(levana in texts(), "${texts()}")
            after(seconds = 3.6)
            assertTrue(levana in texts(), "${texts()}")
            after(seconds = 4.0)
            assertFalse(levana in texts(), "it goes once it was read")
        }
        onToday(app.open()) {
            after(seconds = 3.6)
            assertFalse(levana in texts(), "${texts()}")
        }
    }

    @Test
    fun heChoosesHowHisTilesLookAndThatNothingFades() =
        onScreen(model.apply { selectTab(LuachTab.SETTINGS) }) {
            tap(string(Res.string.settings_home))
            tap(string(Res.string.tile_size_list))
            tap(string(Res.string.tile_shows_icon))
            assertTrue(isChosen(string(Res.string.tile_size_list)))
            goBack()
            assertEquals(TileSize.LIST to TileShows.ICON, model.todays.size to model.todays.shows)
            tap(string(DiagnosticsRes.string.settings_advanced))
            tap(string(Res.string.tiles_fade))
            assertFalse(model.todays.fades)
        }

    private companion object {
        /** A little over the time Android asks for before a touch is a hold. */
        val HELD = 600.milliseconds
        const val WIDER_THAN_A_PAGE = 10_000
        const val FRAMES_OF_A_GLIDE = 20

        /** In px: clear of the pin and the bin, and over the bar of tabs. */
        const val EDGE = 30f
        const val SCROLLED = 200f

        /** In px: enough to move a card, and too little to go to the next. */
        const val A_LITTLE = 60f
        const val PAST_THE_TABS = 100f

        /** In px from the moon's edge, where its glow is still strong. */
        const val IN_THE_GLOW = 6

        /** Of the tiles he starts with, those still ahead at 11:20 and the first of those that passed. */
        val TILES = listOf("Plag", "Shkiah", "Tzeis", "Tefillah")
    }
}
