package app.fortyseah.testing

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.places.Place
import app.fortyseah.store.Setting
import app.fortyseah.store.SettingScope
import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import app.fortyseah.store.db.FortyseahDatabase
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.Chametz
import app.fortyseah.zmanim.Chanukah
import app.fortyseah.zmanim.Fast
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.instantIn
import kotlinx.datetime.LocalDateTime
import kotlin.reflect.KClass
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

    /** From here the shortest way to Yerushalayim sets out almost straight north. */
    val vancouver = Place(49.2827, -123.1207, "America/Vancouver", label = "Vancouver, BC")
    val buenosAires = Place(-34.6037, -58.3816, "America/Argentina/Buenos_Aires", label = "Buenos Aires")
    val johannesburg = Place(-26.2041, 28.0473, "Africa/Johannesburg", label = "Johannesburg")

    /** Nearly opposite Yerushalayim on the globe, where the shortest way there is not known. */
    val oppositeYerushalayim = Place(-31.778, -144.765, "Pacific/Tahiti", label = "In the South Pacific")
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

/** A new database in memory, with the current schema. */
fun freshDriver(): SqlDriver = emptyDriver().also { FortyseahDatabase.Schema.create(it) }

/** The shared store of an app of no kind, on an in-memory database of its own. */
fun emptyStore(clock: Clock = TestClock()): Store = Store(freshDriver(), clock)

/** The settings kept in [store], whose luach starts with [startingShitos]. */
fun settingsIn(store: Store = emptyStore()): StoredSettings = StoredSettings(store) { startingShitos }

/** A made-up setting, one of the phone's own unless [scope] says otherwise. */
class TestSetting(
    override val key: String,
    override val scope: SettingScope = SettingScope.DEVICE,
) : Setting

/** The setting a place is kept in. */
val homePlace = TestSetting("home-place")

/** Every luach time with all its shitos on. */
val everyShita: Map<LuachZman, List<Shita>> = LuachZman.entries.associateWith { it.shitos }

/** A made-up choice of luach times with their shitos, as an app has that does not offer them all. */
val offeredShitos: Map<LuachZman, List<Shita>> =
    listOf(LuachZman.DAWN, LuachZman.MIDDAY, LuachZman.PLAG_HAMINCHA).associateWith { it.shitos }

/** Every luach time with those on at first: the first shita of each of [offeredShitos], and none of the others. */
val startingShitos: Map<LuachZman, List<Shita>> =
    LuachZman.entries.associateWith { offeredShitos[it].orEmpty().take(1) }

/** On a Shabbos in Brooklyn after the Baal HaTanya's tzeis, before Shabbos is out. */
const val EARLY_TZEIS = "2027-01-02T17:15"

/** Moments in Brooklyn by its clocks, and what leads the zmanim app's banner at each: everything that ever does. */
val LEADING_MATTERS: Map<String, KClass<out Matter>> =
    mapOf(
        "2026-12-29T08:40" to NextZman::class,
        "2026-12-29T13:00" to NextZman::class,
        "2026-12-29T17:30" to NextZman::class,
        "2026-12-29T23:00" to NextZman::class,
        "2027-01-01T13:09" to Candles::class,
        "2027-04-21T09:20" to Chametz::class,
        "2027-05-16T21:40" to OmerCount::class,
        "2027-03-21T21:15" to Fast::class,
        "2027-03-22T11:00" to Fast::class,
        "2026-12-07T18:30" to Chanukah::class,
        "2027-01-21T18:40" to KiddushLevana::class,
    )
