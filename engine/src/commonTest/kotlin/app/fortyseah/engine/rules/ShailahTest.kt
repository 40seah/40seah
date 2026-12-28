package app.fortyseah.engine.rules

import app.fortyseah.engine.facts.Action
import app.fortyseah.testing.History
import app.fortyseah.testing.flagKinds
import app.fortyseah.zmanim.Onah
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A shailah during the seven days, and its three states: pending, OK, niddah. */
class ShailahTest {
    private val PresetId.bedikahSetsVestos get() =
        Presets
            .of(this)
            .vestos.bedikahBlood.setsVestos

    /** Synthetic: a sighting on Sunday 2027-01-03, a hefsek on Thursday, and what [and] adds. */
    private fun sevenDays(and: History.() -> Unit = {}): History =
        History().apply {
            sighting("2027-01-03T10:00")
            hefsek("2027-01-07T15:00")
            and()
        }

    private fun sevenDaysWithShailah(outcome: ShailahOutcome = ShailahOutcome.PENDING): History =
        sevenDays { shailah("2027-01-10T08:00", outcome) }

    private fun separationAnd(and: History.() -> Unit = {}): Timeline =
        sevenDays(and).timeline("2027-01-01", "2027-03-01")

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
        val ok = h.snapshot(now).preview("shailah-3", ShailahOutcome.CONTINUE)
        assertEquals(sevenDays().snapshot(now).today.view, ok.today)
        assertFalse(ok.isSighting)
        val niddah = h.snapshot(now).preview("shailah-3", ShailahOutcome.NIDDAH)
        assertEquals(Action.HEFSEK, niddah.today.action)
        assertTrue(niddah.isSighting)
    }

    @Test
    fun aPreviewSaysWhenNiddahIsNoSighting() {
        // Before the hefsek, and that evening, when a bedikah that was not clean cancels it.
        for (asked in listOf("2027-01-06T10:00", "2027-01-07T21:00")) {
            val h = sevenDays { add(EntryType.SHAILAH, asked, aboutBedikah = true) }
            val preview = h.snapshot(h.at("2027-01-07T22:00")).preview("shailah-3", ShailahOutcome.NIDDAH)
            assertFalse(preview.isSighting, asked)
        }
    }

    /** Synthetic: three periods, each with its hefsek and mikvah, and shailahs of the first found again in April. */
    @Test
    fun anOldShailahIsShownForWhatItsOwnTimeWas() {
        val h =
            History().apply {
                listOf("2027-01-03T10:00", "2027-02-03T10:00", "2027-03-05T10:00").forEach { cycle(it) }
                spotting("2027-01-05T10:00")
                shailah("2027-01-10T08:00")
            }
        val april = h.snapshot(h.at("2027-04-01T12:00"))
        val (kept, open) = h.entries.filter { it.type == EntryType.SHAILAH }
        assertTrue(april.awaitedHefsekAt(kept.at))
        assertFalse(april.awaitedHefsekAt(open.at))
        assertEquals(setOf(open.id), april.openShailahs)
        assertTrue(april.preview(open.id, ShailahOutcome.NIDDAH).isSighting)
        assertFalse(april.preview(kept.id, ShailahOutcome.NIDDAH).isSighting)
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
        val a = ok.timeline("2027-01-01", "2027-03-01")
        val b = separationAnd()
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
                    // Only the day it is on is added: no period or note, and no onah or vest but a bedikah's, by the
                    // preset.
                    assertEquals(EntryDay(LocalDate(2026, 12, 18), Onah.DAY), with.entryDays["shailah-2"], "$id")
                    assertEquals(alone.periods, with.periods, "$id")
                    assertEquals(alone.flags, with.flags, "$id")
                    if (id.bedikahSetsVestos && answer == answered.first()) continue
                    assertEquals(alone.onahs, with.onahs, "$id")
                    assertEquals(alone.vestStarts, with.vestStarts, "$id")
                }
            }
        }
    }

    /** Synthetic: a spot answered niddah, and in the wait after it, or on the hefsek's evening, blood on a bedikah. */
    @Test
    fun bloodOnABedikahBeforeAHefsekSetsAVestByThePreset() {
        for (id in PresetId.bases) {
            for (hefsek in listOf(null, "2027-01-07T15:00")) {
                fun timeline(and: History.() -> Unit) =
                    History()
                        .apply {
                            spotting("2027-01-03T10:00", ShailahOutcome.NIDDAH)
                            hefsek?.let { hefsek(it) }
                            and()
                        }.timeline("2027-01-01", "2027-02-28", Presets.of(id))
                val t = timeline { bloodOnBedikah("2027-01-07T21:00") }
                val case = "$id, hefsek $hefsek"
                assertEquals(1, t.cycles.size, case)
                val vest = listOf(LocalDate(2027, 1, 8)).filter { id.bedikahSetsVestos }
                assertEquals(vest, t.vestStarts.map { it.slot.dayDate }, case)
                // A sighting after it is of the same flow once it set the vest, and sets its own where it did not.
                val then = timeline { bloodOnBedikah("2027-01-07T21:00").also { sighting("2027-01-10T10:00") } }
                assertEquals(
                    vest.ifEmpty { listOf(LocalDate(2027, 1, 10)) },
                    then.vestStarts.map { it.slot.dayDate },
                    case,
                )
            }
        }
    }

    /** Synthetic: after a sighting, blood on a bedikah that cancels a hefsek, or 20 days into the wait. */
    @Test
    fun bloodOnABedikahOfAnotherFlowSetsAVestByThePreset() {
        for (id in PresetId.bases) {
            fun vestDays(and: History.() -> Unit) =
                sevenDays(and).timeline("2027-01-01", "2027-02-28", Presets.of(id)).vestStarts.map { it.slot.dayDate }
            val sighting = LocalDate(2027, 1, 3)
            val cancels = LocalDate(2027, 1, 8)
            assertEquals(
                listOf(sighting) + listOf(cancels).filter { id.bedikahSetsVestos },
                vestDays { bloodOnBedikah("2027-01-07T21:00").also { bloodOnBedikah("2027-01-08T10:00") } },
                "$id, the hefsek's evening",
            )
            // A sighting after that hefsek sets one in every preset, unless the bedikah did.
            assertEquals(
                listOf(sighting, if (id.bedikahSetsVestos) cancels else LocalDate(2027, 1, 10)),
                vestDays { bloodOnBedikah("2027-01-07T21:00").also { sighting("2027-01-10T10:00") } },
                "$id, a sighting after it",
            )
            val late =
                History().apply {
                    sighting("2027-01-03T10:00")
                    bloodOnBedikah("2027-01-23T10:00")
                    bloodOnBedikah("2027-01-24T10:00")
                }
            val t = late.timeline("2027-01-01", "2027-02-28", Presets.of(id))
            assertEquals(1, t.cycles.size, "$id")
            assertEquals(
                listOf(sighting) + listOf(LocalDate(2027, 1, 23)).filter { id.bedikahSetsVestos },
                t.vestStarts.map { it.slot.dayDate },
                "$id, weeks later",
            )
        }
    }
}
