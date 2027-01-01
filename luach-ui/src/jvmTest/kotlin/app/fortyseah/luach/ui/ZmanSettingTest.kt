package app.fortyseah.luach.ui

import app.fortyseah.design.res.decrease
import app.fortyseah.design.text.onOff
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.tzeis_shabbos
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.places.Place
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.read
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.res.sun_never_rises
import app.fortyseah.zmanim.ui.res.sun_never_sets
import app.fortyseah.zmanim.ui.res.zman_earlier_shitos
import app.fortyseah.zmanim.ui.res.zman_yours
import app.fortyseah.zmanim.ui.res.zmanim_this_friday
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** From the sheet of a zman to where its shita is set, and back. */
class ZmanSettingTest : ScreenshotTests(::luachPalette) {
    private val today = LocalDate(2026, 12, 28)
    private val june = LocalDate(2027, 6, 10)
    private val model = TestApp().openAt()

    private fun byHeightInTzfat() = TestApp().openAt().apply { goByHeightOf(tzfat) }

    private fun dateText(date: LocalDate) = read { shortDateText(date) }

    /** The time that [zman] is at on [date] by his shita, as a row has it. */
    private fun timeOf(
        zman: LuachZman,
        date: LocalDate,
        place: Place = brooklyn,
    ): String {
        val at = assertNotNull(model.shitos.timeOf(ZmanimTable.key(zman), date, place))
        return read { timeText(at, place.timeZone) }
    }

    @Test
    fun candleLightingGoesFrom18To15MinutesFromItsSheet() {
        val friday = LocalDate(2027, 1, 1)
        onSheet(model, Zman.CANDLE_LIGHTING, friday) {
            assertTrue("4:21\u00A0PM" in texts(), "${texts()}")
            tap("18 minutes before shkiah")
            repeat(3) { tapIcon(string(DesignRes.string.decrease)) }
            goBack()
            assertTrue("15 minutes before shkiah" in texts(), "${texts()}")
            assertTrue("4:24\u00A0PM" in texts(), "${texts()}")
        }
        assertEquals(15, model.shitos.rules.candleLightingMinutes)
    }

    /** Erev Pesach of 2027, a Wednesday, while it is December. */
    @Test
    fun candleLightingsPageIsOfTheSheetsDayAndNotOfThisFriday() {
        val friday = { at: String -> string(ZmanimRes.string.zmanim_this_friday, at) }
        onSheet(model, Zman.CANDLE_LIGHTING, LocalDate(2027, 4, 21)) {
            val before = texts().single { it == "7:23\u00A0PM" }
            tap("18 minutes before shkiah")
            assertTrue("Wed, Apr\u00A021: $before" in texts(), "${texts()}")
            assertFalse(friday("4:21\u00A0PM") in texts(), "${texts()}")
            repeat(3) { tapIcon(string(DesignRes.string.decrease)) }
            assertTrue("Wed, Apr\u00A021: 7:26\u00A0PM" in texts(), "${texts()}")
        }
        model.openZman = null
        onScreen(model) { assertTrue(friday("4:24\u00A0PM") in texts(), "from Settings: ${texts()}") }
    }

    /** In Tromsø the sun does not set or does not rise, and in Fairbanks candles are lit past 12 AM, on another date. */
    @Test
    fun candleLightingsPageSaysInTheFarNorthWhatTheSheetDoes() {
        val cases =
            listOf(
                Triple(tromso, LocalDate(2027, 6, 11), string(ZmanimRes.string.sun_never_sets)),
                Triple(tromso, LocalDate(2026, 12, 25), string(ZmanimRes.string.sun_never_rises)),
                Triple(fairbanks, LocalDate(2027, 6, 18), dateText(LocalDate(2027, 6, 19))),
            )
        for ((place, friday, note) in cases) {
            // Today, behind the sheet, is a day on which the sun rises and sets.
            val north = TestApp("2026-11-10T12:00").openAt(place)
            val at = north.zmanSheet(Zman.CANDLE_LIGHTING, friday, place, north.now()).mine.at
            onSheet(north, Zman.CANDLE_LIGHTING, friday) {
                assertTrue(texts().any { it.endsWith(note) }, "$note in ${texts()}")
            }
            onPageOf(north, Zman.CANDLE_LIGHTING) {
                val said = listOfNotNull(at?.let { read { timeText(it, place.timeZone) } }, note).joinToString(" · ")
                assertTrue("${dateText(friday)}: $said" in texts(), "$said in ${texts()}")
            }
        }
    }

    @Test
    fun aShitaPickedFromTheSheetIsTheSheetsOwnOnceHeGoesBack() =
        onSheet(model, LuachZman.DAWN) {
            tap("16.1°")
            assertEquals<LuachPage>(LuachPage.OfZman(ZmanimTable.key(LuachZman.DAWN)), model.pages.pages.last())
            tap("90 minutes")
            goBack()
            model.assertNoPageOpen()
            assertEquals(LuachZman.DAWN to today, model.openZman)
            tap("90 minutes")
            assertTrue(isChosen("90 minutes"), "his own row is the one that is tapped: ${texts()}")
        }

    @Test
    fun theOtherShitosOfTheSheetOpenNothing() =
        onSheet(model, LuachZman.DAWN) {
            tapIcon(string(ZmanimRes.string.zman_earlier_shitos))
            tap("90 minutes")
            model.assertNoPageOpen()
            assertEquals(emptyList(), model.shitos.changed())
        }

    @Test
    fun aZmanWithOneShitaOpensNothing() =
        onSheet(model, LuachZman.MIDDAY) {
            // Its name, as it has one way: on the sheet's title and on the row.
            tap("Chatzos")
            model.assertNoPageOpen()
        }

    /** At the later of his tzeis and 8.5 degrees, by the name of the one it is at, and by his where they are the same. */
    @Test
    fun havdalahSaysWhatItIsAtAndOpensTzeis() {
        val shabbos = LocalDate(2026, 12, 26)
        val yours = string(ZmanimRes.string.zman_yours)
        val cases =
            listOf(
                Triple("72-minutes", listOf("72 minutes", yours), "5:47\u00A0PM"),
                Triple("8.5-degrees", listOf("8.5°", yours), "5:21\u00A0PM"),
                Triple("6-degrees", listOf("8.5°"), "5:21\u00A0PM"),
            )
        for ((tzeis, said, at) in cases) {
            model.goBy(tzeis)
            onSheet(model, Zman.HAVDALAH, shabbos) {
                assertEquals(
                    said,
                    listOf("72 minutes", "8.5°", "6°", yours).filter { it in texts() },
                    "$tzeis ${texts()}",
                )
                assertTrue(at in texts(), "$tzeis ${texts()}")
                tap(said.first())
                assertEquals<LuachPage>(LuachPage.OfZman(CalendarTime.NIGHTFALL.key), model.pages.pages.last())
                assertTrue(string(Res.string.tzeis_shabbos, "8.5°") in texts(), "${texts()}")
                goBack()
                assertEquals(Zman.HAVDALAH to shabbos, model.openZman)
                assertTrue(at in texts(), "$tzeis ${texts()}")
            }
        }
    }

    @Test
    fun netzAndShkiahOpenTheirPageOnlyWhereHeCanPickTheHeight() {
        readTheCityList()
        val inTzfat = TestApp().openAt(tzfat)
        for (zman in listOf(Zman.SUNRISE, Zman.SUNSET)) {
            inTzfat.shitos.byHeight = false
            onSheet(inTzfat, zman) {
                tap(bySeaLevel)
                assertEquals<LuachPage>(LuachPage.Card.NETZ_AND_SHKIAH, inTzfat.pages.pages.last())
                tap(byHeightOfTzfat)
                goBack()
                assertEquals(zman to today, inTzfat.openZman)
                assertTrue(byHeightOfTzfat in texts(), "${texts()}")
            }
            onSheet(model, zman) {
                tap(bySeaLevel)
                model.assertNoPageOpen()
            }
        }
    }

    @Test
    fun thePageHasTheTimesOfTheSheetsDayAndSaysWhichItIs() {
        val dawn = LuachZman.DAWN
        assertNotEquals(timeOf(dawn, today), timeOf(dawn, june))
        onSheet(model, dawn, june) {
            tap("16.1°")
            assertTrue(dateText(june) in texts(), "${texts()}")
            assertTrue(texts().any { it.endsWith(timeOf(dawn, june)) }, "${texts()}")
            assertFalse(texts().any { it.endsWith(timeOf(dawn, today)) }, "${texts()}")
        }
        model.openZman = null
        onPageOf(model, dawn) {
            assertTrue(texts().any { it.endsWith(timeOf(dawn, today)) }, "${texts()}")
            assertFalse(dateText(today) in texts(), "from Settings it is today's without a word: ${texts()}")
        }
    }

    @Test
    fun netzAndShkiahsPageHasTheTimesOfTheSheetsDay() {
        val inTzfat = byHeightInTzfat()
        onSheet(inTzfat, Zman.SUNRISE, june) {
            tap(byHeightOfTzfat)
            assertTrue(dateText(june) in texts(), "${texts()}")
            val times =
                inTzfat.shitos.clock
                    .sunDay(june, tzfat)
                    .times
            val netz = read { timeText(checkNotNull(Zman.SUNRISE.on(times)), tzfat.timeZone) }
            assertTrue(texts().any { "$netz\n" in it }, "$netz in ${texts()}")
        }
    }

    @Test
    fun netzAndShkiahsPageClosesOnceHeIsWhereThereIsNothingToPick() {
        readTheCityList()
        val travels = byHeightInTzfat()
        onSheet(travels, Zman.SUNRISE) {
            tap(byHeightOfTzfat)
            // Another town with a height, which is read only now.
            travels.pickPlace(jerusalem)
            render()
            assertEquals<LuachPage>(LuachPage.Card.NETZ_AND_SHKIAH, travels.pages.pages.last())
            assertTrue(bySeaLevel in texts(), "${texts()}")
            travels.pickPlace(brooklyn)
            render()
            travels.assertNoPageOpen()
        }
    }

    @Test
    fun kiddushLevanasSheetGoesToTheDayItIsOnByTheShitaHePicked() {
        val zman = LuachZman.EARLIEST_KIDDUSH_LEVANA

        fun dayFrom(date: LocalDate) =
            generateSequence(date) { it.plusDays(1) }
                .first { model.shitos.timeOf(ZmanimTable.key(zman), it, brooklyn) != null }
        val bySeven = dayFrom(today)
        onSheet(model, zman, bySeven) {
            tap("7 days after the molad")
            tap("3 days after the molad")
            val byThree = assertNotNull(model.openZman).second
            assertTrue(byThree < bySeven && byThree >= bySeven.plusDays(-5), "$byThree, from $bySeven")
            assertTrue(dateText(byThree) in texts(), "the page says the day it went to: ${texts()}")
            goBack()
            assertTrue(dateText(byThree) in texts(), "${texts()}")
            assertTrue(timeOf(zman, byThree) in texts(), "${texts()}")
        }
    }

    @Test
    fun aZmanTurnedOffHasNoSheetToGoBackTo() {
        val zman = LuachZman.MISHEYAKIR
        model.goBy("11-degrees", zman)
        val off = read { onOff(false) }
        onSheet(model, zman) {
            tap("11°")
            tap(off)
            tap("11°")
            goBack()
            assertEquals(zman to today, model.openZman, "on again, it is where he came from")
            tap("11°")
            tap(off)
            goBack()
            assertNull(model.openZman)
            assertFalse("11°" in texts(), "${texts()}")
        }
    }

    @Test
    fun everyZmanThatSettingsListsOpensItsPageFromItsSheet() {
        val opened =
            (Zman.entries + LuachZman.entries).mapNotNull { it.setting as? LuachPage.OfZman }
        assertEquals((ZmanChoice.DAILY + ZmanChoice.OCCASIONAL).toSet(), opened.map { it.key }.toSet())
    }
}
