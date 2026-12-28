package app.fortyseah.luach.ui.model

import app.fortyseah.luach.ui.TestApp
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.zmanim.LuachZman.LATEST_SHEMA
import app.fortyseah.zmanim.LuachZman.MIDDAY
import app.fortyseah.zmanim.LuachZman.PLAG_HAMINCHA
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.Widget.PARSHA
import app.fortyseah.zmanim.Zman.NIGHTFALL
import app.fortyseah.zmanim.Zman.SUNRISE
import app.fortyseah.zmanim.Zman.SUNSET
import kotlin.test.Test
import kotlin.test.assertEquals

class TileOrderTest {
    private val his = tiles(SUNRISE, MIDDAY, SUNSET, pinned = listOf(PARSHA, NIGHTFALL, LATEST_SHEMA))

    private fun tiles(
        vararg following: Tile,
        pinned: List<Tile> = emptyList(),
    ) = pinned.map { PlacedTile(it, isPinned = true) } + following.map(::PlacedTile)

    @Test
    fun onePinnedGoesToTheTopWhetherHeHadItOrNot() {
        assertEquals(
            tiles(SUNRISE, SUNSET, pinned = listOf(MIDDAY, PARSHA, NIGHTFALL, LATEST_SHEMA)),
            his.pinned(MIDDAY),
        )
        assertEquals(listOf(PLAG_HAMINCHA) + his.map { it.tile }, his.pinned(PLAG_HAMINCHA).map { it.tile })
    }

    @Test
    fun oneThatFollowsTheDayAgainLeavesTheOthersPinned() =
        assertEquals(
            tiles(SUNRISE, MIDDAY, SUNSET, NIGHTFALL, pinned = listOf(PARSHA, LATEST_SHEMA)),
            his.following(NIGHTFALL),
        )

    @Test
    fun oneDroppedOnAPinnedTileTakesItsPlaceFromAboveAndFromBelow() {
        val (first, second, third) = listOf(PARSHA, NIGHTFALL, LATEST_SHEMA)
        val following = arrayOf<Tile>(SUNRISE, MIDDAY, SUNSET)
        assertEquals(tiles(*following, pinned = listOf(second, first, third)), his.placedOn(first, second))
        assertEquals(tiles(*following, pinned = listOf(first, third, second)), his.placedOn(third, second))
        assertEquals(
            tiles(SUNRISE, MIDDAY, pinned = listOf(first, SUNSET, second, third)),
            his.placedOn(SUNSET, second),
        )
    }

    @Test
    fun oneDroppedOnATileThatFollowsTheDayStaysAfterThePinned() =
        assertEquals(
            tiles(SUNRISE, MIDDAY, pinned = listOf(PARSHA, NIGHTFALL, LATEST_SHEMA, SUNSET)),
            his.placedOn(SUNSET, SUNRISE),
        )

    private fun arranged(
        settled: Boolean,
        rearranged: Boolean = true,
    ) = with(TestApp().openAt()) {
        todays.put(StartingToday.TILES.pinned(SUNSET) + PlacedTile(PARSHA))
        today(now(), brooklyn)
            .tiles
            .arranged(rearranged, settled)
            .map { it.placed.tile.key }
    }

    /** At 11:20 netz, shema and tefillah are over, and chatzos is on the banner instead. */
    @Test
    fun whatHasPassedIsAtTheFootTheLatestFirstAndAtFirstTheLatestIsOnTop() {
        val ahead = listOf("plag-hamincha", "nightfall", "midnight", "parsha")
        val passed = listOf("latest-shacharis", "latest-shema", "sunrise")
        assertEquals(listOf("sunset") + ahead + passed, arranged(settled = true))
        assertEquals(listOf("sunset") + passed.take(1) + ahead + passed.drop(1), arranged(settled = false))
        assertEquals(listOf("sunset") + passed.reversed() + ahead, arranged(settled = true, rearranged = false))
    }
}
