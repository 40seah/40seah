package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryDay
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.History
import app.fortyseah.testing.mikvahAhead
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The day each entry of the last periods counts for, which an update is compared by (ADR 0124); synthetic. */
class EntryDaysTest {
    private fun History.days(now: String = "2027-02-28T12:00") = snapshot(at(now)).entryDays

    /** The day [entry] counts for; it fails where the engine says nothing of it. */
    private fun History.dayOf(entry: Entry): EntryDay? = days().also { assertTrue(entry.id in it, "$it") }[entry.id]

    private fun day(
        date: String,
        onah: Onah? = null,
    ) = EntryDay(LocalDate.parse(date), onah)

    @Test
    fun aSightingCountsForItsOnahAHefsekForItsDayAndAMikvahForItsNight() {
        val history = sampleCycle()
        assertEquals(
            listOf(day("2026-11-29", Onah.DAY), day("2026-12-03"), day("2026-12-10", Onah.NIGHT)),
            history.entries.map { history.dayOf(it) },
        )
    }

    @Test
    fun aSightingAfterMidnightIsOfTheNightThatBeganTheEveningBefore() {
        val history = History()
        assertEquals(day("2026-11-29", Onah.NIGHT), history.dayOf(history.sighting("2026-11-30T02:00")))
    }

    @Test
    fun whatCountsAsASightingHasItsOnahToo() {
        for ((type, outcome) in listOf(
            EntryType.BIRTH to ShailahOutcome.PENDING,
            EntryType.MISCARRIAGE to ShailahOutcome.PENDING,
            EntryType.SHAILAH to ShailahOutcome.NIDDAH,
        )) {
            val history = History()
            val entry = history.add(type, "2026-11-29T22:00", outcome)
            assertEquals(day("2026-11-29", Onah.NIGHT), history.dayOf(entry), "$type")
        }
    }

    @Test
    fun aHefsekAfterSunsetCountsForTheNextDay() {
        val history = sampleSighting()
        assertEquals(day("2026-12-04"), history.dayOf(history.hefsek("2026-12-03T17:30")))
    }

    @Test
    fun aHefsekTooEarlyOrWithNoPeriodDoesNotCount() {
        val history = sampleSighting()
        val early = history.hefsek("2026-11-30T15:00")
        history.hefsek("2026-12-03T15:00")
        history.mikvah("2026-12-10T20:00")
        val notExpected = history.hefsek("2026-12-12T15:00")
        assertNull(history.dayOf(early))
        assertNull(history.dayOf(notExpected))
    }

    @Test
    fun aMikvahBeforeTheSevenDaysEndedDoesNotCount() {
        val history = sampleSeparation()
        assertNull(history.dayOf(history.mikvah("2026-12-09T20:00")))
    }

    @Test
    fun aBedikahOfTheSevenDaysCountsForItsDayOnlyInItsTime() {
        val history = sampleSeparation()
        val inTime = history.bedikah("2026-12-04T09:00")
        val asked = history.add(EntryType.SHAILAH, "2026-12-05T09:00", aboutBedikah = true)
        val afterSunset = history.bedikah("2026-12-06T17:30")
        assertEquals(day("2026-12-04"), history.dayOf(inTime))
        assertEquals(day("2026-12-05"), history.dayOf(asked))
        assertNull(history.dayOf(afterSunset))
    }

    @Test
    fun aBedikahOutsideTheSevenDaysCountsForNone() {
        val history = sampleCycle()
        assertNull(history.dayOf(history.bedikah("2026-12-29T10:00")))
    }

    @Test
    fun whatNoRuleGivesADayIsLeftOut() {
        val history = sampleCycle()
        val stain = history.shailah("2026-12-30T10:00", ShailahOutcome.CONTINUE)
        assertFalse(stain.id in history.days())
    }

    @Test
    fun aMikvahEnteredAheadIsLeftOutUntilItsNightfall() {
        val night = LocalDate(2026, 12, 10)
        val history = sampleSeparation().mikvahAhead(night)
        val mikvah = history.entries.last()
        assertFalse(mikvah.id in history.days("2026-12-10T15:00"))
        assertEquals(EntryDay(night, Onah.NIGHT), history.snapshot(nightfall(night) + 1.minutes).entryDays[mikvah.id])
    }

    @Test
    fun onlyTheLastThreePeriodsAreInItASightingInTheSevenDaysBeginningNone() {
        val history = History()
        listOf("2026-10-01T10:00", "2026-10-29T10:00", "2026-11-26T10:00").forEach(history::cycle)
        val third = history.entries.first()
        assertNotNull(history.dayOf(third))
        history.sighting("2026-12-24T10:00")
        history.hefsek("2026-12-28T13:00")
        history.sighting("2026-12-31T10:00")
        assertEquals(
            history.entries
                .drop(3)
                .map { it.id }
                .toSet(),
            history.days().keys,
        )
    }

    @Test
    fun withNoPeriodThereIsNothing() {
        assertEquals(emptyMap(), History().days())
        assertEquals(emptyMap(), History().apply { hefsek("2026-12-03T15:00") }.days())
    }
}
