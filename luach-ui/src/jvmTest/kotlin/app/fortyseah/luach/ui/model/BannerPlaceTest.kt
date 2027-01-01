package app.fortyseah.luach.ui.model

import app.fortyseah.luach.ui.TestApp
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.Chanukah
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.ShabbosMevorchim
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.VeseinTalUmatar
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which card Today's banner is on when he comes back, by the one he left it on. */
class BannerPlaceTest {
    private fun today(now: String): Today = with(TestApp(now).openAt()) { today(now(), brooklyn, seen = emptySet()) }

    /** Which card leads at [then], and which one he is on, having [left] the banner on another at [before]. */
    private fun leadsAndIsOn(
        left: KClass<out Matter>,
        before: String,
        then: String,
    ): Pair<KClass<out Matter>, KClass<out Matter>> {
        val place = today(before).run { placeAt(cards.indexOfFirst { left.isInstance(it.matter) }) }
        return with(today(then)) { cards[leader].matter::class to cards[pageFrom(place)].matter::class }
    }

    @Test
    fun heComesBackToHisOwnCardHoweverLongHeWasAwayThatDay() =
        assertEquals(
            OmerCount::class to KiddushLevana::class,
            leadsAndIsOn(KiddushLevana::class, "2027-05-16T21:40", "2027-05-17T01:30"),
        )

    @Test
    fun theOneThatLeadsIsBackOnANewDayAndOnceHisCardIsOver() {
        for (then in listOf("2027-05-17T21:40", "2027-05-17T11:00")) {
            val (leads, isOn) = leadsAndIsOn(KiddushLevana::class, "2027-05-16T21:40", then)
            assertEquals(leads, isOn, then)
        }
    }

    /** At night the count leads, and by day, though its card is still there, the next zman does. */
    @Test
    fun heWhoWasOnTheOneThatLedIsOnTheOneThatDoesNow() =
        assertEquals(
            NextZman::class to NextZman::class,
            leadsAndIsOn(OmerCount::class, "2027-05-16T21:40", "2027-05-17T11:00"),
        )

    @Test
    fun anotherThatTakesTheLeadTakesHimFromHisCard() =
        assertEquals(
            Chanukah::class to Chanukah::class,
            leadsAndIsOn(VeseinTalUmatar::class, "2026-12-06T11:00", "2026-12-06T16:30"),
        )

    /** Once the candles are lit, the next zman leads only because nothing else does. */
    @Test
    fun whatLedAndIsOverLeavesHimOnHisCard() {
        assertEquals(
            NextZman::class to ShabbosMevorchim::class,
            leadsAndIsOn(ShabbosMevorchim::class, "2027-01-01T13:09", "2027-01-01T16:30"),
        )
        assertEquals(
            NextZman::class to NextZman::class,
            leadsAndIsOn(Candles::class, "2027-01-01T13:09", "2027-01-01T16:30"),
        )
    }
}
