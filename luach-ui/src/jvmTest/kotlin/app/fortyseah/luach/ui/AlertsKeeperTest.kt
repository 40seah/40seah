package app.fortyseah.luach.ui

import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.allShitos
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlin.test.Test
import kotlin.test.assertEquals

/** His alerts, as the phone keeps them. */
class AlertsKeeperTest {
    private val app = TestApp()
    private val gra = LuachZman.LATEST_SHEMA.allShitos.first { it.key == "gra" }
    private val shema = Alert("a", AlertOf.OfZman(LuachZman.LATEST_SHEMA, gra), 20)
    private val sunset = Alert("b", AlertOf.OfZman(Zman.SUNSET), 0, isOn = false)
    private val omer = Alert("c", AlertOf.OfOmer, 45)

    private fun kept() = app.open().alerts.alerts

    @Test
    fun anAlertIsKeptAsItWasSaved() {
        assertEquals(emptyList(), kept(), "the app starts with none")
        val all = listOf(shema, sunset, omer)
        with(app.open().alerts) { all.forEach(::save) }
        assertEquals(all, kept())
        assertEquals(listOf(shema), app.open().alerts.of(LuachZman.LATEST_SHEMA))

        val later = shema.copy(minutes = 35)
        app.open().alerts.save(later)
        assertEquals(listOf(later, sunset, omer), kept(), "a change keeps its place")
        app.open().alerts.remove(later)
        assertEquals(listOf(sunset, omer), kept())
    }

    /** What is stored never changes its form either, or an update loses what he set. */
    @Test
    fun oneThisVersionCannotReadIsSkippedAndStaysStored() {
        val known = """{"id":"a","of":"latest-shema","shita":"gra","minutes":20,"on":true}"""
        val unknownZman = """{"id":"x","of":"a-later-zman","minutes":10,"on":true}"""
        val unknownShita = """{"id":"y","of":"dawn","shita":"a-later-shita","minutes":10,"on":true}"""
        val settings = app.open().shitos.settings

        fun stored() = checkNotNull(settings[LuachSetting.ALERTS]).jsonArray
        settings.put(LuachSetting.ALERTS, Json.parseToJsonElement("[$unknownZman,$known,$unknownShita]"))
        assertEquals(listOf(shema), kept())

        with(app.open().alerts) {
            save(omer)
            remove(shema)
        }
        assertEquals(listOf(omer), kept())
        val omerStored = """{"id":"c","of":"omer","minutes":45,"on":true}"""
        assertEquals(listOf(unknownZman, unknownShita, omerStored).map(Json::parseToJsonElement), stored())
    }

    @Test
    fun savingTheSameOneTwiceKeepsOne() {
        with(app.open().alerts) {
            save(shema)
            save(omer)
            save(shema)
            assertEquals(listOf(shema, omer), alerts)
            val twin = shema.copy(id = "d")
            save(twin)
            assertEquals(listOf(twin, omer), alerts)
            // One that is off is turned on again, not kept beside a new one.
            save(sunset)
            save(sunset.copy(id = "e", isOn = true))
            assertEquals(listOf("d", "c", "e"), alerts.map { it.id })
            // One changed into another that he has takes its place.
            save(sunset.copy(id = "f", minutes = 5))
            save(sunset.copy(id = "f"))
            assertEquals(listOf("d", "c", "f"), alerts.map { it.id })
        }
    }
}
