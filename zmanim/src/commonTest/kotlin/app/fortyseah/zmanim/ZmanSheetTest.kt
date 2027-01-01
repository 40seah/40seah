package app.fortyseah.zmanim

import app.fortyseah.places.Place
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The shitos on a zman's sheet, around his own. */
class ZmanSheetTest {
    private val brooklyn = TestPlaces.brooklyn
    private val gra = ZmanimPreset.GRA
    private val clock = HalachicClock(gra.rules)
    private val day = LocalDate(2026, 12, 29)
    private val shitos = gra.chosen

    private fun by(key: String) = shitos + shitosBy(key, LuachZman.LATEST_SHEMA)

    private fun sheet(
        zman: DayZman,
        at: String,
        shitos: Map<LuachZman, List<Shita>> = this.shitos,
    ) = clock.zmanSheet(zman, day, brooklyn, brooklyn.at(at), shitos)

    @Test
    fun hisOwnShitaStandsBetweenTheEarlierAndTheLater() {
        val sheet = sheet(LuachZman.LATEST_SHEMA, "2026-12-29T07:30", by("mga-72-minutes"))
        assertEquals("mga-72-minutes", sheet.mine.shita?.key)
        assertEquals(listOf("mga-16.1-degrees"), sheet.earlier.map { it.shita.key })
        assertEquals(emptyList(), sheet.passed)
        assertEquals(
            listOf("ateret-torah", "mga-72-seasonal-minutes", "baal-hatanya", "gra"),
            sheet.later.map { it.shita.key },
        )
        assertTrue(sheet.later.none { it.hasPassed })
        // Everything the library has is on the sheet once.
        val all = (sheet.earlier + sheet.passed + sheet.later + sheet.others).map { it.shita } + sheet.mine.shita
        assertEquals(
            LuachZman.LATEST_SHEMA.library.all
                .toSet(),
            all.toSet(),
        )
        assertEquals(all.size, all.toSet().size)
        assertEquals(sheet.others.mapNotNull { it.at }.sorted(), sheet.others.mapNotNull { it.at })
    }

    @Test
    fun onceHisHasPassedTheOthersThatPassedAreApartFromTheNextHeCanMake() {
        val gra = checkNotNull(sheet(LuachZman.LATEST_SHEMA, "2026-12-29T07:30").mine.at)
        val sheet = clock.zmanSheet(LuachZman.LATEST_SHEMA, day, brooklyn, gra - 1.minutes, by("mga-72-minutes"))
        assertTrue(sheet.canStillMakeIt)
        assertEquals(
            listOf("ateret-torah", "mga-72-seasonal-minutes", "baal-hatanya"),
            sheet.passed.map { it.shita.key },
        )
        assertEquals(listOf("gra" to 1.minutes), sheet.later.map { it.shita.key to it.away })
        assertFalse(clock.zmanSheet(LuachZman.LATEST_SHEMA, day, brooklyn, gra, by("mga-72-minutes")).canStillMakeIt)
    }

    @Test
    fun tzeisHasTheLibrarysShitosAndAZmanOfOneCalculationHasNoOthers() {
        val tzeis = sheet(Zman.NIGHTFALL, "2026-12-29T17:30")
        assertEquals("8.5-degrees", tzeis.mine.shita?.key)
        assertEquals(
            TZEIS_SHITOS.all.size,
            1 + listOf(tzeis.earlier, tzeis.passed, tzeis.later, tzeis.others).sumOf { it.size },
        )
        // It is not a last time, so nothing is still to be made of it.
        assertFalse(tzeis.canStillMakeIt)
        for (zman in listOf(Zman.SUNSET, LuachZman.MIDDAY)) {
            val sheet = sheet(zman, "2026-12-29T09:00")
            assertEquals(0, listOf(sheet.earlier, sheet.passed, sheet.later, sheet.others).sumOf { it.size })
        }
    }

    @Test
    fun aShitaHeChoseOfTheLibrarysOthersIsHisAndNotAmongThem() {
        val sheet =
            sheet(
                LuachZman.LATEST_SHEMA,
                "2026-12-29T07:30",
                by(
                    LuachZman.LATEST_SHEMA.library.others
                        .first {
                            it !in
                                LuachZman.LATEST_SHEMA.common
                        }.key,
                ),
            )
        assertFalse(sheet.mine.shita in sheet.others.map { it.shita })
        assertEquals(LuachZman.LATEST_SHEMA.common.toSet(), (sheet.earlier + sheet.later).map { it.shita }.toSet())
    }

    @Test
    fun theShitosOfKiddushLevanaAreOfOneMonthEachOnItsOwnNight() {
        val began = LocalDate(2027, 1, 14)
        val zman = LuachZman.EARLIEST_KIDDUSH_LEVANA
        val sheet = clock.zmanSheet(zman, began, brooklyn, brooklyn.at("2027-01-14T12:00"), shitos)
        assertEquals("7-days" to began, sheet.mine.run { shita?.key to at?.let(brooklyn::dateOf) })
        val three = (sheet.earlier + sheet.others).single { it.shita.key == "3-days" }
        assertEquals(LocalDate(2027, 1, 10), three.at?.let(brooklyn::dateOf))
        assertTrue(three.hasPassed)
    }

    @Test
    fun aTimeTheSunDoesNotReachIsNotToldAsHisShitas() {
        val june = LocalDate(2026, 6, 21)
        val helsinki = TestPlaces.helsinki

        fun mine(zman: DayZman) = clock.zmanSheet(zman, june, helsinki, helsinki.at("2026-06-21T12:00"), shitos).mine
        assertFalse(mine(Zman.NIGHTFALL).isReached)
        assertTrue(mine(Zman.SUNSET).isReached)
        assertTrue(sheet(Zman.NIGHTFALL, "2026-12-29T09:00").mine.isReached)
    }

    @Test
    fun aDayOrMoreAwayNoTimeLeftIsTold() {
        val sheet = sheet(LuachZman.LATEST_SHEMA, "2026-12-27T07:30")
        assertNull(sheet.mine.away)
        assertTrue((sheet.earlier + sheet.others).all { it.away == null })
    }

    /** Shabbos ends at the later of tzeis and 8.5 degrees; in Fairbanks in June the sun does not reach those. */
    @Test
    fun aHavdalahIsByTzeisOnlyWhereThatIsNotTheEarlier() {
        fun havdalah(
            tzeis: String,
            place: Place,
            shabbos: LocalDate,
        ): ZmanFact {
            val rules = gra.rules.copy(nightfall = decodeTwilight("shita:$tzeis"))
            val noon = shabbos.atTime(12, 0).toInstant(place.timeZone)
            return HalachicClock(rules).zmanSheet(Zman.HAVDALAH, shabbos, place, noon, shitos).mine
        }
        val winter = LocalDate(2026, 12, 26)
        val cases =
            listOf(
                Triple("72-minutes", "72-minutes", "2026-12-26T17:47"),
                Triple("8.5-degrees", "8.5-degrees", "2026-12-26T17:21"),
                Triple("6-degrees", null, "2026-12-26T17:21"),
            )
        for ((tzeis, by, at) in cases) {
            val fact = havdalah(tzeis, brooklyn, winter)
            assertEquals(by, fact.shita?.key, tzeis)
            assertEquals(brooklyn.at(at), fact.at, tzeis)
            assertFalse(fact.hasChoice, "it has no shitos of its own")
        }
        val north = havdalah("72-minutes", TestPlaces.fairbanks, LocalDate(2027, 6, 19))
        assertEquals("72-minutes", north.shita?.key)
        assertTrue(north.isReached, "his tzeis is a time of its own, though 8.5 degrees are not reached")
        assertFalse(havdalah("8.5-degrees", TestPlaces.fairbanks, LocalDate(2027, 6, 19)).isReached)
    }
}
