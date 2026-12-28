package app.fortyseah.zmanim

import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.startingClock
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanAuthority
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanDefinition
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LibraryShitosTest {
    /** Erev Pesach, a day with the chametz times too. */
    private val date = LocalDate(2027, 4, 21)
    private val calendar = KosherZmanim(TimeRules()).calendarFor(date, brooklyn)

    /** The library's own shitos of [type], without the two for places near the poles, which have none elsewhere. */
    private fun library(type: ZmanType): Set<ZmanDefinition> =
        calendar.typeToZman
            .getValue(type)
            .map { it.definition }
            .filterNot { it.calculationMethod in listOf(ZmanAuthority.BEN_ISH_CHAI, ZmanAuthority.TESHUVOS_VEHANHAGOS) }
            .toSet()

    private fun definitions(list: ShitaList) = list.all.map { it.time(calendar).definition }

    private val lists =
        mapOf(
            ZmanType.ALOS to LuachZman.DAWN.library,
            ZmanType.MISHEYAKIR to LuachZman.MISHEYAKIR.library,
            ZmanType.SOF_ZMAN_KRIAS_SHEMA to LuachZman.LATEST_SHEMA.library,
            ZmanType.SOF_ZMAN_TEFILLAH to LuachZman.LATEST_SHACHARIS.library,
            ZmanType.SOF_ZMAN_ACHILAS_CHAMETZ to LuachZman.LATEST_EATING_CHAMETZ.library,
            ZmanType.SOF_ZMAN_BIUR_CHAMETZ to LuachZman.LATEST_BURNING_CHAMETZ.library,
            ZmanType.MINCHA_GEDOLAH to LuachZman.MINCHA_GEDOLAH.library,
            ZmanType.MINCHA_KETANAH to LuachZman.MINCHA_KETANAH.library,
            ZmanType.PLAG_HAMINCHA to LuachZman.PLAG_HAMINCHA.library,
            ZmanType.TZAIS to TZEIS_SHITOS,
            ZmanType.EARLIEST_KIDDUSH_LEVANA to LuachZman.EARLIEST_KIDDUSH_LEVANA.library,
            ZmanType.SOF_ZMAN_KIDDUSH_LEVANA to LuachZman.LATEST_KIDDUSH_LEVANA.library,
        )

    @Test
    fun everyShitaTheLibraryHasIsInItsList() {
        lists.forEach { (type, list) ->
            val ours = definitions(list)
            assertEquals(library(type), ours.toSet(), "$type")
            assertEquals(ours.size, ours.toSet().size, "$type has a shita twice")
        }
        // Of the library's bein hashmashos, those after sunset are Rabbeinu Tam's.
        val afterSunset =
            calendar.typeToZman
                .getValue(ZmanType.BAIN_HASHMASHOS)
                .filter { it.momentOfOccurrence!! > calendar.seaLevelSunset!! }
                .map { it.definition }
        assertEquals(
            afterSunset.toSet(),
            definitions(LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS.library).toSet(),
        )
    }

    @Test
    fun chatzosIsNotHisToChooseSoItsOtherTwoShitosAreLeftOut() {
        val leftOut = library(ZmanType.CHATZOS_HAYOM) - definitions(LuachZman.MIDDAY.library).toSet()
        val known = listOf(calendar.chatzosHayomAsHalfDay, calendar.fixedLocalChatzosHayom)
        assertEquals(known.map { it.definition }.toSet(), leftOut)
    }

    @Test
    fun aKeyIsOneShitas() {
        (LuachZman.entries.map { it.library } + TZEIS_SHITOS).forEach { list ->
            assertEquals(list.all, list.all.map { list.of(it.key) })
        }
    }

    @Test
    fun onlyTheLibrarysVeryLateAndVeryEarlyTimesAreOnlyToBeStricter() {
        fun marked(list: ShitaList) = list.all.filter { it.warning == ShitaWarning.ONLY_STRICTER }.map { it.key }
        val far = listOf("26-degrees", "120-minutes", "120-seasonal-minutes")
        assertEquals(far, marked(LuachZman.DAWN.library))
        assertEquals(far.toSet(), marked(TZEIS_SHITOS).toSet())
        assertEquals(listOf("mga-120-minutes"), marked(LuachZman.LATEST_SHEMA.library))
        assertEquals(listOf("mga-120-minutes"), marked(LuachZman.LATEST_SHACHARIS.library))
        // All but those that end near sunset, and the Magen Avraham's by 60 minutes.
        val plag = LuachZman.PLAG_HAMINCHA.library
        val free = plag.all.map { it.key } - marked(plag).toSet()
        assertEquals(
            listOf(
                "gra",
                "feinstein-gra",
                "baal-hatanya",
                "ahavat-shalom",
                "ohr-hachaim",
                "16.1-degrees-to-7.083-degrees",
                "ateret-torah",
                "mga-60-minutes",
            ),
            free,
        )
    }

    @Test
    fun theOthersTheLibraryWarnsOfInWordsHaveItsWarning() {
        val warned =
            (LuachZman.entries.map { it.library } + TZEIS_SHITOS).flatMap { it.all }.groupBy({ it.warning }) { it.key }
        val askARav = listOf("13.5-seasonal-minutes", "4.42-degrees", "4.66-degrees", "4.8-degrees")
        assertEquals(askARav, warned[ShitaWarning.ASK_A_RAV])
        assertEquals(listOf("66-seasonal-minutes"), warned[ShitaWarning.GREAT_NEED])
        assertEquals(listOf("50-minutes"), warned[ShitaWarning.NEW_YORK])
    }

    @Test
    fun aNamedShitaIsToldByItsNameAndTheOthersByTheirMeasure() {
        fun measure(
            list: ShitaList,
            key: String,
        ) = list.of(key)!!.measure
        val gra = Measure.By(Authority.GRA)
        val baalHatanya = Measure.By(Authority.BAAL_HATANYA)
        val shema = LuachZman.LATEST_SHEMA.library
        val mincha = LuachZman.MINCHA_GEDOLAH.library
        assertEquals(baalHatanya, measure(shema, "baal-hatanya"))
        assertEquals(Measure.By(Authority.ATERET_TORAH), measure(shema, "ateret-torah"))
        assertEquals(Measure.ByFixedMidday(gra), measure(shema, "feinstein-gra"))
        assertEquals(
            Measure.ByFixedMidday(Measure.MagenAvraham(Measure.Minutes(72.0))),
            measure(shema, "feinstein-mga-72-minutes"),
        )
        assertEquals(
            Measure.LaterOf(Measure.AfterMidday(30.0), baalHatanya),
            measure(mincha, "baal-hatanya-later-of-two"),
        )
        assertEquals(Measure.By(Authority.OHR_HACHAIM), measure(mincha, "ohr-hachaim"))
        assertEquals(Measure.Degrees(16.9), measure(LuachZman.DAWN.library, "16.9-degrees"))
        assertEquals(Measure.Degrees(6.0), measure(TZEIS_SHITOS, "6-degrees"))
        assertEquals(Measure.By(Authority.ATERET_TORAH), measure(TZEIS_SHITOS, "ateret-torah"))
        // Those the library's own words do not tell have a text by their key.
        val unsaid =
            (LuachZman.entries.map { it.library } + TZEIS_SHITOS)
                .flatMap { it.others }
                .filter { it.measure == null }
                .map { it.key }
                .toSet()
        assertEquals(
            setOf(
                "16.1-degrees-to-sunset",
                "16.1-degrees-to-7.083-degrees",
                "3-hours-before-midday",
                "2-hours-before-midday",
                "13.5-minutes-before-7.083-degrees",
            ),
            unsaid,
        )
    }

    /** So that no key stands beside another's time. */
    @Test
    fun theKeyOfAMeasureFromSunriseOrSunsetSaysIt() {
        fun Double.plain() = "$this".removeSuffix(".0")

        fun key(measure: Measure?) =
            when (measure) {
                is Measure.Degrees -> "${measure.degrees.plain()}-degrees"
                is Measure.Minutes -> "${measure.minutes.plain()}-minutes"
                is Measure.SeasonalMinutes -> "${measure.minutes.plain()}-seasonal-minutes"
                is Measure.By -> measure.authority.key
                else -> "$measure"
            }
        listOf(LuachZman.DAWN.library, LuachZman.MISHEYAKIR.library, TZEIS_SHITOS).forEach { list ->
            assertEquals(list.all.map { it.key }, list.all.map { key(it.measure) })
        }
    }

    @Test
    fun tzeisByAShitaIsWhenTheLibraryHasIt() {
        TZEIS_SHITOS.all.forEach { shita ->
            val rules = TimeRules(nightfall = TwilightRule.ByShita(shita))
            assertEquals(shita.time(calendar).momentOfOccurrence, KosherZmanim(rules).day(date, brooklyn).nightfall)
            assertEquals(rules, ZmanimTable.timeRules(TimeRules(), ZmanimTable.rows(rules, TimeRules())::get))
        }
        // One this version does not have is the starting value.
        assertEquals(TimeRules(), ZmanimTable.timeRules(TimeRules()) { "shita:1-degree" })
        assertTrue(startingClock.rules.nightfall is TwilightRule.MinutesAfterSunset)
    }
}
