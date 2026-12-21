package app.fortyseah.engine.time

import app.fortyseah.engine.place.Place
import com.kosherjava.zmanim.ComplexZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.util.GeoLocation
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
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
 * Checks KosherKotlin against KosherJava 2.5.0, the release it ports (ADR 0010), to the second. The full run takes
 * half a minute, so it runs with `FORTYSEAH_ORACLE=full`, set by CI when zmanim code changes; others compare a sample.
 */
class KosherJavaOracleTest {
    private val full = System.getProperty("fortyseah.oracle") == "full"

    private val rules =
        TimeRules(nightfall = TwilightRule.DegreesBelowHorizon(8.5))
    private val seaLevel = KosherZmanim(rules)
    private val earlyDawn = HalachicClock(rules.copy(dawn = Dawn.DEGREES_19_8))
    private val seventyTwo = HalachicClock()

    private val everyShita = LuachZman.entries.associateWith { it.shitos }

    /** KosherJava's time for each shita in the catalog, by its zman's key and its own. */
    private val kosherJava: Map<String, (ComplexZmanimCalendar) -> Date?> =
        mapOf(
            "dawn 16.1-degrees" to { it.alos16Point1Degrees },
            "dawn 72-minutes" to { it.alos72 },
            "midday chatzos" to { it.chatzos },
        )

    @Test
    fun everyShitaHasAKosherJavaTime() {
        assertEquals(LuachZman.entries.flatMap { z -> z.shitos.map { "${z.key} ${it.key}" } }.toSet(), kosherJava.keys)
    }

    @Test
    fun zmanimMatchKosherJavaInFiftyCities() {
        assertEquals(50, ORACLE_CITIES.size)
        val daily = setOf("Brooklyn", "Jerusalem", "Melbourne", "Helsinki", "Tromsø")
        val failures = mutableListOf<String>()
        var compared = 0
        ORACLE_CITIES.forEachIndexed { index, place ->
            if (!full && place.label !in daily) return@forEachIndexed
            // Every 17th day over 80 years, offset per city so the cities cover different days of the year.
            var date = LocalDate(1990, 1, 1).plusDays(index)
            while (date < LocalDate(2070, 1, 1)) {
                compared += compareDay(place, date, failures)
                date = date.plusDays(17)
            }
        }
        // Every day of one year in a few places, to cover each DST change and solstice exactly.
        for (place in ORACLE_CITIES.filter { it.label in daily }) {
            var date = LocalDate(2026, 1, 1)
            while (date < LocalDate(2027, 1, 1)) {
                compared += compareDay(place, date, failures)
                date = date.plusDays(1)
            }
        }
        assertTrue(compared > (if (full) 500_000 else 50_000), "compared only $compared times")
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
                    HebrewLocalDate(
                        theirs.jewishYear,
                        HebrewMonth.getMonthForValue(theirs.jewishMonth),
                        theirs.jewishDayOfMonth,
                    )
                if (ours.hebrewDate != expected) failures += "$date: ${ours.hebrewDate} vs $expected"
                if (ours.hebrewDate.monthLength != theirs.daysInJewishMonth) failures += "$date: month length"
                val where = "$date israel=$inIsrael"
                if (ours.isRestDay != theirs.isAssurBemelacha) failures += "$where: rest day ${ours.isRestDay}"
                val theirYomTov = theirs.yomTovOrNull()
                if (ours.yomTov != theirYomTov) failures += "$where: ${ours.yomTov} vs $theirYomTov"
                if (ours.isTishaBav != theirs.isTishaBav) failures += "$date: Tisha B'Av ${ours.isTishaBav}"
            }
            date = date.plusDays(1)
        }
        if (failures.isNotEmpty()) {
            fail(
                "${failures.size} calendar differences from KosherJava, first 20:\n" +
                    failures.take(20).joinToString("\n"),
            )
        }
    }

    private fun compareDay(
        place: Place,
        date: LocalDate,
        failures: MutableList<String>,
    ): Int {
        val ours = seaLevel.day(date, place)
        val theirs = calendarAt(place, date)
        // Rabbeinu Tam's bein hashmashos at the app's own 72-minute nightfall, where KosherJava has one.
        val rabbeinuTam = theirs.bainHashmashosRT58Point5Minutes
        val luach =
            seaLevel.luach(date, place, everyShita).map {
                val name = "${it.zman.key} ${it.shita.key}"
                Triple(name, it.at, kosherJava.getValue(name)(theirs))
            }
        val pairs =
            listOf(
                Triple("sea-level sunrise", ours.sunrise, theirs.seaLevelSunrise),
                Triple("sea-level sunset", ours.sunset, theirs.seaLevelSunset),
                Triple("candle lighting", ours.candleLighting, theirs.candleLighting),
                Triple("nightfall 8.5", ours.nightfall, theirs.tzaisGeonim8Point5Degrees),
                Triple("dawn 16.1", ours.dawn, theirs.alos16Point1Degrees),
                // The clock's dawn: where the sun never reaches 19.8°, the earlier of 16.1° and 90 minutes. Checked only
                // on days with a sunrise: without one the clock guesses it.
                Triple(
                    "dawn 19.8",
                    earlyDawn.boundaries(date, place).dawn.takeIf { theirs.seaLevelSunrise != null },
                    (theirs.alos19Point8Degrees ?: listOfNotNull(theirs.alos16Point1Degrees, theirs.alos90).minOrNull())
                        .takeIf { theirs.seaLevelSunrise != null },
                ),
                Triple(
                    "bein hashmashos RT",
                    rabbeinuTam?.let { seventyTwo.boundaries(date, place).rabbeinuTamBeinHashmashos },
                    rabbeinuTam,
                ),
            ) + luach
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

    /** KosherJava's calendar of [date] at [place], at sea level. */
    private fun calendarAt(
        place: Place,
        date: LocalDate,
    ): ComplexZmanimCalendar {
        val zone = TimeZone.getTimeZone(place.tzId)
        return ComplexZmanimCalendar(GeoLocation(place.label, place.latitude, place.longitude, 0.0, zone)).apply {
            calendar =
                GregorianCalendar(zone).apply {
                    clear()
                    set(date.year, date.month.ordinal, date.day, 12, 0)
                }
        }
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
