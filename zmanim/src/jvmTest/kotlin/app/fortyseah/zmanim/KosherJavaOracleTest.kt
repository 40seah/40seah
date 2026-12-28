package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.everyShita
import com.kosherjava.zmanim.ComprehensiveZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.TefilaRules
import com.kosherjava.zmanim.util.GeoLocation
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar.Companion.NO_HOLIDAY
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar.Companion.PURIM_MESHULASH
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toKotlinLocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant
import java.time.Instant as JavaInstant

private typealias KosherJavaByNight = (ComprehensiveZmanimCalendar, JavaInstant, JavaInstant) -> JavaInstant?

/**
 * Checks KosherKotlin against KosherJava 3.1.0, the release it ports (ADR 0105), to the second. The full
 * run goes with `FORTYSEAH_ORACLE=full`, set by CI when zmanim code changes; others compare a sample.
 */
class KosherJavaOracleTest {
    private val full = System.getProperty("fortyseah.oracle") == "full"

    /** The Baal HaTanya's nightfall and dawn, and havdalah at 8.5°. */
    private val rules = chabadClock.rules
    private val seaLevel = KosherZmanim(rules)
    private val clocks = Dawn.entries.associateWith { HalachicClock(rules.copy(dawn = it)) }
    private val seventyTwo = HalachicClock()
    private val names = HebrewDateFormatter().apply { isHebrewFormat = true }

    /** KosherJava's time for each shita in the catalog, by its zman's key and its own. */
    private val kosherJava: Map<String, (ComprehensiveZmanimCalendar) -> JavaInstant?> =
        mapOf(
            "dawn 16.1-degrees" to { it.alos16Point1Degrees },
            "dawn 72-minutes" to { it.alos72Minutes },
            "dawn 90-minutes" to { it.alos90Minutes },
            "dawn 72-seasonal-minutes" to { it.alos72Zmanis },
            "misheyakir 11.5-degrees" to { it.misheyakir11Point5Degrees },
            "misheyakir 11-degrees" to { it.misheyakir11Degrees },
            "misheyakir 10.2-degrees" to { it.misheyakir10Point2Degrees },
            "misheyakir 7.65-degrees" to { it.misheyakir7Point65Degrees },
            "latest-shema mga-72-minutes" to { it.sofZmanShmaMGA72Minutes },
            "latest-shema mga-16.1-degrees" to { it.sofZmanShmaMGA16Point1Degrees },
            "latest-shema mga-72-seasonal-minutes" to { it.sofZmanShmaMGA72MinutesZmanis },
            "latest-shema gra" to { it.sofZmanShmaGRA },
            "latest-shacharis mga-72-minutes" to { it.sofZmanTfilaMGA72Minutes },
            "latest-shacharis mga-16.1-degrees" to { it.sofZmanTfilaMGA16Point1Degrees },
            "latest-shacharis mga-72-seasonal-minutes" to { it.sofZmanTfilaMGA72MinutesZmanis },
            "latest-shacharis gra" to { it.sofZmanTfilaGRA },
            "latest-eating-chametz mga-72-minutes" to { it.sofZmanAchilasChametzMGA72Minutes },
            "latest-eating-chametz mga-16.1-degrees" to { it.sofZmanAchilasChametzMGA16Point1Degrees },
            "latest-eating-chametz gra" to { it.sofZmanAchilasChametzGRA },
            "latest-burning-chametz mga-72-minutes" to { it.sofZmanBiurChametzMGA72Minutes },
            "latest-burning-chametz mga-16.1-degrees" to { it.sofZmanBiurChametzMGA16Point1Degrees },
            "latest-burning-chametz gra" to { it.sofZmanBiurChametzGRA },
            "midday chatzos" to { it.chatzosHayom },
            "mincha-gedolah gra" to { it.minchaGedolaGRA },
            "mincha-gedolah 30-minutes" to { it.minchaGedola30Minutes },
            "mincha-gedolah later-of-two" to { it.minchaGedolaGRAGreaterThan30 },
            "mincha-ketanah gra" to { it.minchaKetanaGRA },
            "mincha-ketanah mga-72-minutes" to { it.minchaKetana72Minutes },
            "plag-hamincha gra" to { it.plagHaminchaGRA },
            "plag-hamincha mga-72-minutes" to { it.plagHamincha72Minutes },
            "rabbeinu-tam-bein-hashmashos 58.5-minutes" to { it.bainHashmashosRT58Point5Minutes },
            "rabbeinu-tam-bein-hashmashos two-stars" to { it.bainHashmashosRT2Stars },
            "midnight chatzos" to { it.chatzosHalayla },
        )

    /** KosherJava's times of Kiddush Levana, which it moves to the night by a day's dawn and nightfall. */
    private val kosherJavaByNight: Map<String, KosherJavaByNight> =
        mapOf(
            "earliest-kiddush-levana 7-days" to { c, dawn, tzais -> c.getTchilasZmanKidushLevana7Days(dawn, tzais) },
            "earliest-kiddush-levana 3-days" to { c, dawn, tzais -> c.getTchilasZmanKidushLevana3Days(dawn, tzais) },
            "latest-kiddush-levana between-moldos" to
                { c, dawn, tzais -> c.getSofZmanKidushLevanaBetweenMoldos(dawn, tzais) },
            "latest-kiddush-levana 15-days" to { c, dawn, tzais -> c.getSofZmanKidushLevana15Days(dawn, tzais) },
        )

    @Test
    fun everyShitaHasAKosherJavaTime() {
        assertEquals(
            LuachZman.entries.flatMap { z -> z.shitos.map { "${z.key} ${it.key}" } }.toSet(),
            kosherJava.keys + kosherJavaByNight.keys,
        )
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
                if (ours.isYomTov != theirs.isYomTovAssurBemelacha) failures += "$where: Yom Tov ${ours.isYomTov}"
                // KosherJava 3 has no Purim Meshulash, which KosherKotlin does.
                val holiday = if (ours.holiday == PURIM_MESHULASH) NO_HOLIDAY else ours.holiday
                if (holiday != theirs.yomTovIndex) failures += "$where: $holiday vs ${theirs.yomTovIndex}"
                if (ours.isTishaBav != theirs.isTishaBav) failures += "$date: Tisha B'Av ${ours.isTishaBav}"
                for ((name, our, their) in dayFacts(ours, theirs)) if (our != their) failures += "$where: $name $our"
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

    /** The facts of what a day is, in KosherKotlin's answer and KosherJava's. */
    private fun dayFacts(
        ours: CalendarDay,
        theirs: JewishCalendar,
    ): List<Triple<String, Any?, Any?>> {
        // KosherJava moves the calendar it is asked of, so the coming month has one of its own.
        val coming = (theirs.clone() as JewishCalendar).apply { plusMonths(1) }.molad
        val rain = TefilaRules().isVeseinTalUmatarStartingTonight(theirs)

        // Null before Daf Yomi began, as ours is.
        fun daf(name: JewishCalendar.() -> String) =
            try {
                theirs.name()
            } catch (_: IllegalArgumentException) {
                null
            }
        return listOf(
            Triple("fast", ours.isFast, theirs.isTaanis),
            Triple("Chanukah", ours.dayOfChanukah ?: -1, theirs.dayOfChanukah),
            Triple("Omer", ours.omer?.day ?: -1, theirs.dayOfOmer),
            Triple("Shabbos Mevorchim", ours.isShabbosMevorchim, theirs.isShabbosMevorchim),
            Triple("Vesein Tal Umatar", ours.isVeseinTalUmatarStartingTonight, rain),
            Triple(
                "molad",
                ours.comingMolad.let {
                    listOf(
                        it.gregorianLocalDate,
                        it.moladHours,
                        it.moladMinutes,
                        it.moladChalakim,
                    )
                },
                coming.let {
                    listOf(
                        it.localDate.toKotlinLocalDate(),
                        it.moladHours,
                        it.moladMinutes,
                        it.moladChalakim,
                    )
                },
            ),
            Triple("Bavli", ours.dafYomiBavli(inHebrew = true), daf { names.formatDafYomiBavli(dafYomiBavli) }),
            Triple(
                "Yerushalmi",
                ours.dafYomiYerushalmi(inHebrew = true),
                daf { names.formatDafYomiYerushalmi(dafYomiYerushalmi) },
            ),
        )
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
        val clock = clocks.getValue(rules.dawn)
        val listed = clock.luach(date, place, everyShita).associate { "${it.zman.key} ${it.shita.key}" to it.exact }
        val day = clock.boundaries(date, place)
        val byNight =
            kosherJavaByNight.mapValues { (_, their) ->
                their(theirs, day.dawn.toJavaInstant(), day.nightfall.toJavaInstant())
            }
        val kosherJavaTimes = kosherJava.mapValues { (_, their) -> their(theirs) } + byNight
        val luach = kosherJavaTimes.map { (name, at) -> Triple(name, listed[name], at) }
        // The clock's dawns: where the sun never gets so low, the earlier of 16.1° and the minutes. Only on days
        // with a sunrise: without one the clock guesses it.
        val dawns =
            if (theirs.seaLevelSunrise == null) {
                emptyList()
            } else {
                listOf(
                    Triple(Dawn.DEGREES_19_8, theirs.alos19Point8Degrees, theirs.alos90Minutes),
                    Triple(Dawn.DEGREES_16_9, theirs.alosBaalHatanya, theirs.alos72Minutes),
                    Triple(Dawn.DEGREES_16_1, theirs.alos16Point1Degrees, theirs.alos72Minutes),
                ).map { (dawn, at, minutes) ->
                    val expected = at ?: listOfNotNull(theirs.alos16Point1Degrees, minutes).minOrNull()
                    Triple(dawn.name, clocks.getValue(dawn).boundaries(date, place).dawn, expected)
                }
            }
        val pairs =
            listOf(
                Triple("sea-level sunrise", ours.sunrise, theirs.seaLevelSunrise),
                Triple("sea-level sunset", ours.sunset, theirs.seaLevelSunset),
                // Without a sunset both are the clock's own fallback, though the sun may pass the degrees.
                Triple("nightfall 6", ours.nightfall, theirs.tzaisBaalHatanya?.takeIf { ours.sunset != null }),
                Triple("end 8.5", ours.havdalah, theirs.tzaisGeonim8Point5Degrees?.takeIf { ours.sunset != null }),
                Triple(
                    "bein hashmashos RT",
                    rabbeinuTam?.let { seventyTwo.boundaries(date, place).rabbeinuTamBeinHashmashos },
                    rabbeinuTam,
                ),
            ) + dawns + luach
        for ((name, our, their) in pairs) {
            val expected = their?.toKotlinInstant()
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
    ): ComprehensiveZmanimCalendar {
        val location = GeoLocation(place.label, place.latitude, place.longitude, 0.0, ZoneId.of(place.tzId))
        return ComprehensiveZmanimCalendar(location).apply { localDate = date.toJavaLocalDate() }
    }
}
