package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.res.add
import app.fortyseah.design.res.remove
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.tile_follow
import app.fortyseah.luach.ui.res.tile_pin
import app.fortyseah.luach.ui.res.tile_rambam_3
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.res.today_share
import app.fortyseah.luach.ui.res.today_stay_on
import app.fortyseah.luach.ui.today.TodayBanner
import app.fortyseah.luach.ui.today.TodayTab
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.finger
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesThatCan
import app.fortyseah.screenkit.perform
import app.fortyseah.screenkit.performNamed
import app.fortyseah.screenkit.scrollDownBy
import app.fortyseah.screenkit.scrollPageBy
import app.fortyseah.screenkit.scrollToFoot
import app.fortyseah.screenkit.scrollers
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.testing.EARLY_TZEIS
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.Limud
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.Zman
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
class TodayScreenshotTest : LuachScreenshots() {
    @Test
    fun todayDrawsOnEverySampleDay() =
        inEveryLanguage { suffix, rtl ->
            DAYS.forEach { (name, now) -> page("today-$name-$suffix", rtl, model(now)) }
            page("today-far-north-$suffix", rtl, TestApp("2026-06-21T07:00").openAt(tromso))
            page(
                "today-fast-without-end-$suffix",
                rtl,
                TestApp("2026-12-20T07:00").openAt(tromso, Authority.ATERET_TORAH),
            )
            page("today-shabbos-is-on-$suffix", rtl, TestApp(EARLY_TZEIS).openAt(by = Authority.BAAL_HATANYA))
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
                    "$card".lowercase() to named(model(), page = showing(card))
                },
        )

    /** What comes up over the page: a new card's name, a held tile's two places, Undo, and the sheets; and long tiles. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun whatComesUpOverThePageIsWholeAtEveryTextSizeAndOnTheSmallestPhone() =
        inEveryLanguage { suffix, rtl ->
            (FONT_SCALES.map { TestWindow.PHONE to it } + (TestWindow.TINY to 1f)).forEach { (window, fontScale) ->
                val waits = UnconfinedTestDispatcher()

                fun whole(
                    name: String,
                    model: LuachModel = model(),
                    check: (ImageComposeScene) -> Unit = {},
                    open: (ImageComposeScene) -> Long,
                ) = drawnWhole(
                    "today-$name-${window.name.lowercase()}-x${fontScale.toInt()}-$suffix",
                    window,
                    rtl,
                    fontScale,
                    waits = waits,
                    open = open,
                    check = check,
                ) { LuachApp(model, dark = window == TestWindow.TINY) }

                whole("hint", model(DAYS.getValue("omer"))) {
                    val opened = it.settle(0)
                    waits.advance(4.seconds)
                    // The cards slide to both sides and back.
                    it.settle(it.settle(opened))
                }
                whole(
                    "pulled-down",
                    check = { scene ->
                        fun across(name: StringResource) = scene.nodeNamed(string(name)).positionInRoot.x
                        val others = listOf(Res.string.today_stay_on, Res.string.today_share).map(::across)
                        val bell = across(Res.string.alerts)
                        val isAcross = others.all { if (rtl) bell > it else bell < it }
                        assertTrue(isAcross, "the bell is across from the other icons in $suffix")
                    },
                ) { it.settle(it.tapOn(it.nodeNamed(string(Res.string.today_options)), it.settle(0))) }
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

                whole("add") { risen(it, it.tapText(string(DesignRes.string.add), it.settle(0))) }
                whole("add-learning") {
                    val risen = risen(it, it.tapText(string(DesignRes.string.add), it.settle(0)))
                    // The page under the sheet is larger, so the sheet's own list is asked to scroll.
                    it
                        .nodeShowing(string(Res.string.tile_rambam_3))
                        .scrollers(SemanticsProperties.VerticalScrollAxisRange)
                        .first()
                        .scrollDownBy(Float.MAX_VALUE)
                    it.settle(risen)
                }
                whole("learning", model(LONG_LEARNING).apply { todays.put(Limud.entries.map(::PlacedTile)) }) {
                    val opened = it.settle(0)
                    it.scrollToFoot()
                    it.settle(opened)
                }

                fun sheet(
                    name: String,
                    zman: DayZman,
                    alerts: List<Alert> = emptyList(),
                    open: (ImageComposeScene, Long) -> Long = { _, risen -> risen },
                ) = whole(
                    "sheet-$name",
                    model().apply {
                        alerts.forEach(this.alerts::save)
                        openZman = zman to brooklyn.dateOf(now())
                    },
                    check = { timesAtTheEnd("sheet-$name-x$fontScale-$suffix", it) },
                ) { open(it, risen(it, it.settle(0))) }
                sheet("caution", LuachZman.LATEST_SHEMA)
                sheet("ahead", LuachZman.PLAG_HAMINCHA)
                sheet("one-way", Zman.SUNRISE)
                val shkiah = Alert("a", AlertOf.OfZman(Zman.SUNSET), 20)
                sheet("alerts", Zman.SUNSET, listOf(shkiah, shkiah.copy("b", minutes = 0, isOn = false)))
                sheet("opened", LuachZman.LATEST_SHACHARIS) { it, risen ->
                    it.nodeNamed(string(ZmanimRes.string.zman_earlier_shitos)).perform(SemanticsActions.OnClick)
                    val opened = it.settle(risen)
                    // On the smallest phone the other fold is under what shows of the sheet.
                    it.nodesThatCan(SemanticsActions.Expand).last().perform(SemanticsActions.Expand)
                    it.settle(opened)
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
                    val cards =
                        today.cards.map {
                            it.copy(level = if (it == shown) CardLevel.LEADS else CardLevel.QUIET)
                        }
                    val alone = today.copy(cards = cards)
                    "$name-${shown.matter::class.simpleName!!.lowercase()}" to
                        named(model) {
                            Column(Modifier.scrollingPage()) {
                                TodayBanner(
                                    alone,
                                    brooklyn,
                                    model.shitos.chanukah,
                                    rememberPagerState(alone.leader) { cards.size },
                                    model.now(),
                                    {},
                                ) { null }
                            }
                        }
                }
            }
        assertEquals(Matter::class.java.permittedSubclasses.toSet(), kinds, "no kind of card is left out")
        return cards.toMap()
    }

    /** The whole of Today for [model]. */
    private fun page(
        name: String,
        rtl: Boolean,
        model: LuachModel,
    ) = app(name, rtl, model, WHOLE_PAGE)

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
                (Widget.entries - Widget.DAY_BAR + Limud.entries + Zman.CANDLE_LIGHTING + LuachZman.MISHEYAKIR)
                    .map(::PlacedTile)
    }
}
