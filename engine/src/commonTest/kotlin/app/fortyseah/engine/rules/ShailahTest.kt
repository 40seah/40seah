package app.fortyseah.engine.rules

import app.fortyseah.testing.History
import app.fortyseah.testing.flagKinds
import app.fortyseah.zmanim.Onah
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
    fun aPendingShailahKeepsCountingAndTheMikvahStaysNext() {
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
        assertEquals("shailah-3", status.pendingShailah?.entryId)
        assertEquals(t.cycles.single().mikvahNight, status.pendingShailah?.until)
        assertEquals(t.cycles.single().mikvahNight, assertIs<NextEntry.Mikvah>(status.next).night)
    }

    @Test
    fun aPreviewShowsWhereEachAnswerLeads() {
        val h = sevenDaysWithShailah()
        val now = h.at("2027-01-10T12:00")
        val ok =
            app.fortyseah.engine.Engine.previewShailah(
                h.entries,
                Presets.of(PresetId.CHASSIDISH),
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
                Presets.of(PresetId.CHASSIDISH),
                h.place,
                now,
                "shailah-3",
                ShailahOutcome.NIDDAH,
            )
        assertEquals(PeriodKind.NIDDAH, niddah.kind)
        assertEquals(LocalDate(2027, 1, 10), assertIs<NextEntry.Hefsek>(niddah.next).earliestDate)
        // The stored entries are unchanged.
        assertEquals("shailah-3", h.status("2027-01-10T12:00").pendingShailah?.entryId)
    }

    @Test
    fun aMikvahWhileAShailahIsPendingIsFlagged() {
        val h = sevenDaysWithShailah()
        h.mikvah("2027-01-14T20:00")
        assertTrue(FlagKind.MIKVAH_WITH_SHAILAH_PENDING in h.timeline("2027-01-01", "2027-01-31").flagKinds())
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
        assertEquals("shailah-1", pending.status("2027-01-04T12:00").pendingShailah?.entryId)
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
    fun aNiddahAnswerWaitsTheFullMinimumBeforeTheHefsek() {
        val h = History().apply { shailah("2027-01-03T10:00", ShailahOutcome.NIDDAH) }
        assertEquals(
            LocalDate(2027, 1, 7),
            h
                .timeline("2027-01-01", "2027-01-05")
                .cycles
                .single()
                .earliestHefsekDate,
        )
    }

    /** Synthetic: a sighting on Sunday 2027-01-03, a hefsek on Thursday, and what [and] adds. */
    private fun separationAnd(and: History.() -> Unit = {}): Timeline =
        History()
            .apply {
                sighting("2027-01-03T10:00")
                hefsek("2027-01-07T15:00")
                and()
            }.timeline("2027-01-01", "2027-03-01")

    @Test
    fun aSpotBeforeTheHefsekHoldsNoMikvah() {
        assertEquals(separationAnd(), separationAnd { spotting("2027-01-06T10:00") })
    }

    @Test
    fun aSpotAfterTheHefsekStillWaits() {
        val t = separationAnd { spotting("2027-01-10T08:00") }
        assertEquals(listOf("shailah-3"), t.pendingShailahIds)
        assertEquals(listOf("shailah-3"), t.cycles.single().pendingShailahIds)
        assertTrue(t.cycles.single().mikvahHeld)
    }

    @Test
    fun anyOtherQuestionBeforeTheHefsekStillHoldsTheMikvah() {
        for (aboutBedikah in listOf(true, false)) {
            val t = separationAnd { add(EntryType.SHAILAH, "2027-01-06T10:00", aboutBedikah = aboutBedikah) }
            assertEquals(listOf("shailah-3"), t.pendingShailahIds, "about a bedikah: $aboutBedikah")
            assertTrue(t.cycles.single().mikvahHeld, "about a bedikah: $aboutBedikah")
        }
    }

    @Test
    fun niddahBeforeAHefsekBeginsNothingHoweverLate() {
        val day20 = "2026-12-18T10:00"
        for (id in PresetId.bases) {
            // Synthetic: a birth or a spot answered niddah, and on day 20 of the wait another answer of niddah.
            val begins =
                listOf<History.() -> Unit>(
                    { add(EntryType.BIRTH, "2026-11-29T10:00") },
                    { spotting("2026-11-29T10:00", ShailahOutcome.NIDDAH) },
                )
            val answered =
                listOf<History.() -> Entry>(
                    { bloodOnBedikah(day20) },
                    { spotting(day20, ShailahOutcome.NIDDAH) },
                    { shailah(day20, ShailahOutcome.NIDDAH) },
                )
            for (begin in begins) {
                for (answer in answered) {
                    fun timeline(and: History.() -> Unit) =
                        History().apply(begin).apply(and).timeline("2026-11-01", "2027-03-01", Presets.of(id))
                    val alone = timeline {}
                    val with = timeline { answer() }
                    assertEquals(1, with.cycles.size, "$id")
                    assertEquals(
                        alone.cycles.single().earliestHefsekDate,
                        with.cycles.single().earliestHefsekDate,
                        "$id",
                    )
                    // Only the day it is on is added: no period, onah, vest or note.
                    assertEquals(EntryDay(LocalDate(2026, 12, 18), Onah.DAY), with.entryDays["shailah-2"], "$id")
                    assertEquals(alone.periods, with.periods, "$id")
                    assertEquals(alone.onahs, with.onahs, "$id")
                    assertEquals(alone.vestStarts, with.vestStarts, "$id")
                    assertEquals(alone.flags, with.flags, "$id")
                }
            }
        }
    }
}
