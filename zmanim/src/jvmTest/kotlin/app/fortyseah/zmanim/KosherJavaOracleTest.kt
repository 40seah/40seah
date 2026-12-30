package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.degreesClock
import app.fortyseah.testing.startingClock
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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant
import java.time.Instant as JavaInstant

/**
 * Checks KosherKotlin against KosherJava 3.1.0, the release it ports (ADR 0105), to the second: all of
 * them with `FORTYSEAH_ORACLE=full`, which `zmanim/build.gradle.kts` says who sets, and otherwise a sample.
 */
class KosherJavaOracleTest {
    private val full = System.getProperty("fortyseah.oracle") == "full"

    /** The Baal HaTanya's nightfall and dawn, and havdalah at 8.5°. */
    private val rules = chabadClock.rules
    private val seaLevel = KosherZmanim(rules)
    private val clocks = Dawn.entries.associateWith { HalachicClock(rules.copy(dawn = it)) }
    private val names = HebrewDateFormatter().apply { isHebrewFormat = true }

    /** KosherJava's time for each shita in the catalog, by its zman's key and its own. */
    @Suppress("DEPRECATION") // How KosherJava marks a time to be used only lechumra.
    private val kosherJava: Map<String, (ComprehensiveZmanimCalendar) -> JavaInstant?> =
        mapOf(
            "earliest-kiddush-levana 7-days" to { it.tchilasZmanKidushLevana7Days },
            "earliest-kiddush-levana 3-days" to { it.tchilasZmanKidushLevana3Days },
            "latest-kiddush-levana between-moldos" to { it.sofZmanKidushLevanaBetweenMoldos },
            "latest-kiddush-levana 15-days" to { it.sofZmanKidushLevana15Days },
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
            "tzeis 8.5-degrees" to { it.tzaisGeonim8Point5Degrees },
            "tzeis 72-minutes" to { it.tzais72Minutes },
            "tzeis 72-seasonal-minutes" to { it.tzais72Zmanis },
            "tzeis 50-minutes" to { it.tzais50Minutes },
            "tzeis 3.7-degrees" to { it.tzaisGeonim3Point7Degrees },
            "tzeis 3.8-degrees" to { it.tzaisGeonim3Point8Degrees },
            "tzeis 4.42-degrees" to { it.tzaisGeonim4Point42Degrees },
            "tzeis 4.66-degrees" to { it.tzaisGeonim4Point66Degrees },
            "tzeis 4.8-degrees" to { it.tzaisGeonim4Point8Degrees },
            "tzeis 5.95-degrees" to { it.tzaisGeonim5Point95Degrees },
            "tzeis 6-degrees" to { it.tzaisBaalHatanya },
            "tzeis 6.45-degrees" to { it.tzaisGeonim6Point45Degrees },
            "tzeis 7.083-degrees" to { it.tzaisGeonim7Point083Degrees },
            "tzeis 7.67-degrees" to { it.tzaisGeonim7Point67Degrees },
            "tzeis ateret-torah" to { it.tzaisAteretTorah },
            "tzeis 9.3-degrees" to { it.tzaisGeonim9Point3Degrees },
            "tzeis 9.75-degrees" to { it.tzaisGeonim9Point75Degrees },
            "tzeis 60-minutes" to { it.tzais60Minutes },
            "tzeis 90-minutes" to { it.tzais90Minutes },
            "tzeis 90-seasonal-minutes" to { it.tzais90Zmanis },
            "tzeis 96-minutes" to { it.tzais96Minutes },
            "tzeis 96-seasonal-minutes" to { it.tzais96Zmanis },
            "tzeis 16.1-degrees" to { it.tzais16Point1Degrees },
            "tzeis 18-degrees" to { it.tzais18Degrees },
            "tzeis 19.8-degrees" to { it.tzais19Point8Degrees },
            "tzeis 120-minutes" to { it.tzais120Minutes },
            "tzeis 120-seasonal-minutes" to { it.tzais120Zmanis },
            "tzeis 26-degrees" to { it.tzais26Degrees },
            "dawn 26-degrees" to { it.alos26Degrees },
            "dawn 120-minutes" to { it.alos120Minutes },
            "dawn 120-seasonal-minutes" to { it.alos120Zmanis },
            "dawn 19.8-degrees" to { it.alos19Point8Degrees },
            "dawn 19-degrees" to { it.alos19Degrees },
            "dawn 18-degrees" to { it.alos18Degrees },
            "dawn 16.9-degrees" to { it.alosBaalHatanya },
            "dawn 96-minutes" to { it.alos96Minutes },
            "dawn 96-seasonal-minutes" to { it.alos96Zmanis },
            "dawn 90-seasonal-minutes" to { it.alos90Zmanis },
            "dawn 60-minutes" to { it.alos60Minutes },
            "misheyakir 12.85-degrees" to { it.misheyakir12Point85Degrees },
            "misheyakir 9.5-degrees" to { it.misheyakir9Point5Degrees },
            "latest-shema mga-120-minutes" to { it.sofZmanShmaMGA120Minutes },
            "latest-shema mga-96-minutes" to { it.sofZmanShmaMGA96Minutes },
            "latest-shema mga-96-seasonal-minutes" to { it.sofZmanShmaMGA96MinutesZmanis },
            "latest-shema mga-90-minutes" to { it.sofZmanShmaMGA90Minutes },
            "latest-shema mga-90-seasonal-minutes" to { it.sofZmanShmaMGA90MinutesZmanis },
            "latest-shema mga-19.8-degrees" to { it.sofZmanShmaMGA19Point8Degrees },
            "latest-shema mga-18-degrees" to { it.sofZmanShmaMGA18Degrees },
            "latest-shema feinstein-mga-18-degrees" to { it.sofZmanShmaMGA18DegreesToFixedLocalChatzos },
            "latest-shema feinstein-mga-16.1-degrees" to { it.sofZmanShmaMGA16Point1DegreesToFixedLocalChatzos },
            "latest-shema feinstein-mga-90-minutes" to { it.sofZmanShmaMGA90MinutesToFixedLocalChatzos },
            "latest-shema feinstein-mga-72-minutes" to { it.sofZmanShmaMGA72MinutesToFixedLocalChatzos },
            "latest-shema feinstein-gra" to { it.sofZmanShmaGRASunriseToFixedLocalChatzos },
            "latest-shema 16.1-degrees-to-sunset" to { it.sofZmanShmaAlos16Point1ToSunset },
            "latest-shema 16.1-degrees-to-7.083-degrees" to
                { it.sofZmanShmaAlos16Point1DegreesToTzaisGeonim7Point083Degrees },
            "latest-shema 3-hours-before-midday" to { it.sofZmanShma3HoursBeforeChatzos },
            "latest-shema ateret-torah" to { it.sofZmanShmaAteretTorah },
            "latest-shema baal-hatanya" to { it.sofZmanShmaBaalHatanya },
            "latest-shacharis mga-120-minutes" to { it.sofZmanTfilaMGA120Minutes },
            "latest-shacharis mga-96-minutes" to { it.sofZmanTfilaMGA96Minutes },
            "latest-shacharis mga-96-seasonal-minutes" to { it.sofZmanTfilaMGA96MinutesZmanis },
            "latest-shacharis mga-90-minutes" to { it.sofZmanTfilaMGA90Minutes },
            "latest-shacharis mga-90-seasonal-minutes" to { it.sofZmanTfilaMGA90MinutesZmanis },
            "latest-shacharis mga-19.8-degrees" to { it.sofZmanTfilaMGA19Point8Degrees },
            "latest-shacharis mga-18-degrees" to { it.sofZmanTfilaMGA18Degrees },
            "latest-shacharis feinstein-gra" to { it.sofZmanTfilaGRASunriseToFixedLocalChatzos },
            "latest-shacharis 2-hours-before-midday" to { it.sofZmanTfila2HoursBeforeChatzos },
            "latest-shacharis ateret-torah" to { it.sofZmanTfilaAteretTorah },
            "latest-shacharis baal-hatanya" to { it.sofZmanTfilaBaalHatanya },
            "latest-eating-chametz mga-72-seasonal-minutes" to { it.sofZmanAchilasChametzMGA72MinutesZmanis },
            "latest-eating-chametz baal-hatanya" to { it.sofZmanAchilasChametzBaalHatanya },
            "latest-burning-chametz mga-72-seasonal-minutes" to { it.sofZmanBiurChametzMGA72MinutesZmanis },
            "latest-burning-chametz baal-hatanya" to { it.sofZmanBiurChametzBaalHatanya },
            "mincha-gedolah ateret-torah" to { it.minchaGedolaAteretTorah },
            "mincha-gedolah baal-hatanya" to { it.minchaGedolaBaalHatanya },
            "mincha-gedolah baal-hatanya-later-of-two" to
                { it.getMinchaGedolaGreaterThan30(it.minchaGedolaBaalHatanya) },
            "mincha-gedolah feinstein-gra" to { it.minchaGedolaGRAFixedLocalChatzos30Minutes },
            "mincha-gedolah ahavat-shalom" to { it.minchaGedolaAhavatShalom },
            "mincha-gedolah mga-72-minutes" to { it.minchaGedola72Minutes },
            "mincha-gedolah mga-16.1-degrees" to { it.minchaGedola16Point1Degrees },
            "mincha-ketanah ahavat-shalom" to { it.minchaKetanaAhavatShalom },
            "mincha-ketanah feinstein-gra" to { it.minchaKetanaGRAFixedLocalChatzosToSunset },
            "mincha-ketanah baal-hatanya" to { it.minchaKetanaBaalHatanya },
            "mincha-ketanah ateret-torah" to { it.minchaKetanaAteretTorah },
            "mincha-ketanah mga-16.1-degrees" to { it.minchaKetana16Point1Degrees },
            "plag-hamincha 16.1-degrees-to-sunset" to { it.plagAlosToSunset },
            "plag-hamincha feinstein-gra" to { it.plagHaminchaGRAFixedLocalChatzosToSunset },
            "plag-hamincha baal-hatanya" to { it.plagHaminchaBaalHatanya },
            "plag-hamincha ahavat-shalom" to { it.plagAhavatShalom },
            "plag-hamincha 16.1-degrees-to-7.083-degrees" to {
                it.plagAlos16Point1DegreesToTzaisGeonim7Point083Degrees
            },
            "plag-hamincha ateret-torah" to { it.plagHaminchaAteretTorah },
            "plag-hamincha mga-60-minutes" to { it.plagHamincha60Minutes },
            "plag-hamincha mga-72-seasonal-minutes" to { it.plagHamincha72MinutesZmanis },
            "plag-hamincha mga-90-minutes" to { it.plagHamincha90Minutes },
            "plag-hamincha mga-90-seasonal-minutes" to { it.plagHamincha90MinutesZmanis },
            "plag-hamincha mga-96-minutes" to { it.plagHamincha96Minutes },
            "plag-hamincha mga-96-seasonal-minutes" to { it.plagHamincha96MinutesZmanis },
            "plag-hamincha mga-120-minutes" to { it.plagHamincha120Minutes },
            "plag-hamincha mga-120-seasonal-minutes" to { it.plagHamincha120MinutesZmanis },
            "plag-hamincha mga-16.1-degrees" to { it.plagHamincha16Point1Degrees },
            "plag-hamincha mga-18-degrees" to { it.plagHamincha18Degrees },
            "plag-hamincha mga-19.8-degrees" to { it.plagHamincha19Point8Degrees },
            "plag-hamincha mga-26-degrees" to { it.plagHamincha26Degrees },
            "rabbeinu-tam-bein-hashmashos 13.5-minutes-before-7.083-degrees" to
                { it.bainHashmashosRT13Point5MinutesBefore7Point083Degrees },
            "rabbeinu-tam-bein-hashmashos 13.24-degrees" to { it.bainHashmashosRT13Point24Degrees },
        )

    /** Those KosherJava does not have, which KosherKotlin added. */
    private val onlyInKosherKotlin =
        setOf(
            "tzeis 13.5-seasonal-minutes",
            "tzeis 20-minutes",
            "misheyakir 66-seasonal-minutes",
            "misheyakir 60-seasonal-minutes",
            "mincha-gedolah ohr-hachaim",
            "plag-hamincha ohr-hachaim",
        )

    /** Every shita the library has, tzeis's apart from the luach times'. */
    private val everyLuachShita = LuachZman.entries.associateWith { it.library.all }

    private fun tzeisKey(shita: Shita) = "tzeis ${shita.key}"

    @Test
    fun everyShitaHasAKosherJavaTime() {
        assertEquals(
            everyLuachShita.flatMap { (zman, shitos) -> shitos.map { "${zman.key} ${it.key}" } }.toSet() +
                TZEIS_SHITOS.all.map(::tzeisKey),
            kosherJava.keys + onlyInKosherKotlin,
        )
    }

    /** Nightfall there is always before 12 AM, after which KosherJava misses the end of the day. */
    @Test
    fun kiddushLevanaIsMovedToTheNightAsKosherJavaMovesIt() {
        val (threeDays, fifteenDays) =
            listOf(LuachZman.EARLIEST_KIDDUSH_LEVANA, LuachZman.LATEST_KIDDUSH_LEVANA).map { it.shitos.last() }
        for (place in listOf(TestPlaces.brooklyn, TestPlaces.london)) {
            for (month in hebrewMonths(24)) {
                val theirs =
                    month.flatMap { date ->
                        val day = degreesClock.boundaries(date, place)
                        val (dawn, tzais) = listOf(day.dawn, day.nightfall).map { it.toJavaInstant() }
                        calendarAt(place, date).run {
                            listOf(
                                getTchilasZmanKidushLevana3Days(dawn, tzais)?.toKotlinInstant()?.roundedLater(),
                                getSofZmanKidushLevana15Days(dawn, tzais)?.toKotlinInstant()?.roundedEarlier(),
                            )
                        }
                    }
                val (from, until) =
                    degreesClock.kiddushLevanaIn(month.start, place, threeDays, fifteenDays, FIRST_DAWN)
                assertEquals(listOf(from, until), theirs.filterNotNull(), "$place $month")
            }
        }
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

        return listOf(
            Triple("fast", ours.isFast, theirs.isTaanis),
            Triple("Chanukah", ours.dayOfChanukah ?: -1, theirs.dayOfChanukah),
            Triple("Omer", ours.omer?.day ?: -1, theirs.dayOfOmer),
            Triple("Rosh Chodesh", ours.isRoshChodesh, theirs.isRoshChodesh),
            Triple("coming parsha", ours.comingParsha.name, theirs.upcomingParshah.name),
            // At the molad itself the moon's month begins.
            Triple("the moon at the molad", moonAt(theirs.moladAsInstant.toKotlinInstant()), 0f),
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
            Triple(
                "Bavli",
                ours.reading(Limud.DAF_YOMI_BAVLI, inHebrew = true),
                validOrNull { names.formatDafYomiBavli(theirs.dafYomiBavli) },
            ),
            Triple(
                "Yerushalmi",
                ours.reading(Limud.DAF_YOMI_YERUSHALMI, inHebrew = true),
                validOrNull { names.formatDafYomiYerushalmi(theirs.dafYomiYerushalmi) },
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
        val listed =
            everyLuachShita
                .flatMap { (zman, shitos) ->
                    shitos.map { "${zman.key} ${it.key}" to seaLevel.momentOf(it, date, place) }
                }.toMap() +
                TZEIS_SHITOS.all.associate { tzeisKey(it) to seaLevel.momentOf(it, date, place) }
        val luach = kosherJava.map { (name, their) -> Triple(name, listed[name], their(theirs)) }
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
                    Triple(Dawn.SEASONAL_MINUTES_72, theirs.alos72Zmanis, theirs.alos72Minutes),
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
                    rabbeinuTam?.let { startingClock.boundaries(date, place).rabbeinuTamBeinHashmashos },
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

    @Test
    fun netzAndShkiahFromAHeightAreKosherJavas() {
        val place = TestPlaces.jerusalem
        val clock = HalachicClock(seenFrom = PlaceHeight(place, 786))
        for (month in 1..12) {
            val date = LocalDate(2027, month, 21)
            val theirs = calendarAt(place, date, meters = 786.0)
            val ours = clock.sunDay(date, place).times
            for ((our, their) in listOf(
                ours.seenSunrise to theirs.sunrise,
                ours.seenSunset to theirs.sunset,
                ours.sunset to theirs.seaLevelSunset,
            )) {
                val apart = checkNotNull(our) - checkNotNull(their).toKotlinInstant()
                assertTrue(apart.absoluteValue <= 1.seconds, "$date: ours $our, KosherJava $their")
            }
        }
    }

    /** KosherJava's calendar of [date] at [place], at sea level or so many [meters] above it. */
    private fun calendarAt(
        place: Place,
        date: LocalDate,
        meters: Double = 0.0,
    ): ComprehensiveZmanimCalendar {
        val location = GeoLocation(place.label, place.latitude, place.longitude, meters, ZoneId.of(place.tzId))
        return ComprehensiveZmanimCalendar(location).apply {
            localDate = date.toJavaLocalDate()
            if (place.inIsrael) ateretTorahSunsetOffset = 25.0
        }
    }
}
