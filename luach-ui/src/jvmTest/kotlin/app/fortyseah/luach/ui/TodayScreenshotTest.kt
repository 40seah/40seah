package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.res.add
import app.fortyseah.design.res.remove
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.tile_follow
import app.fortyseah.luach.ui.res.tile_pin
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.today.TodayBanner
import app.fortyseah.luach.ui.today.TodayTab
import app.fortyseah.places.Place
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.finger
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.performNamed
import app.fortyseah.screenkit.scrollPageBy
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ui.res.show
import app.fortyseah.zmanim.ui.res.zman_earlier_shitos
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** Today on the design's sample days, and each kind of card the banner has. */
class TodayScreenshotTest : ScreenshotTests(::luachPalette) {
    @Test
    fun todayDrawsOnEverySampleDay() =
        inEveryLanguage { suffix, rtl ->
            DAYS.forEach { (name, now) -> page("today-$name-$suffix", rtl, model(now)) }
            page("today-far-north-$suffix", rtl, TestApp("2026-06-21T07:00").openAt(tromso))
            page("today-fast-without-end-$suffix", rtl, by(Authority.ATERET_TORAH, "2026-12-20T07:00", tromso))
            page("today-shabbos-is-on-$suffix", rtl, by(Authority.BAAL_HATANYA, "2027-01-02T17:15"))
            page("today-zmanim-caution-$suffix", rtl, model().apply { selectTab(LuachTab.ZMANIM) })
        }

    @Test
    fun hisTilesDrawInEverySizeAndLook() =
        inEveryLanguage { suffix, rtl ->
            TileSize.entries.forEach { size ->
                TileShows.entries.forEach { shows ->
                    page("today-tiles-${size.key}-${shows.key}-$suffix", rtl, everything(size, shows))
                }
            }
        }

    @Test
    fun everyCardIsWholeInEveryWindow() = wholeInEveryWindow("banner", cards())

    /** Each size of tile, all the tiles there are, and the sheets over the page. */
    @Test
    fun theWholePageIsWholeInEveryWindow() =
        wholeInEveryWindow(
            "today",
            TileSize.entries.associate { size ->
                size.key to named(everything(size, TileShows.FULL_NAME)) { TodayTab(it, brooklyn, it.now(), Modifier) }
            } +
                listOf(LuachPage.Card.HOME_PAGE, LuachPage.Card.ADVANCED).associate { card ->
                    "$card".lowercase() to named(model()) { CardOf(card, it, brooklyn, it.now()) }
                },
        )

    /** What comes up over the page: a new card's name, a held tile's two places, Undo, and the sheets. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun whatComesUpOverThePageIsWholeAtEveryTextSizeAndOnTheSmallestPhone() =
        inEveryLanguage { suffix, rtl ->
            (FONT_SCALES.map { TestWindow.PHONE to it } + (TestWindow.TINY to 1f)).forEach { (window, fontScale) ->
                val waits = UnconfinedTestDispatcher()

                fun whole(
                    name: String,
                    model: LuachModel = model(),
                    open: (ImageComposeScene) -> Long,
                ) = drawnWhole(
                    "today-$name-${window.name.lowercase()}-x${fontScale.toInt()}-$suffix",
                    window,
                    rtl,
                    fontScale,
                    waits = waits,
                    open = open,
                ) { LuachApp(model, dark = window == TestWindow.TINY) }

                whole("hint", model(DAYS.getValue("omer"))) {
                    val opened = it.settle(0)
                    waits.advance(2.seconds)
                    // The cards slide to both sides and back.
                    it.settle(it.settle(opened))
                }
                val pinned = model().apply { todays.put(EVERYTHING.take(2)) }
                whole("held", pinned) {
                    val opened = it.settle(0)

                    fun tile() =
                        it.nodesThatCan(SemanticsActions.OnClick).last { node -> node.offers(Res.string.tile_follow) }
                    // On the smallest phone it is under what shows of the page.
                    it.scrollPageBy(tile().positionInRoot.y - window.height / 2)
                    val still = it.settle(opened)
                    it.finger(PointerEventType.Press, tile().boundsInRoot.center, still)
                    waits.advance(1.seconds)
                    it.settle(still).also { _ -> assertTrue(string(Res.string.tile_follow) in it.texts()) }
                }
                whole("removed") {
                    val opened = it.settle(0)
                    it
                        .nodesThatCan(SemanticsActions.OnClick)
                        .last { node -> node.offers(Res.string.tile_pin) }
                        .performNamed(string(DesignRes.string.remove))
                    it.settle(opened)
                }

                fun risen(
                    scene: ImageComposeScene,
                    time: Long,
                ): Long {
                    // Only a sheet's handle can also send it away. A short sheet is whole as it is.
                    val handle = scene.nodesThatCan(SemanticsActions.Dismiss).single()
                    if (SemanticsActions.Expand in handle.config) handle.perform(SemanticsActions.Expand)
                    return scene.settle(time)
                }
                whole("add") { risen(it, it.tapText(string(DesignRes.string.add), it.settle(0))) }

                fun sheet(zman: DayZman) = model().apply { openZman = zman to brooklyn.dateOf(now()) }
                whole("sheet-caution", sheet(LuachZman.LATEST_SHEMA)) { risen(it, it.settle(0)) }
                whole("sheet-ahead", sheet(LuachZman.PLAG_HAMINCHA)) { risen(it, it.settle(0)) }
                whole("sheet-one-way", sheet(Zman.SUNRISE)) { risen(it, it.settle(0)) }
                whole("sheet-opened", sheet(LuachZman.LATEST_SHACHARIS)) {
                    val risen = risen(it, it.settle(0))
                    val earlier = it.nodeNamed(string(ZmanimRes.string.zman_earlier_shitos))
                    it.tapText(string(ZmanimRes.string.show), it.settle(it.tapOn(earlier, risen)))
                }
            }
        }

    /** Whether a screen reader can do what is called [name] here. */
    private fun SemanticsNode.offers(name: StringResource) =
        config.getOrNull(SemanticsActions.CustomActions).orEmpty().any { it.label == string(name) }

    private fun everything(
        size: TileSize,
        shows: TileShows,
    ) = model().apply {
        todays.size = size
        todays.shows = shows
        todays.put(EVERYTHING)
    }

    /** Each card there is, by its kind and the day it is of. */
    private fun cards(): Map<String, @Composable () -> Unit> {
        val kinds = mutableSetOf<Class<*>>()
        val cards =
            DAYS.flatMap { (name, now) ->
                val model = model(now)
                val today = model.today(model.now(), brooklyn, seen = emptySet())
                today.cards.map { shown ->
                    kinds += shown.matter.javaClass
                    val alone =
                        today.cards.map {
                            it.copy(level = if (it == shown) CardLevel.LEADS else CardLevel.QUIET)
                        }
                    "$name-${shown.matter::class.simpleName!!.lowercase()}" to
                        named(model) {
                            Column(Modifier.scrollingPage()) {
                                TodayBanner(today.copy(cards = alone), brooklyn, model.shitos.chanukah, 0, {}) { null }
                            }
                        }
                }
            }
        assertEquals(Matter::class.java.permittedSubclasses.toSet(), kinds, "no kind of card is left out")
        return cards.toMap()
    }

    /** The whole of Today for [model], once what has passed is at its foot. */
    private fun page(
        name: String,
        rtl: Boolean,
        model: LuachModel,
    ) = lightAndDark(name, rtl, height = WHOLE_PAGE, frames = SETTLING_FRAMES) {
        LuachApp(model, dark = LocalPalette.current == luachPalette(dark = true))
    }

    private fun by(
        authority: Authority,
        now: String,
        place: Place = brooklyn,
    ) = TestApp(now).openAt(place).apply { shitos.pick(ZmanimPreset.of(authority.key)) }

    private fun model(now: String = DAYS.getValue("caution")) = TestApp(now).openAt().apply { goesByMagenAvraham() }

    private companion object {
        val DAYS =
            mapOf(
                "next-zman" to "2026-12-29T08:10",
                "caution" to "2026-12-29T09:20",
                "chametz" to "2027-04-21T09:20",
                "chametz-caution" to "2027-04-21T10:35",
                "fast-comes" to "2027-03-21T21:15",
                "fast-is-on" to "2027-03-22T11:00",
                "candles" to "2027-01-01T13:09",
                "yom-tov" to "2027-06-10T13:00",
                "chanukah" to "2026-12-07T18:30",
                "omer" to "2027-05-16T21:40",
                "kiddush-levana" to "2027-01-21T18:40",
                "vesein-tal-umatar" to "2027-12-05T14:10",
            )

        /** One of each tile, two of them pinned. */
        val EVERYTHING =
            listOf(
                PlacedTile(Widget.DAY_BAR, isPinned = true),
                PlacedTile(LuachZman.MINCHA_GEDOLAH, isPinned = true),
            ) + StartingToday.TILES +
                (Widget.entries - Widget.DAY_BAR + Zman.CANDLE_LIGHTING + LuachZman.MISHEYAKIR).map(::PlacedTile)

        /** Tall enough, in dp, for all the tiles. */
        const val WHOLE_PAGE = 1400
    }
}
