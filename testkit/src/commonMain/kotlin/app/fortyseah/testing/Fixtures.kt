package app.fortyseah.testing

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.LocalStore
import app.fortyseah.data.OFFERED_SHITOS
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.STARTING_SHITOS
import app.fortyseah.places.Place
import app.fortyseah.store.Setting
import app.fortyseah.store.SettingScope
import app.fortyseah.store.db.FortyseahDatabase
import app.fortyseah.store.recordJson
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.instantIn
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

object TestPlaces {
    val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
    val jerusalem = Place(31.7683, 35.2137, "Asia/Jerusalem", label = "Jerusalem")

    /** On a mountain. */
    val tzfat = Place(32.9646, 35.496, "Asia/Jerusalem", label = "Tzfat")

    /** Below the level of the sea. */
    val tiberias = Place(32.7922, 35.5312, "Asia/Jerusalem", label = "Tiberias")
    val melbourne = Place(-37.8136, 144.9631, "Australia/Melbourne", label = "Melbourne")
    val helsinki = Place(60.1699, 24.9384, "Europe/Helsinki", label = "Helsinki")
    val tromso = Place(69.6492, 18.9553, "Europe/Oslo", label = "Tromsø")

    /** Its December noon is still more than 8.5° dark. */
    val longyearbyen = Place(78.2232, 15.6267, "Arctic/Longyearbyen", label = "Longyearbyen")

    /** Its June nightfall is after 12 AM. */
    val oslo = Place(59.9139, 10.7522, "Europe/Oslo", label = "Oslo")

    /** Its sun stays up for a single day in some years. */
    val kemi = Place(65.7364, 24.5637, "Europe/Helsinki", label = "Kemi")

    /** No one lives there: its December noon is more than 16.1° dark. */
    val nearThePole = Place(86.0, 15.0, "Europe/Oslo", label = "Near the pole")

    /** Its June sunset is after 12 AM. */
    val fairbanks = Place(64.8378, -147.7164, "America/Anchorage", label = "Fairbanks, AK")

    /** Its last sunrise before the midnight sun is before 12 AM. */
    val naryanMar = Place(67.6755, 53.0, "Europe/Moscow", label = "Naryan-Mar")
    val london = Place(51.5074, -0.1278, "Europe/London", label = "London")
    val boston = Place(42.3601, -71.0589, "America/New_York", label = "Boston")
    val miami = Place(25.7617, -80.1918, "America/New_York", label = "Miami")
    val pagoPago = Place(-14.2756, -170.702, "Pacific/Pago_Pago", label = "Pago Pago")
    val losAngeles = Place(34.0522, -118.2437, "America/Los_Angeles", label = "Los Angeles")
}

/** The moment clocks at this place show [localDateTime], such as "2026-12-10T12:00". */
fun Place.at(localDateTime: String): Instant = LocalDateTime.parse(localDateTime).instantIn(timeZone)

/** A wall clock the test moves by hand. */
class TestClock(
    var time: Instant = Instant.parse("2026-12-01T12:00:00Z"),
) : Clock {
    /** Runs before every look at the time, so a test can stop the app partway. */
    var beforeRead: () -> Unit = {}

    override fun now(): Instant {
        beforeRead()
        return time
    }

    fun advance(by: Duration) {
        time += by
    }
}

/** An empty in-memory database with no tables, on each platform. */
expect fun emptyDriver(): SqlDriver

/** A store on an in-memory database of its own, with the current schema. */
fun freshStore(clock: Clock = TestClock()): LocalStore =
    LocalStore(emptyDriver().also { FortyseahDatabase.Schema.create(it) }, clock)

/** Restores here the backup file [from] writes. */
fun LocalStore.restoreFrom(from: LocalStore) = RecordsFile.apply(this, RecordsFile.write(from))

/** Puts [note] on the answer of the shailah [id], beside the shailah's own note, as one was saved before ADR 0069. */
fun LocalStore.noteOnAnswer(
    id: String,
    note: String,
) = transaction {
    val row = db.entriesQueries.byId(id).executeAsOne()
    val extras = recordJson.parseToJsonElement(row.payload).jsonObject + ("answer-note" to JsonPrimitive(note))
    db.entriesQueries.upsert(row.copy(payload = JsonObject(extras).toString()))
}

/** A made-up setting, one of the phone's own unless [scope] says otherwise. */
class TestSetting(
    override val key: String,
    override val scope: SettingScope = SettingScope.DEVICE,
) : Setting

/** The setting a place is kept in. */
val homePlace = TestSetting("home-place")

/** Every luach time with all its shitos on. */
val everyShita: Map<LuachZman, List<Shita>> = LuachZman.entries.associateWith { it.shitos }

/** 40seah's [OFFERED_SHITOS], for the tests of shared modules, which cannot see its `app.fortyseah.data`. */
val offeredShitos: Map<LuachZman, List<Shita>> = OFFERED_SHITOS

/** Every luach time's starting shitos: what a phone shows before any is chosen. */
val startingShitos: Map<LuachZman, List<Shita>> = LuachZman.entries.associateWith { STARTING_SHITOS[it].orEmpty() }

/** On a Shabbos in Brooklyn after the Baal HaTanya's tzeis, before Shabbos is out. */
const val EARLY_TZEIS = "2027-01-02T17:15"
