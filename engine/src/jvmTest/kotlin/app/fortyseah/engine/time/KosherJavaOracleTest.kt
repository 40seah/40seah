package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import com.kosherjava.zmanim.ComplexZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.util.GeoLocation
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Instant

/**
 * Compares the engine's zmanim and Hebrew calendar, which run on KosherKotlin, with KosherJava, the reference
 * implementation. JVM only, since KosherJava cannot run on iOS. Fails on any time more than one second apart,
 * on a time that one library gives and the other does not, and on any calendar difference.
 *
 * The reference is KosherJava 2.5.0, the release KosherKotlin ports. KosherJava 3 changed its sunrise, sunset
 * and solar noon calculation, which moves those times by up to about 4 seconds (noon by up to 15); see ADR 0010.
 *
 * The full run (50 cities over 80 years, the calendar over 250 years) takes about half a minute, so CI runs it
 * nightly and on changes to the zmanim code or its libraries (`FORTYSEAH_ORACLE=full`). Other runs compare a
 * sample: the five cities checked daily, every 17th day over the same 80 years, and the calendar for 2024 to 2034.
 */
class KosherJavaOracleTest {
    private val full = System.getProperty("fortyseah.oracle") == "full"

    private val rules =
        TimeRules(nightfall = TwilightRule.DegreesBelowHorizon(8.5), havdalah = TwilightRule.MinutesAfterSunset(72))
    private val seaLevel = KosherZmanim(rules)
    private val elevated = KosherZmanim(rules.copy(useElevation = true))

    @Test
    fun zmanimMatchKosherJavaInFiftyCities() {
        assertEquals(50, ORACLE_CITIES.size)
        val daily = setOf("Brooklyn", "Jerusalem", "Melbourne", "Helsinki", "Tromsø")
        val failures = mutableListOf<String>()
        var compared = 0
        ORACLE_CITIES.forEachIndexed { index, place ->
            if (!full && place.label !in daily) return@forEachIndexed
            // Every 17th day over 80 years, offset per city so the cities cover different days of the year.
            var date = LocalDate(1990, 1, 1).plus(DatePeriod(days = index))
            while (date < LocalDate(2070, 1, 1)) {
                compared += compareDay(place, date, failures)
                date = date.plus(DatePeriod(days = 17))
            }
        }
        // Every day of one year in a few places, to cover each DST change and solstice exactly.
        for (place in ORACLE_CITIES.filter { it.label in daily }) {
            var date = LocalDate(2026, 1, 1)
            while (date < LocalDate(2027, 1, 1)) {
                compared += compareDay(place, date, failures)
                date = date.plus(DatePeriod(days = 1))
            }
        }
        assertTrue(compared > (if (full) 750_000 else 50_000), "compared only $compared times")
        if (failures.isNotEmpty()) {
            fail("${failures.size} differences from KosherJava, first 20:\n" + failures.take(20).joinToString("\n"))
        }
    }

    @Test
    fun hebrewCalendarMatchesKosherJavaFor250Years() {
        val failures = mutableListOf<String>()
        var date = if (full) LocalDate(1900, 1, 1) else LocalDate(2024, 1, 1)
        val end = if (full) LocalDate(2150, 1, 1) else LocalDate(2035, 1, 1)
        while (date < end) {
            for (inIsrael in listOf(false, true)) {
                val ours = seaLevel.calendarDay(date, inIsrael)
                val theirs = JewishCalendar(date.toJavaLocalDate()).apply { setInIsrael(inIsrael) }
                val expected =
                    HebrewDate(
                        theirs.jewishYear,
                        HebrewMonth.of(theirs.jewishMonth),
                        theirs.jewishDayOfMonth,
                        theirs.isJewishLeapYear,
                    )
                if (ours.hebrewDate != expected) failures += "$date: ${ours.hebrewDate} vs $expected"
                if (ours.isRestDay !=
                    theirs.isAssurBemelacha
                ) {
                    failures += "$date israel=$inIsrael: rest day ${ours.isRestDay}"
                }
                if (ours.yomTov !=
                    theirs.yomTovOrNull()
                ) {
                    failures +=
                        "$date israel=$inIsrael: ${ours.yomTov} vs ${theirs.yomTovOrNull()}"
                }
                if (ours.isTishaBav != theirs.isTishaBav) failures += "$date: Tisha B'Av ${ours.isTishaBav}"
            }
            date = date.plus(DatePeriod(days = 1))
        }
        if (failures.isNotEmpty()) {
            fail(
                "${failures.size} calendar differences from KosherJava, first 20:\n" +
                    failures.take(20).joinToString("\n"),
            )
        }
    }

    /** Compares one day's times and returns how many were compared. */
    private fun compareDay(
        place: Place,
        date: LocalDate,
        failures: MutableList<String>,
    ): Int {
        val ours = seaLevel.day(date, place)
        val oursElevated = elevated.day(date, place)
        val zone = TimeZone.getTimeZone(place.tzId)
        val theirs =
            ComplexZmanimCalendar(
                GeoLocation(place.label, place.latitude, place.longitude, place.elevationMeters, zone),
            ).apply {
                calendar =
                    GregorianCalendar(zone).apply {
                        clear()
                        set(date.year, date.month.ordinal, date.day, 12, 0)
                    }
            }
        val pairs =
            listOf(
                Triple("dawn 16.1", ours.dawn, theirs.alos16Point1Degrees),
                Triple("sea-level sunrise", ours.sunrise, theirs.seaLevelSunrise),
                Triple("sunrise with elevation", oursElevated.sunrise, theirs.sunrise),
                Triple("midday", ours.midday, theirs.sunTransit),
                Triple("sea-level sunset", ours.sunset, theirs.seaLevelSunset),
                Triple("sunset with elevation", oursElevated.sunset, theirs.sunset),
                Triple("candle lighting", ours.candleLighting, theirs.candleLighting),
                Triple("nightfall 8.5", ours.nightfall, theirs.tzaisGeonim8Point5Degrees),
                Triple("72 minutes", ours.havdalah, theirs.tzais72),
            )
        for ((name, our, their) in pairs) {
            val expected: Instant? = their?.toKotlinInstant()
            val ok =
                if (our == null || expected == null) {
                    our == expected
                } else {
                    (our - expected).absoluteValue.inWholeMilliseconds <= 1_000
                }
            if (!ok) failures += "${place.label} $date $name: ours $our, KosherJava $expected"
        }
        return pairs.size
    }

    private fun Date.toKotlinInstant(): Instant = Instant.fromEpochMilliseconds(time)

    private fun JewishCalendar.yomTovOrNull(): YomTov? =
        when (yomTovIndex) {
            JewishCalendar.ROSH_HASHANA -> YomTov.ROSH_HASHANA
            JewishCalendar.YOM_KIPPUR -> YomTov.YOM_KIPPUR
            JewishCalendar.SUCCOS -> YomTov.SUCCOS
            JewishCalendar.SHEMINI_ATZERES -> YomTov.SHEMINI_ATZERES
            JewishCalendar.SIMCHAS_TORAH -> YomTov.SIMCHAS_TORAH
            JewishCalendar.PESACH -> YomTov.PESACH
            JewishCalendar.SHAVUOS -> YomTov.SHAVUOS
            else -> null
        }
}
