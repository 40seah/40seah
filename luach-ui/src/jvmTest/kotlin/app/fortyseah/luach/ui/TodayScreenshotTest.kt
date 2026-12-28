package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.TileSize
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.today.TodayBanner
import app.fortyseah.luach.ui.today.TodayTab
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.library
import kotlin.test.Test
import kotlin.test.assertEquals

/** Today on the design's sample days, and each kind of card the banner has. */
class TodayScreenshotTest : ScreenshotTests(::luachPalette) {
    @Test
    fun todayDrawsOnEverySampleDay() =
        inEveryLanguage { suffix, rtl ->
            DAYS.forEach { (name, now) -> page("today-$name-$suffix", rtl, model(now)) }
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
                val today = model.today(model.now(), brooklyn)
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

    /** By the Magen Avraham for Shema, which is over while the Gra's is still open. */
    private fun model(now: String = DAYS.getValue("caution")) =
        TestApp(now).openAt().apply {
            val shema = LuachZman.LATEST_SHEMA
            shitos.choose(shitos.choice(ZmanimTable.key(shema)), shema.library.of("mga-72-minutes"))
        }

    private companion object {
        val DAYS =
            mapOf(
                "next-zman" to "2026-12-29T08:10",
                "caution" to "2026-12-29T09:20",
                "chametz" to "2027-04-21T09:20",
                "fast-comes" to "2027-03-21T21:15",
                "fast-is-on" to "2027-03-22T11:00",
                "candles" to "2027-01-01T13:09",
                "yom-tov" to "2027-06-10T13:00",
                "chanukah" to "2026-12-07T18:30",
                "omer" to "2027-05-16T21:40",
                "kiddush-levana" to "2027-05-16T21:40",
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
