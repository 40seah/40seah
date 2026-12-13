package app.fortyseah.ui.model

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.HefsekDeadline
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RuleKind
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.engine.time.KosherZmanim
import app.fortyseah.engine.time.Onah
import app.fortyseah.engine.time.TwilightRule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RuleCardsTest {
    @Test
    fun everyRuleHasOneCard() {
        val keys = RuleCards.all.map { it.key }
        assertEquals(SettingsCodec.names - SettingsCodec.PRESET, keys)
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun everyChoiceAndNumberIsAcceptedOnCustom() {
        val custom = Presets.custom()
        RuleCards.all.forEach { card ->
            val values =
                when (val kind = card.kind) {
                    RuleKind.Toggle -> listOf("true", "false")
                    is RuleKind.Choice -> kind.options
                    is RuleKind.Number -> listOf(kind.range.first)
                    RuleKind.Twilight -> listOf("minutes:50", "degrees:8.5")
                }.map { it.toString() }
            values.forEach { value ->
                val changed = assertNotNull(RuleCards.change(custom, card.key, value), "${card.key} = $value")
                assertEquals(value, RuleCards.value(changed, card.key))
            }
        }
    }

    @Test
    fun namedPresetAndBadValuesAreRefused() {
        assertNull(RuleCards.change(Presets.standardAshkenazi, "separation.minimum-days", "4"))
        val custom = Presets.custom()
        assertNull(RuleCards.change(custom, "separation.minimum-days", "13"))
        assertNull(RuleCards.change(custom, "separation.missing-entries-after-days", "5"))
        assertNull(RuleCards.change(custom, "time.nightfall", "minutes:abc"))
        val changed = assertNotNull(RuleCards.change(custom, "separation.hefsek-deadline", "sunset"))
        assertEquals(HefsekDeadline.SUNSET, changed.separation.hefsekDeadline)
        val degrees = assertNotNull(RuleCards.change(custom, "time.nightfall", "degrees:8.5"))
        assertEquals(TwilightRule.DegreesBelowHorizon(8.5), degrees.time.nightfall)
    }

    @Test
    fun twilightSteps() {
        val minutes = TwilightValue.parse("minutes:72")
        assertEquals("minutes:73", minutes.step(up = true).encode())
        val degrees = minutes.switchUnit()
        assertEquals("degrees:8.5", degrees.encode())
        assertEquals("degrees:8.4", degrees.step(up = false).encode())
        assertEquals("degrees:16.1", TwilightValue.parse("degrees:16.1").encode())
        assertEquals("degrees:8", TwilightValue(true, 8.0).encode())
    }
}

class ZmanimListTest {
    private val brooklyn = Place(40.6501, -73.9496, "America/New_York")
    private val zmanim = KosherZmanim(Presets.standardAshkenazi.time)

    private fun rows(
        date: LocalDate,
        full: Boolean = false,
    ): List<Zman> {
        val next = LocalDate.fromEpochDays(date.toEpochDays() + 1)
        return zmanimRows(
            zmanim.day(date, brooklyn),
            zmanim.calendarDay(date, false),
            zmanim.calendarDay(next, false),
            full,
        ).map { it.zman }
    }

    @Test
    fun weekdayFridayShabbos() {
        assertEquals(listOf(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL), rows(LocalDate(2026, 12, 9)))
        assertEquals(
            listOf(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL),
            rows(LocalDate(2026, 12, 11)),
        )
        assertEquals(
            listOf(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL, Zman.HAVDALAH),
            rows(LocalDate(2026, 12, 12)),
        )
        assertEquals(Zman.entries.toList() - Zman.CANDLE_LIGHTING - Zman.HAVDALAH, rows(LocalDate(2026, 12, 9), true))
    }

    @Test
    fun yomTovNextToShabbos() {
        // Pesach 2027 begins Thursday April 22 in the diaspora: Thu and Fri are Yom Tov, then Shabbos.
        assertTrue(Zman.CANDLE_LIGHTING in rows(LocalDate(2027, 4, 21)))
        val thursday = rows(LocalDate(2027, 4, 22))
        assertTrue(Zman.CANDLE_LIGHTING !in thursday && Zman.HAVDALAH !in thursday)
        assertTrue(Zman.HAVDALAH in rows(LocalDate(2027, 4, 24)))
    }

    @Test
    fun nextIsTheFirstStillToCome() {
        val date = LocalDate(2026, 12, 9)
        val times = zmanim.day(date, brooklyn)
        val list =
            zmanimRows(
                times,
                zmanim.calendarDay(date, false),
                zmanim.calendarDay(LocalDate(2026, 12, 10), false),
                false,
            )
        assertEquals(Zman.SUNSET, nextZman(list, times.sunrise!! + kotlin.time.Duration.parse("1h")))
        assertNull(nextZman(list, times.nightfall!! + kotlin.time.Duration.parse("1h")))
    }
}

class PastPeriodsTest {
    private val brooklyn = Place(40.6501, -73.9496, "America/New_York")

    @Test
    fun newestFirstNoDuplicatesAtMostSix() {
        var list = emptyList<PastPeriod>()
        (1..8).forEach { list = PastPeriods.add(list, PastPeriod(LocalDate(2026, it, 3), Onah.DAY)) }
        list = PastPeriods.add(list, PastPeriod(LocalDate(2026, 8, 3), Onah.NIGHT))
        assertEquals(6, list.size)
        assertEquals(LocalDate(2026, 8, 3), list.first().date)
        assertEquals(Onah.NIGHT, list.first().onah)
        assertEquals(list.sortedByDescending { it.date }, list)
    }

    @Test
    fun savedTimesFallInTheirOnah() {
        val rules = Presets.standardAshkenazi.time
        val clock = HalachicClock(rules)
        val date = LocalDate(2026, 11, 2)
        val day = clock.boundaries(date, brooklyn)
        val dayAt = PastPeriods.instant(PastPeriod(date, Onah.DAY), day)
        val nightAt = PastPeriods.instant(PastPeriod(date, Onah.NIGHT), day)
        assertEquals(Onah.DAY, clock.classify(dayAt, brooklyn).onah)
        assertEquals(Onah.NIGHT, clock.classify(nightAt, brooklyn).onah)
        assertEquals(date, nightAt.toLocalDateTime(brooklyn.timeZone).date)
    }
}
