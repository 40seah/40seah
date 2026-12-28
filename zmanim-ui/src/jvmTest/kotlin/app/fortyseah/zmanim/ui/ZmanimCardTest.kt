package app.fortyseah.zmanim.ui

import app.fortyseah.design.text.timeText
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.everyShita
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.model.zmanimDay
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.zmanim_this_friday
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What the cards of the zmanim settings say, against the Zmanim page of the same Friday. */
class ZmanimCardTest {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val page = zmanimDay(LocalDate(2026, 12, 11), brooklyn, startingClock, everyShita)

    private fun card(key: String): List<String> =
        textsDrawn { ZmanimCard(key, startingClock.rules, everyShita, brooklyn, now, null, {}, { _, _ -> }) }

    @Test
    fun aCalendarTimesCardSaysTheMinuteThePageDoes() =
        listOf(
            Triple(CalendarTime.NIGHTFALL, Zman.NIGHTFALL, Res.string.zmanim_tonight),
            Triple(CalendarTime.CANDLE_LIGHTING, Zman.CANDLE_LIGHTING, Res.string.zmanim_this_friday),
        ).forEach { (time, zman, note) ->
            val at = page.rows.single { it.title == zman.title }.at!!
            val said = string(note, composed { keep -> keep(timeText(at, brooklyn.timeZone)) })
            assertTrue(said in card(time.key), "$said in ${card(time.key)}")
        }

    @Test
    fun aTimeOnlyToBeStricterSaysSoWhereItIsChosenAndWhereItIsRead() {
        val warning = string(Res.string.shita_only_stricter)

        fun warnings(texts: List<String>) = texts.count { warning in it }
        listOf(LuachZman.PLAG_HAMINCHA, LuachZman.MINCHA_GEDOLAH).forEach { zman ->
            assertEquals(1, warnings(card(ZmanimTable.key(zman))), "the card of $zman")
        }
        assertEquals(
            2,
            warnings(
                textsDrawn {
                    ZmanimScreen(brooklyn, page.date, 0, { page }, now, true, false, {}, {}, {}, {})
                },
            ),
        )
    }
}
