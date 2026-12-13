package app.fortyseah.engine.rules

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A shailah during the seven days, and its three states: pending, OK, niddah. */
class ShailahTest {
    private fun sevenDaysWithShailah(outcome: ShailahOutcome = ShailahOutcome.PENDING): History =
        History().apply {
            sighting("2027-01-03T10:00")
            hefsek("2027-01-07T15:00")
            shailah("2027-01-10T08:00", outcome)
        }

    @Test
    fun aPendingShailahKeepsCountingAndTheButtonOpensIt() {
        val h = sevenDaysWithShailah()
        val t = h.timeline("2027-01-01", "2027-01-31")
        assertEquals(listOf("shailah-3"), t.pendingShailahIds)
        assertEquals(listOf("shailah-3"), t.cycles.single().pendingShailahIds)
        val span = t.pendingShailahs.single()
        assertEquals(h.at("2027-01-10T08:00"), span.at)
        assertEquals(t.cycles.single().mikvahNight, span.until)
        assertEquals(
            LocalDate(2027, 1, 14),
            t.cycles
                .single()
                .sevenDays
                .last(),
        )

        val status = h.status("2027-01-11T12:00")
        assertEquals(PeriodKind.SEVEN_DAYS, status.kind)
        assertEquals(4, status.sevenDaysDay)
        val next = assertIs<NextEntry.Shailah>(status.next)
        assertEquals("shailah-3", next.entryId)
        assertEquals(t.cycles.single().mikvahNight, next.mikvahNight)
    }

    @Test
    fun aPreviewShowsWhereEachAnswerLeads() {
        val h = sevenDaysWithShailah()
        val now = h.at("2027-01-10T12:00")
        val ok =
            app.fortyseah.engine.Engine.previewShailah(
                h.entries,
                Presets.standardAshkenazi,
                h.place,
                now,
                "shailah-3",
                ShailahOutcome.CONTINUE,
            )
        assertEquals(
            h
                .timeline("2027-01-01", "2027-01-31")
                .cycles
                .single()
                .mikvahNight,
            assertIs<NextEntry.Mikvah>(ok.next).night,
        )
        val niddah =
            app.fortyseah.engine.Engine.previewShailah(
                h.entries,
                Presets.standardAshkenazi,
                h.place,
                now,
                "shailah-3",
                ShailahOutcome.NIDDAH,
            )
        assertEquals(PeriodKind.NIDDAH, niddah.kind)
        assertEquals(LocalDate(2027, 1, 10), assertIs<NextEntry.Hefsek>(niddah.next).earliestDate)
        // The stored entries are unchanged.
        assertIs<NextEntry.Shailah>(h.status("2027-01-10T12:00").next)
    }

    @Test
    fun aMikvahWhileAShailahIsPendingIsFlagged() {
        val h = sevenDaysWithShailah()
        h.mikvah("2027-01-14T20:00")
        assertTrue(FlagKind.MIKVAH_WITH_SHAILAH_PENDING in h.timeline("2027-01-01", "2027-01-31").flags.map { it.kind })
    }

    @Test
    fun anOkAnswerChangesNothing() {
        val ok = sevenDaysWithShailah(ShailahOutcome.CONTINUE)
        val none =
            History().apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
            }
        val a = ok.timeline("2027-01-01", "2027-03-01")
        val b = none.timeline("2027-01-01", "2027-03-01")
        assertEquals(b.periods, a.periods)
        assertEquals(b.onahs, a.onahs)
        assertIs<NextEntry.Mikvah>(ok.status("2027-01-11T12:00").next)
    }

    @Test
    fun aNiddahAnswerRestartsLikeASightingWithoutVestos() {
        val h = sevenDaysWithShailah(ShailahOutcome.NIDDAH)
        val t = h.timeline("2027-01-01", "2027-03-01")
        assertEquals(2, t.cycles.size)
        val restart = t.cycles[1]
        assertTrue(restart.isRestart)
        assertEquals(EntryType.SHAILAH, restart.startType)
        assertEquals(LocalDate(2027, 1, 10), restart.earliestHefsekDate)
        assertTrue(t.onahs.flatMap { it.reasons }.none { it.toString().contains("shailah-3") })
        assertIs<NextEntry.Hefsek>(h.status("2027-01-10T12:00").next)
    }

    @Test
    fun whetherANiddahAnswerSetsVestosIsASetting() {
        val h = sevenDaysWithShailah(ShailahOutcome.NIDDAH)
        val custom = customSeparation { it.copy(shailahNiddahSetsVestos = true) }
        val t = h.timeline("2027-01-01", "2027-03-01", custom)
        assertTrue(t.onahs.flatMap { it.reasons }.any { it is Reason.OnahBeinonis && it.sightingId == "shailah-3" })
    }

    @Test
    fun aShailahWhilePermittedRuledNiddahStartsAPeriod() {
        val h = History()
        h.shailah("2027-01-03T10:00", ShailahOutcome.NIDDAH)
        assertEquals(
            PeriodKind.NIDDAH,
            h
                .timeline("2027-01-01", "2027-01-05")
                .periods
                .last()
                .kind,
        )
        val pending = History().apply { shailah("2027-01-03T10:00") }
        assertIs<NextEntry.Shailah>(pending.status("2027-01-04T12:00").next)
        assertEquals(
            null,
            pending
                .timeline("2027-01-01", "2027-01-05")
                .pendingShailahs
                .single()
                .until,
        )
        assertEquals(PeriodKind.PERMITTED, pending.status("2027-01-04T12:00").kind)
    }

    @Test
    fun theWaitBeforeTheHefsekAfterAPermittedShailahIsASetting() {
        val h = History().apply { shailah("2027-01-03T10:00", ShailahOutcome.NIDDAH) }
        val cycle = { s: HalachicSettings -> h.timeline("2027-01-01", "2027-01-05", s).cycles.single() }
        assertEquals(LocalDate(2027, 1, 7), cycle(Presets.standardAshkenazi).earliestHefsekDate)
        val sameDay = customSeparation { it.copy(minimumDaysAfterShailah = 1) }
        assertEquals(LocalDate(2027, 1, 3), cycle(sameDay).earliestHefsekDate)
    }
}
