package app.fortyseah.engine.facts

import app.fortyseah.engine.facts.WhenWasIt.Days
import app.fortyseah.engine.facts.WhenWasIt.Known
import app.fortyseah.engine.facts.WhenWasIt.NowOrEarlier
import app.fortyseah.engine.facts.WhenWasIt.TimeOf
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.EntryType.BEDIKAH
import app.fortyseah.engine.rules.EntryType.BIRTH
import app.fortyseah.engine.rules.EntryType.HEFSEK
import app.fortyseah.engine.rules.EntryType.MIKVAH
import app.fortyseah.engine.rules.EntryType.MISCARRIAGE
import app.fortyseah.engine.rules.EntryType.SHAILAH
import app.fortyseah.engine.rules.EntryType.SIGHTING
import app.fortyseah.places.Place
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WhenWasItTest {
    private fun History.ask(
        type: EntryType,
        now: String,
        aboutBedikah: Boolean = false,
    ) = snapshot(at(now)).whenWasIt(type, aboutBedikah)

    private fun day(december: Int) = LocalDate(2026, 12, december)

    private fun december(days: IntRange) = days.map(::day)

    private fun april(days: IntRange) = days.map { LocalDate(2027, 4, it) }

    @Test
    fun aHefsekAfterShabbosIsOfFridayOrShabbos() {
        val history = sampleSighting()
        assertEquals(Days(december(4..5)), history.ask(HEFSEK, "2026-12-05T19:00"))
        assertEquals(Days(december(4..6)), history.ask(HEFSEK, "2026-12-06T09:00"))
        assertEquals(Known, history.ask(HEFSEK, "2026-12-06T13:00"))
        assertEquals(Known, history.ask(HEFSEK, "2026-12-04T14:00"), "before Shabbos")
    }

    @Test
    fun aDayTooEarlyForAHefsekIsLeftOut() {
        // Synthetic: the earliest day for a hefsek is Shabbos Dec 5, so there is only one day to mean.
        val history = History().apply { sighting("2026-12-01T10:00") }
        assertEquals(Known, history.ask(HEFSEK, "2026-12-05T19:00"))
    }

    @Test
    fun aHefsekIsOfNoDayWhoseTimeWasOverBeforeTheSighting() {
        // Synthetic: a sighting in the seven days, on Friday between candle lighting and sunset, may have its hefsek at
        // once, but Friday's time for one ended at candle lighting.
        val history = sampleSeparation().apply { sightingAfterSunset(day(4), -5) }
        assertEquals(Known, history.ask(HEFSEK, "2026-12-05T19:00"))
        assertEquals(Days(december(5..6)), history.ask(HEFSEK, "2026-12-06T09:00"))
    }

    @Test
    fun aHefsekThatIsNotDueIsNotAskedAbout() {
        assertEquals(Known, sampleSeparation().ask(HEFSEK, "2026-12-05T19:00"))
    }

    @Test
    fun yomTovAndShabbosInARowAreOneStretchByHerCity() {
        // Pesach 5787: Thursday and Friday, April 22 and 23, then Shabbos. In Eretz Yisrael only Thursday is Yom Tov.
        fun history(place: Place) = History(place).apply { sighting("2027-04-14T10:00") }
        assertEquals(Days(april(21..24)), history(brooklyn).ask(HEFSEK, "2027-04-24T22:00"))
        assertEquals(Days(april(21..25)), history(brooklyn).ask(HEFSEK, "2027-04-25T09:00"))
        assertEquals(Days(april(23..24)), history(jerusalem).ask(HEFSEK, "2027-04-24T22:00"))
    }

    @Test
    fun aMikvahIsAskedAboutByEveryNightOfAThreeDayStretch() {
        // Synthetic: mikvah night is the evening Pesach begins, April 21.
        val due = mikvahDue(LocalDate(2027, 4, 21))
        assertEquals(Days(april(21..24)), due.ask(MIKVAH, "2027-04-24T22:00"))
        assertEquals(Known, due.ask(MIKVAH, "2027-04-21T22:00"), "one night")
    }

    @Test
    fun aBedikahAfterSunsetInTheCleanDaysIsOfTheDayThatEnded() {
        // Synthetic: day 1 is Friday Dec 4 and day 7 Thursday Dec 10.
        val history = sampleSeparation()
        assertEquals(Known, history.ask(BEDIKAH, "2026-12-08T15:00"))
        assertEquals(TimeOf(day(8)), history.ask(BEDIKAH, "2026-12-08T21:00"))
        assertEquals(TimeOf(day(8)), history.ask(BEDIKAH, "2026-12-09T00:30"))
        assertEquals(Known, history.ask(BEDIKAH, "2026-12-09T09:00"), "the next day's has begun")
        assertEquals(TimeOf(day(10)), history.ask(BEDIKAH, "2026-12-10T21:00"), "day 7")
        assertEquals(TimeOf(day(5)), history.ask(BEDIKAH, "2026-12-05T19:00"), "also after Shabbos")
        assertEquals(Known, history.ask(BEDIKAH, "2026-12-03T21:00"), "the evening of the hefsek")
        assertEquals(Known, sampleCycle().ask(BEDIKAH, "2026-12-10T21:00"), "after the mikvah")
    }

    @Test
    fun aShailahAboutABedikahIsAskedAboutAsTheBedikah() {
        // Synthetic: day 3 is Sunday Dec 6 and day 5 Tuesday Dec 8.
        val history = sampleSeparation()
        assertEquals(TimeOf(day(8)), history.ask(SHAILAH, "2026-12-08T21:00", aboutBedikah = true))
        assertEquals(TimeOf(day(8)), history.ask(SHAILAH, "2026-12-09T00:30", aboutBedikah = true))
        assertEquals(Known, history.ask(SHAILAH, "2026-12-08T21:00"), "about something else")
        assertEquals(NowOrEarlier, history.ask(SHAILAH, "2026-12-06T09:00", aboutBedikah = true), "after Shabbos")
    }

    @Test
    fun whatHasATimeIsNowOrEarlierAfterShabbos() {
        val asked = listOf(SIGHTING, SHAILAH, BEDIKAH, BIRTH, MISCARRIAGE)
        for (type in EntryType.entries - HEFSEK - MIKVAH) {
            val expected = if (type in asked) NowOrEarlier else Known
            assertEquals(expected, sampleCycle().ask(type, "2026-12-12T19:00"), "$type")
            assertEquals(Known, sampleCycle().ask(type, "2026-12-15T19:00"), "$type on a Tuesday")
        }
    }
}
