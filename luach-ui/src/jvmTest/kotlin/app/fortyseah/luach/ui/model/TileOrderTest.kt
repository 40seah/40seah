package app.fortyseah.luach.ui.model

import app.fortyseah.luach.ui.TestApp
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.zmanim.LuachZman.MIDDAY
import app.fortyseah.zmanim.LuachZman.MISHEYAKIR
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
    private val page = listOf<Tile>(PARSHA, SUNRISE, NIGHTFALL, SUNSET)

    private fun tiles(
        vararg order: Tile,
        pinned: Set<Tile> = setOf(PARSHA, NIGHTFALL),
    ) = order.map { PlacedTile(it, isPinned = it in pinned) }

    private val his = tiles(PARSHA, SUNRISE, NIGHTFALL, SUNSET)

    @Test
    fun onePinnedGoesToTheTopWhetherHeHadItOrNot() {
        val pinned = setOf<Tile>(PARSHA, NIGHTFALL)
        assertEquals(tiles(SUNSET, PARSHA, SUNRISE, NIGHTFALL, pinned = pinned + SUNSET), his.pinned(SUNSET))
        assertEquals(tiles(MIDDAY, *page.toTypedArray(), pinned = pinned + MIDDAY), his.pinned(MIDDAY))
    }

    @Test
    fun oneThatFollowsTheDayAgainLeavesTheOthersWhereTheyAre() =
        assertEquals(tiles(PARSHA, SUNRISE, NIGHTFALL, SUNSET, pinned = setOf(NIGHTFALL)), his.following(PARSHA))

    @Test
    fun oneDroppedOnAnotherTakesItsPlaceFromAboveAndFromBelowAndStays() {
        val all = setOf<Tile>(PARSHA, NIGHTFALL, SUNSET)
        assertEquals(tiles(SUNRISE, NIGHTFALL, PARSHA, SUNSET), his.placedOn(PARSHA, NIGHTFALL))
        assertEquals(tiles(PARSHA, SUNSET, SUNRISE, NIGHTFALL, pinned = all), his.placedOn(SUNSET, SUNRISE))
        assertEquals(
            tiles(PARSHA, MIDDAY, SUNRISE, NIGHTFALL, SUNSET, pinned = setOf(PARSHA, MIDDAY, NIGHTFALL)),
            his.placedOn(MIDDAY, SUNRISE),
        )
    }

    @Test
    fun whatIsNotOnThePageGoesAfterWhatIs() =
        assertEquals(
            tiles(SUNSET, NIGHTFALL, SUNRISE, PARSHA),
            his.inOrderOf(listOf(SUNSET, NIGHTFALL, SUNRISE)),
        )

    private fun arranged(
        kept: List<PlacedTile>,
        rearranged: Boolean = true,
    ) = with(TestApp().openAt()) {
        todays.put(kept)
        today(now(), brooklyn, todays.seen)
            .tiles
            .arranged(kept, rearranged)
            .map { it.placed.tile.key }
    }

    /** At 11:20 netz, shema and tefillah are over. */
    @Test
    fun whatHasPassedIsAtTheFootTheLatestFirst() {
        val kept = StartingToday.TILES.pinned(SUNSET) + PlacedTile(PARSHA)
        val ahead = listOf("midday", "plag-hamincha", "nightfall", "midnight", "parsha")
        val passed = listOf("latest-shacharis", "latest-shema", "sunrise")
        assertEquals(listOf("sunset") + ahead + passed, arranged(kept))
        assertEquals(
            listOf("sunset") + passed.reversed() + ahead,
            arranged(kept, rearranged = false),
        )
    }

    @Test
    fun aPinnedTileKeepsItsPlaceWhateverTheDayDoesAroundIt() {
        val pinned = setOf<Tile>(SUNRISE, PARSHA)
        val kept = tiles(NIGHTFALL, SUNRISE, SUNSET, PARSHA, PLAG_HAMINCHA, pinned = pinned)
        assertEquals(
            listOf("plag-hamincha", "sunrise", "sunset", "parsha", "nightfall"),
            arranged(kept),
        )
        // One that is off the page leaves no gap, and does not move another.
        assertEquals(
            listOf("plag-hamincha", "sunrise", "sunset", "parsha"),
            arranged(tiles(MISHEYAKIR, SUNRISE, SUNSET, PARSHA, PLAG_HAMINCHA, pinned = pinned)),
        )
    }
}
