package app.fortyseah.store

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestSetting
import app.fortyseah.testing.emptyStore
import app.fortyseah.testing.homePlace
import app.fortyseah.testing.settingsIn
import app.fortyseah.testing.startingShitos
import app.fortyseah.zmanim.LuachZman
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Instant

class StoredSettingsTest {
    private val store = emptyStore()
    private val settings = settingsIn(store)

    @Test
    fun perPhoneSettingsAreStoredButNotLogged() {
        val shabbosMode = TestSetting("shabbos-mode")
        settings.put(shabbosMode, JsonPrimitive(true))
        assertEquals(JsonPrimitive(true), settings[shabbosMode])
        assertEquals(0, store.changeLog.size())
    }

    @Test
    fun whatIsSavedTogetherIsToldOfOnceAndNothingUndoneIs() {
        val seen = mutableListOf<JsonElement?>()
        val city = TestSetting("city")
        store.onSaved = { seen += settings[city] }
        store.transaction {
            settings.put(city, JsonPrimitive("Boston"))
            settings.put(city, JsonPrimitive("London"))
            store.onceCommitted { assertEquals(emptyList(), seen, "told last") }
        }
        assertEquals(listOf<JsonElement?>(JsonPrimitive("London")), seen)
        assertFailsWith<UnsupportedOperationException> {
            store.transaction {
                settings.remove(city)
                throw UnsupportedOperationException("Synthetic")
            }
        }
        assertEquals(1, seen.size)
    }

    @Test
    fun aRemovedSettingOfThePhoneLeavesNothingInItsRow() {
        val city = TestSetting("city")
        settings.put(city, JsonPrimitive("Boston"))
        settings.remove(city)
        assertNull(settings[city])
        val row =
            store.db.settingsQueries
                .byKey(city.key)
                .executeAsOne()
        assertFalse("Boston" in row.value_)
    }

    @Test
    fun theLuachListStaysOnThePhone() {
        val dawn = LuachZman.DAWN
        assertEquals(startingShitos[dawn], settings.shitos().getValue(dawn))
        settings.saveShitos(dawn, dawn.shitos)
        settings.saveShitos(LuachZman.MIDDAY, emptyList())
        val chosen = mapOf(dawn to dawn.shitos, LuachZman.MIDDAY to emptyList())
        assertEquals(startingShitos + chosen, settings.shitos())
        assertEquals(0L, store.changeLog.size())
        // Set back to its start, a time is no longer stored: an app that starts it off reads it as off.
        settings.saveShitos(dawn, startingShitos.getValue(dawn))
        assertEquals(emptyList(), StoredSettings(store) { emptyMap() }.shitos().getValue(dawn))
        settings.resetShitos()
        assertEquals(startingShitos, settings.shitos())
    }

    @Test
    fun aMomentIsKeptToTheMillisecond() {
        val opened = TestSetting("opened")
        assertNull(settings.time(opened))
        settings.putTime(opened, Instant.parse("2026-12-06T16:00:00.1234Z"))
        assertEquals(JsonPrimitive(1_796_572_800_123), settings[opened])
        assertEquals(Instant.parse("2026-12-06T16:00:00.123Z"), settings.time(opened))
        settings.put(opened, JsonPrimitive("yesterday"))
        assertNull(settings.time(opened))
    }

    @Test
    fun placesKeepTheirStoredForm() {
        fun stored(setting: Setting) =
            store.db.settingsQueries
                .byKey(setting.key)
                .executeAsOne()
                .value_

        // The text these values are stored as. An earlier version's elevation is ignored (see below).
        settings.putPlace(homePlace, brooklyn)
        assertEquals(
            """{"lat":40.6501,"lng":-73.9496,"tz":"America/New_York","label":"Brooklyn, NY"}""",
            stored(homePlace),
        )
        assertEquals(brooklyn, settings.place(homePlace))
        val last = TestSetting("last-place")
        val unnamed = Place(1e-7, 100.0, "Asia/Bangkok")
        settings.putPlace(last, unnamed)
        assertEquals("""{"lat":1.0E-7,"lng":100.0,"tz":"Asia/Bangkok"}""", stored(last))
        assertEquals(unnamed, settings.place(last))
    }

    @Test
    fun aPlaceThisVersionCannotReadIsNone() {
        fun put(json: String) = settings.put(homePlace, recordJson.parseToJsonElement(json))

        // An elevation, from an earlier version, is ignored.
        put("""{"lat":40.0,"lng":-74.0,"tz":"America/New_York","elevation":58.5}""")
        assertEquals(Place(40.0, -74.0, "America/New_York"), settings.place(homePlace))
        put("""{"lat":95.0,"lng":-74.0,"tz":"America/New_York"}""")
        assertNull(settings.place(homePlace))
        put(""""Brooklyn"""")
        assertNull(settings.place(homePlace))
        assertNull(settings.place(TestSetting("never-set")))
    }

    @Test
    fun aHintIsShownOnce() {
        val shown = TestSetting("hinted")
        checkNotNull(settings.hint(shown)).invoke()
        assertNull(settings.hint(shown))
    }

    @Test
    fun aListOfPlacesKeepsItsOrderAndLeavesOutOneItCannotRead() {
        val saved = TestSetting("places")
        assertEquals(emptyList(), settings.places(saved))
        settings.putPlaces(saved, listOf(london, brooklyn))
        assertEquals(listOf(london, brooklyn), settings.places(saved))
        val rows = settings[saved] as JsonArray
        settings.put(saved, JsonArray(listOf(JsonPrimitive("Synthetic")) + rows))
        assertEquals(listOf(london, brooklyn), settings.places(saved))
    }
}
