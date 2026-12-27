package app.fortyseah.engine.facts

import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.mikvahAhead
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A shailah with no answer when she enters the mikvah keeps her separated until it has one (ADR 0120); synthetic. */
class OpenShailahTest {
    /** Mikvah night of the sample separation. */
    private val thursday = LocalDate(2026, 12, 10)

    private fun asked(at: String = "2026-12-09T10:00") = sampleSeparation().apply { shailah(at) }

    /** [asked], the mikvah in its time, and a second separation up to its seven days, its day 7 January 7. */
    private fun askedACycleAgo() =
        asked().apply {
            mikvah("2026-12-10T20:00")
            sighting("2026-12-27T10:00")
            hefsek("2026-12-31T15:00")
        }

    /** Today's line for the shailah asked at [asked], December 9 unless told otherwise. */
    private fun waiting(
        id: String = "shailah-3",
        asked: LocalDate = LocalDate(2026, 12, 9),
    ) = StatusLine.ShailahPending(id, asked)

    private fun History.toneAt(now: String) = snapshot(at(now)).today.view.tone

    private fun History.toneIfAnswered(
        now: String,
        outcome: ShailahOutcome,
    ) = snapshot(at(now)).preview("shailah-3", outcome).tone

    @Test
    fun sheIsSeparatedUntilTheAnswerHoweverSheEnteredTheMikvah() {
        val entered =
            listOf<History.() -> Unit>(
                { mikvahAhead(thursday) },
                { mikvah("2026-12-10T20:00") },
                { mikvah("2026-12-12T20:00") },
            )
        val now = "2026-12-12T21:00"
        for (at in listOf("2026-12-09T10:00", "2026-12-10T16:00", "2026-12-10T19:00")) {
            for (enter in entered) {
                val history = asked(at).apply(enter)
                assertEquals(Tone.SHAILAH_HELD, history.toneAt(now), at)
                assertEquals(Tone.PERMITTED, history.toneIfAnswered(now, ShailahOutcome.CONTINUE), at)
                assertEquals(Tone.NIDDAH, history.toneIfAnswered(now, ShailahOutcome.NIDDAH), at)
            }
        }
    }

    @Test
    fun withTwoOpenAnOkToOneLeavesHerWaitingForTheOther() {
        val history =
            askedACycleAgo().apply {
                shailah("2027-01-05T10:00")
                mikvah("2027-01-07T20:00")
            }
        val now = "2027-01-08T12:00"
        assertEquals(Tone.SHAILAH_HELD, history.toneIfAnswered(now, ShailahOutcome.CONTINUE))
        val snapshot = history.snapshot(history.at(now))
        assertEquals(waiting("shailah-7", LocalDate(2027, 1, 5)), snapshot.today.view.standing, "the latest is named")
    }

    /** Asked in Jerusalem on the 10th, when it was still the 9th at home. */
    @Test
    fun theLineNamesTheDateWhereSheAsked() {
        val history = sampleSeparation()
        val home = history.at("2026-12-09T23:00")
        history.add(EntryType.SHAILAH, home, where = TestPlaces.jerusalem)
        assertEquals(
            waiting(asked = thursday),
            history
                .snapshot(home)
                .today.view.lines
                .last(),
        )
    }

    @Test
    fun aNightASightingCancelledIsHeldByNothing() {
        val history = asked("2026-12-05T10:00").apply { sighting("2026-12-09T10:00") }
        assertFalse(history.snapshot(history.at("2026-12-09T12:00")).day(thursday).mikvahHeld)
    }

    @Test
    fun aShailahHoldsNoNightOfACycleBeforeIt() {
        // No mikvah was entered on the first mikvah night, and a period began after it.
        val history =
            sampleSeparation().apply {
                sighting("2026-12-14T10:00")
                hefsek("2026-12-18T15:00")
                shailah("2026-12-20T10:00")
            }
        val snapshot = history.snapshot(history.at("2026-12-21T12:00"))
        assertFalse(snapshot.day(thursday).mikvahHeld)
        assertTrue(snapshot.day(LocalDate(2026, 12, 25)).mikvahHeld)
    }

    @Test
    fun aSightingAfterMikvahNightLeavesTheHatchEndingAtIt() {
        val history = asked().apply { sighting("2026-12-14T10:00") }
        val snapshot = history.snapshot(history.at("2026-12-15T12:00"))
        assertEquals(1, snapshot.tints(thursday).pending.size)
        assertEquals(emptyList(), snapshot.tints(thursday.plusDays(2)).pending)
    }

    @Test
    fun afterTheMikvahEveryViewSaysSheWaits() {
        val history = asked().apply { mikvah("2026-12-10T20:00") }
        val snapshot = history.snapshot(history.at("2026-12-13T12:00"))
        assertEquals(listOf<StatusLine>(waiting()), snapshot.today.view.lines)
        for (days in 1..5) {
            assertEquals(waiting(), snapshot.day(thursday.plusDays(days)).standing, "$days days after")
        }
        assertEquals(listOf(0f..1f), snapshot.tints(thursday.plusDays(1)).pending)
        assertTrue(snapshot.day(thursday).mikvahHeld)
        val friday = history.snapshot(history.at("2026-12-11T12:00")).occasions(2).filterIsInstance<Occasion.Rest>()
        assertEquals(RestState.AllSeparated, friday.first().state)
    }

    @Test
    fun theDaysAheadShowTheMikvahOnTimeAndTheAnswerOk() {
        val history = asked("2026-12-06T10:00")
        val snapshot = history.snapshot(history.at("2026-12-07T12:00"))
        for (days in listOf(1, 6, 10)) {
            assertIs<StatusLine.NextOnah>(snapshot.day(thursday.plusDays(days)).standing, "$days days after")
        }
        assertTrue(snapshot.day(thursday).mikvahHeld)
        history.mikvahAhead(thursday)
        val entered = history.snapshot(history.at("2026-12-10T15:00"))
        assertEquals(
            waiting(asked = LocalDate(2026, 12, 6)),
            entered.day(thursday.plusDays(1)).standing,
            "once it is entered",
        )
    }

    @Test
    fun anOlderShailahHoldsTheNextMikvahToo() {
        val history = askedACycleAgo()
        val snapshot = history.snapshot(history.at("2027-01-03T12:00"))
        assertTrue(snapshot.mikvahNights.held)
        assertTrue(snapshot.day(LocalDate(2027, 1, 7)).mikvahHeld)
        assertTrue(snapshot.occasions(7).none { it is Occasion.Mikvah })
        history.mikvah("2027-01-07T20:00")
        assertEquals(Tone.SHAILAH_HELD, history.toneAt("2027-01-08T12:00"))
    }

    @Test
    fun aSightingBeforeTheMikvahEndsTheWait() {
        for (at in listOf("2026-12-10T16:00", "2026-12-10T19:00")) {
            val history =
                asked(at).apply {
                    sighting("2026-12-11T10:00")
                    hefsek("2026-12-15T15:00")
                }
            val due = history.snapshot(history.at("2026-12-17T12:00"))
            assertTrue(!due.mikvahNights.held && due.occasions(7).any { it is Occasion.Mikvah }, at)
            assertFalse(
                due.today.view.lines
                    .any { it is StatusLine.ShailahPending },
                at,
            )
            history.mikvah("2026-12-22T20:00")
            assertEquals(Tone.PERMITTED, history.toneAt("2026-12-25T12:00"), at)
            // Also once the cycle is too long ago to be in the timeline.
            val later = history.snapshot(history.at("2027-02-10T12:00")).today.view
            assertFalse(later.lines.any { it is StatusLine.ShailahPending }, "$at ${later.lines}")
        }
    }
}
