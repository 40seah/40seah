package app.fortyseah.zmanim.ui

import app.fortyseah.design.text.timeText
import app.fortyseah.screenkit.read
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.everyShita
import app.fortyseah.testing.offeredShitos
import app.fortyseah.testing.startingClock
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.model.zmanimDay
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.zmanim_this_friday
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the cards of the zmanim settings say, against the Zmanim page of the same day. */
class ZmanimCardTest {
    private val rows = zmanimDay(friday, brooklyn, startingClock, emptyMap()).rows

    private fun card(key: String): List<String> =
        textsDrawn {
            ZmanimCard(key, startingClock.rules, offeredShitos, emptyMap(), brooklyn, fridayNoon, null, {}, { _, _ -> })
        }

    @Test
    fun aCalendarTimesCardSaysTheMinuteThePageDoes() =
        listOf(
            CalendarTime.NIGHTFALL to Res.string.zmanim_tonight,
            CalendarTime.CANDLE_LIGHTING to Res.string.zmanim_this_friday,
        ).forEach { (time, note) ->
            val at = rows.single { it.title == time.zman.title }.at!!
            val said = string(note, read { timeText(at, brooklyn.timeZone) })
            assertTrue(said in card(time.key), "$said in ${card(time.key)}")
        }

    /** On the list of an app that has them: 40seah's settings offer none. */
    @Test
    fun aTimeOnlyToBeStricterSaysSoWhereItIsRead() {
        val warning = string(Res.string.shita_only_stricter)
        val list = zmanimDay(friday, brooklyn, startingClock, everyShita).rows
        assertEquals(2, textsDrawn { ZmanRows(list, brooklyn.timeZone) }.count { warning in it })
    }
}
