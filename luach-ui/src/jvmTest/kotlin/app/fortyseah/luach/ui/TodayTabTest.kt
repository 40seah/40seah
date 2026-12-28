package app.fortyseah.luach.ui

import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.res.remove
import app.fortyseah.diagnostics.res.settings_advanced
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.card_next
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.res.settings_home
import app.fortyseah.luach.ui.res.tile_add
import app.fortyseah.luach.ui.res.tile_add_off
import app.fortyseah.luach.ui.res.tile_add_title
import app.fortyseah.luach.ui.res.tile_added
import app.fortyseah.luach.ui.res.tile_follow
import app.fortyseah.luach.ui.res.tile_move_down
import app.fortyseah.luach.ui.res.tile_pin
import app.fortyseah.luach.ui.res.tile_pinned
import app.fortyseah.luach.ui.res.tile_removed
import app.fortyseah.luach.ui.res.tile_shows_icon
import app.fortyseah.luach.ui.res.tile_size_list
import app.fortyseah.luach.ui.res.tile_stays
import app.fortyseah.luach.ui.res.tiles_fade
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.res.today_share
import app.fortyseah.luach.ui.res.undo
import app.fortyseah.luach.ui.res.zman_may_lead
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.string
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.Zman
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes

/** Today on screen, worked by a finger and by a screen reader. */
@OptIn(ExperimentalCoroutinesApi::class)
class TodayTabTest : ScreenshotTests(::luachPalette) {
    /** At 11:20 netz, shema and tefillah are over, and chatzos is next. */
    private val model = TestApp().openAt()
    private val waits = UnconfinedTestDispatcher()

    private val plagPinned = StartingToday.TILES.map { it.copy(isPinned = it.tile == LuachZman.PLAG_HAMINCHA) }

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

    /** The zman on the banner. */
    private fun AppScene.leads() = texts().let { it[it.indexOf(string(Res.string.card_next)) + 1] }

    private fun pinned(): List<Tile> =
        model.todays.tiles
            .filter { it.isPinned }
            .map { it.tile }

    @Test
    fun aTapOnTheBannerOpensItsZmansSheetAndATileItsOwn() =
        onToday {
            tapFirst("Chatzos")
            assertEquals(LuachZman.MIDDAY, assertNotNull(model.openZman).first)
            pressBack()
            render()
            assertEquals(null, model.openZman)
            tap("Plag")
            assertEquals(LuachZman.PLAG_HAMINCHA, assertNotNull(model.openZman).first)
        }

    @Test
    fun theOtherCardsAreGoneToByNameAndKiddushLevanaOpensItsNightOnTheLuachTab() {
        val model = TestApp("2027-05-16T21:40").openAt()
        val levana = string(Res.string.kiddush_levana)
        onToday(model) {
            act(string(Res.string.omer_count), levana)
            tapFirst(levana)
            assertEquals(LuachTab.LUACH, model.tab)
            assertEquals(LocalDate(2027, 5, 16), model.luachDay)
        }
    }

    @Test
    fun aZmanHeDoesNotLetTakeTheBannerIsPassedOver() =
        onToday {
            assertEquals("Chatzos", leads())
            tap("Chatzos")
            tap(string(Res.string.zman_may_lead))
            pressBack()
            render()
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

    @Test
    fun aShortTouchMovesNothing() =
        onToday {
            val before = model.todays.tiles
            tap("Plag")
            pressBack()
            render()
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

    @Test
    fun whatHasPassedGoesToTheFootAFewMomentsAfterTheAppOpens() =
        onToday {
            assertEquals(listOf("Tefillah", "Plag", "Shema"), inOrder("Shema", "Plag", "Tefillah"))
            after(seconds = 3.0)
            assertEquals(listOf("Plag", "Tefillah", "Shema"), inOrder("Shema", "Plag", "Tefillah"))
        }

    @Test
    fun whatHeAddsIsAtTheTopAndAZmanThatIsOffOpensItsShitosFirst() =
        onToday {
            tap(string(Res.string.tile_add))
            assertTrue(string(Res.string.tile_add_title) in texts())
            assertFalse("Shkiah" in texts().takeLastWhile { it != string(Res.string.tile_add_title) }, "he has it")
            tap("Alos hashachar")
            assertEquals(listOf<Tile>(LuachZman.DAWN), pinned())
            assertTrue(string(Res.string.tile_added, "Alos hashachar") in texts(), "${texts()}")

            tap(string(Res.string.tile_add))
            assertTrue(string(Res.string.tile_add_off) in texts(), "${texts()}")
            tap("Misheyakir")
            assertEquals(LuachPage.OfZman("zman.misheyakir"), model.pages.pages.last())
            assertEquals(listOf<Tile>(LuachZman.DAWN), pinned(), "not before he has picked one")
        }

    @Test
    fun heSharesTheDaysTimes() {
        val app = TestApp()
        onToday(app.openAt()) {
            tapInPullDown(string(Res.string.today_options), string(Res.string.today_share))
            val lines = assertNotNull(app.phone.shared).lines()
            assertEquals("Monday, Dec 28 · 18 Teves · Brooklyn, NY", lines.first())
            assertTrue("Shkiah: 4:36 PM · At sea level" in lines, "$lines")
            assertTrue(lines.any { it.startsWith("Sof zman Krias Shema: 9:38 AM · ") }, "$lines")
        }
    }

    @Test
    fun aNewCardIsNamedOnceAndNotAgainWhenHeComesBack() {
        val app = TestApp("2027-05-16T21:40")
        val model = app.openAt()
        // The name alone, not the title of its card, which the pager may keep beside the one on show.
        val levana = string(Res.string.kiddush_levana)
        val named = { shown: List<String> -> shown.count { it == levana } }
        onToday(model) {
            val before = named(texts())
            after(seconds = 1.6)
            assertEquals(before + 1, named(texts()), "${texts()}")
            after(seconds = 4.0)
            assertEquals(before, named(texts()), "it goes once it was read")
            app.clock.advance(1.hours)
            model.returnToApp()
            render()
            after(seconds = 1.6)
            assertEquals(before, named(texts()), "he knows of it")
        }
    }

    @Test
    fun heChoosesHowHisTilesLookAndThatNothingFades() =
        onScreen(model.apply { selectTab(LuachTab.SETTINGS) }) {
            tap(string(Res.string.settings_home))
            tap(string(Res.string.tile_size_list))
            tap(string(Res.string.tile_shows_icon))
            assertTrue(isChosen(string(Res.string.tile_size_list)))
            pressBack()
            render()
            assertEquals(TileSize.LIST to TileShows.ICON, model.todays.size to model.todays.shows)
            tap(string(DiagnosticsRes.string.settings_advanced))
            tap(string(Res.string.tiles_fade))
            assertFalse(model.todays.fades)
        }

    private companion object {
        /** A little over the time Android asks for before a touch is a hold. */
        val HELD = 600.milliseconds
        const val WIDER_THAN_A_PAGE = 10_000
    }
}
