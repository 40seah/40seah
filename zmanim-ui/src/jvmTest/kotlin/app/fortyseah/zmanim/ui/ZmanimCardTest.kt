package app.fortyseah.zmanim.ui

import app.fortyseah.design.text.timeText
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.everyShita
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.instantIn
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.model.zmanimDay
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.zmanim_this_friday
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What the cards of the zmanim settings say, against the Zmanim page of the same day. */
class ZmanimCardTest {
    private val rows = zmanimDay(friday, brooklyn, startingClock, everyShita).rows

    private fun card(
        key: String,
        clock: HalachicClock = startingClock,
        now: Instant = fridayNoon,
    ): List<String> = textsDrawn { ZmanimCard(key, clock.rules, everyShita, brooklyn, now, null, {}, { _, _ -> }) }

    @Test
    fun aCalendarTimesCardSaysTheMinuteThePageDoes() =
        listOf(
            Triple(CalendarTime.NIGHTFALL, Zman.NIGHTFALL, Res.string.zmanim_tonight),
            Triple(CalendarTime.CANDLE_LIGHTING, Zman.CANDLE_LIGHTING, Res.string.zmanim_this_friday),
        ).forEach { (time, zman, note) ->
            val at = rows.single { it.title == zman.title }.at!!
            val said = string(note, composed { keep -> keep(timeText(at, brooklyn.timeZone)) })
            assertTrue(said in card(time.key), "$said in ${card(time.key)}")
        }

    @Test
    fun aTimeMovedToNightfallGoesByTheNightfallThatIsSet() {
        // Seven days after the molad of Nissan 5787 is by day, so Kiddush Levana begins at Chabad's nightfall.
        val date = LocalDate(2027, 4, 13)
        val moon = LuachZman.EARLIEST_KIDDUSH_LEVANA
        val rows = zmanimDay(date, brooklyn, chabadClock, everyShita).rows
        val at = checkNotNull(rows.single { it.title == moon.title }.at)
        assertEquals(rows.single { it.title == Zman.NIGHTFALL.title }.at, at)
        val said = composed { keep -> keep(timeText(at, brooklyn.timeZone)) }
        val card = card(ZmanimTable.key(moon), chabadClock, date.atTime(12, 0).instantIn(brooklyn.timeZone))
        assertTrue(said in card, "$said in $card")
    }

    @Test
    fun aTimeOnlyToBeStricterSaysSoWhereItIsChosenAndWhereItIsRead() {
        val warning = string(Res.string.shita_only_stricter)

        fun warnings(texts: List<String>) = texts.count { warning in it }
        listOf(LuachZman.PLAG_HAMINCHA, LuachZman.MINCHA_GEDOLAH).forEach { zman ->
            assertEquals(1, warnings(card(ZmanimTable.key(zman))), "the card of $zman")
        }
        assertEquals(2, warnings(textsDrawn { Page(friday, full = true) }))
    }
}
