package app.fortyseah.engine.facts

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PeriodKind
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.testing.History
import app.fortyseah.testing.REMINDED
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.zmanim.plusDays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A mikvah entered by day for that night: until its nightfall she has not immersed (ADR 0120); synthetic. */
class MikvahEnteredAheadTest {
    /** Mikvah night of the sample separation. */
    private val thursday = LocalDate(2026, 12, 10)
    private val afternoon = "2026-12-10T15:00"

    /** The mikvah of [night] entered before it, which the app saves at its nightfall. */
    private fun History.mikvahAhead(night: LocalDate) = apply { add(EntryType.MIKVAH, nightfall(night)) }

    /** What Today, the day cards and the tints say at [now], but for the entry itself and the tint of its evening. */
    private fun History.standing(now: String) =
        snapshot(at(now), REMINDED).run {
            val days = (-2..1).map { date.plusDays(it) }
            listOf(today.kind, today.view.ring, today.view.askRav, today.sevenDay, sevenDaysSoFar, ravQuestions) +
                (days - date).map(::tints) + days.map { day(it).copy(entryIds = emptyList()) }
        }

    @Test
    fun untilNightfallNothingChangesButThatItIsEntered() {
        val histories =
            mapOf(
                afternoon to sampleSeparation(),
                "2027-10-11T14:00" to postponedSeparation(),
                // Its night moved for an Or Zarua onah, from January 31 to February 1.
                "2027-02-01T14:00" to
                    History().apply {
                        sighting("2027-01-03T10:00")
                        sighting("2027-01-20T10:00")
                        hefsek("2027-01-24T15:00")
                    },
                // A bedikah on day 7 before sunrise, which counts for no day once the day is over.
                "2027-01-14T14:00" to
                    History().apply {
                        sighting("2027-01-03T10:00")
                        hefsek("2027-01-07T15:00")
                        bedikah("2027-01-14T06:30")
                    },
            )
        for ((now, history) in histories) {
            val before = history.standing(now)
            val due = history.snapshot(history.at(now), REMINDED).mikvahNights
            val night = due.tonight
            history.mikvahAhead(night)
            assertEquals(before, history.standing(now), now)
            assertEquals(due, history.snapshot(history.at(now), REMINDED).mikvahNights, now)
            val today = history.snapshot(history.at(now), REMINDED).today
            assertEquals(history.entries.last().id, today.mikvahEnteredId, now)
            assertTrue(StatusLine.MikvahEntered(nightfall(night), night) in today.view.lines, now)
        }
    }

    @Test
    fun fromNightfallItCounts() {
        val history = sampleSeparation().mikvahAhead(thursday)
        for ((now, kind) in listOf(-1 to PeriodKind.SEVEN_DAYS, 0 to PeriodKind.PERMITTED)) {
            val today = history.snapshot(nightfall(thursday) + now.minutes).today
            assertEquals(kind, today.kind)
            assertEquals(kind == PeriodKind.PERMITTED, today.mikvahEnteredId == null)
        }
    }

    @Test
    fun itsReminderIsNoLongerNeeded() {
        val history = sampleSeparation()

        fun reminds() = history.snapshot(history.at(afternoon)).occasions(1).any { it is Occasion.Mikvah }
        assertTrue(reminds())
        history.mikvahAhead(thursday)
        assertFalse(reminds())
    }

    @Test
    fun theRemindersOfTheWeeksAfterItAreSetAsSoonAsItIsEntered() {
        // Entered on Friday Dec 11 for that night, Shabbat: the phone may not open the app again before the next onahs.
        val friday = thursday.plusDays(1)
        val history = sampleSeparation("2026-12-04T14:00").mikvahAhead(friday)

        fun ahead(now: Instant) =
            history.snapshot(now).occasions(Engine.LOOK_AHEAD_DAYS).filter {
                it.at > nightfall(friday) &&
                    it !is Occasion.BedikahDay
            }
        val entered = history.snapshot(history.at("2026-12-11T14:00")).occasions(Engine.LOOK_AHEAD_DAYS)
        assertTrue(ahead(nightfall(friday)).any { it is Occasion.OnahStart })
        assertEquals(ahead(nightfall(friday)), ahead(history.at("2026-12-11T14:00")))
        val shabbat = entered.filterIsInstance<Occasion.Rest>().first { nightfall(friday) in it }
        assertEquals(RestState.SeparatedPart(listOf(shabbat.at..<nightfall(friday))), shabbat.state)
    }

    @Test
    fun theDaysAheadStandOnItAndNotOnAnEstimateOfTheFirstNight() {
        // Entered on Friday, a day after mikvah night: Friday is permitted from its own nightfall.
        val friday = thursday.plusDays(1)
        val history = sampleSeparation().mikvahAhead(friday)
        val snapshot = history.snapshot(history.at("2026-12-11T14:00"))
        val shade = snapshot.tints(friday).shades.single()
        val dayLength = 24 * 60f
        val local = (nightfall(friday) - history.at("2026-12-11T00:00")).inWholeMinutes
        assertEquals(local / dayLength, shade.end, absoluteTolerance = 1 / dayLength)
        assertEquals(emptyList(), snapshot.tints(friday.plusDays(1)).shades)
        assertEquals(listOf(history.entries.last().id), snapshot.day(friday).entryIds)
    }

    @Test
    fun aShailahStillOpenKeepsHerSeparatedUntilTheAnswer() {
        val times = listOf("2026-12-09T10:00", "2026-12-10T16:00")
        val enteredBy =
            listOf<History.() -> Unit>(
                { mikvahAhead(thursday) },
                { mikvah("2026-12-10T20:00") },
                { mikvah("2026-12-12T20:00") },
            )
        for ((asked, enter) in times.flatMap { asked -> enteredBy.map { asked to it } }) {
            val history = sampleSeparation().apply { shailah(asked) }.apply(enter)
            val night = history.at("2026-12-12T21:00")

            fun answered(outcome: ShailahOutcome) = history.snapshot(night).preview("shailah-3", outcome)
            assertEquals(
                Tone.SHAILAH_HELD,
                history
                    .snapshot(night)
                    .today.view.tone,
                asked,
            )
            assertEquals(Tone.PERMITTED, answered(ShailahOutcome.CONTINUE).tone, asked)
            assertEquals(Tone.NIDDAH, answered(ShailahOutcome.NIDDAH).tone, asked)
        }
    }

    @Test
    fun aShailahOfAnEarlierCycleKeepsHerSeparatedToo() {
        val history = sampleSeparation().apply { shailah("2026-12-09T10:00") }
        history.mikvah("2026-12-10T20:00")
        history.sighting("2026-12-27T10:00")
        history.hefsek("2026-12-31T15:00")
        history.mikvah("2027-01-07T20:00")
        val snapshot = history.snapshot(history.at("2027-01-08T12:00"))
        assertEquals(Tone.SHAILAH_HELD, snapshot.today.view.tone)
        assertEquals(Tone.PERMITTED, snapshot.preview("shailah-3", ShailahOutcome.CONTINUE).tone)
    }

    @Test
    fun aSightingAfterItCancelsItWithNothingToAskAbout() {
        val history = sampleSeparation().mikvahAhead(thursday).apply { sighting("2026-12-10T16:00") }
        for (now in listOf("2026-12-10T16:30", "2026-12-10T21:00")) {
            val today = history.snapshot(history.at(now)).today
            assertEquals(PeriodKind.NIDDAH, today.kind, now)
            assertNull(today.mikvahEnteredId, now)
            assertTrue(today.view.lines.none { it is StatusLine.Cautioned }, now)
        }
    }

    @Test
    fun itCountsFromNightfallWhereSheIs() {
        val history = sampleSeparation().mikvahAhead(thursday)
        assertTrue(nightfall(thursday, miami) > nightfall(thursday))

        fun kind(
            at: Instant,
            where: Place,
        ) = history.snapshot(at, where = where).today.kind
        val between = nightfall(thursday) + 10.minutes
        assertEquals(PeriodKind.PERMITTED, kind(between, brooklyn))
        assertNotEquals(PeriodKind.PERMITTED, kind(between, miami))
        assertEquals(PeriodKind.PERMITTED, kind(nightfall(thursday, miami), miami))
    }

    /** With each of the two places first: night is at 5:40 PM in Brooklyn and at 6:43 PM in Miami. */
    private val places = listOf(brooklyn, miami)

    @Test
    fun aSightingIsBeforeOrAfterItByTheNightfallWhereSheSawIt() {
        // At 6 PM it is night in Brooklyn and not yet in Miami, wherever the mikvah was entered and she is later.
        fun views(
            seen: Place,
            where: Place,
            mikvah: Pair<Instant, Place>?,
        ) = sampleSeparation().run {
            mikvah?.let { (at, there) -> add(EntryType.MIKVAH, at, where = there) }
            add(EntryType.SIGHTING, at("2026-12-10T18:00"), where = seen)
            listOf("2026-12-10T21:00", "2026-12-11T12:00").map { snapshot(at(it), where = where).today.view }
        }
        for (seen in places) {
            val immersed = (nightfall(thursday) + 1.minutes to brooklyn).takeIf { seen == brooklyn }
            for (where in places) {
                for (entered in places) {
                    val case = "entered in ${entered.label}, seen in ${seen.label}, later in ${where.label}"
                    val ahead = nightfall(thursday, entered) to entered
                    assertEquals(views(seen, where, immersed), views(seen, where, ahead), case)
                }
            }
        }
    }

    @Test
    fun aSecondOneInAnotherCityDoesNotMakeItCountSooner() {
        val history = sampleSeparation().mikvahAhead(thursday)
        history.add(EntryType.MIKVAH, nightfall(thursday, miami), where = miami)
        val between = nightfall(thursday) + 10.minutes
        assertNotEquals(PeriodKind.PERMITTED, history.snapshot(between, where = miami).today.kind)
    }

    @Test
    fun theNoteBeforeShabbatStillSaysToPrepareForIt() {
        val friday = thursday.plusDays(1)
        val history = sampleSeparation("2026-12-04T14:00").mikvahAhead(friday)
        val shabbat =
            history
                .snapshot(history.at("2026-12-11T10:00"))
                .occasions(1)
                .filterIsInstance<Occasion.Rest>()
                .single { nightfall(friday) in it }
        assertEquals(nightfall(friday), shabbat.mikvahNight)
    }

    @Test
    fun aHefsekTheSameDayAsTheSightingThatCancelsItAsksNothing() {
        val history =
            sampleSeparation().mikvahAhead(thursday).apply {
                sighting("2026-12-10T14:00")
                hefsek("2026-12-10T16:00")
            }
        for (now in listOf("2026-12-10T21:00", "2026-12-11T12:00")) {
            val today = history.snapshot(history.at(now)).today
            assertEquals(PeriodKind.SEVEN_DAYS, today.kind, now)
            assertTrue(!today.view.askRav && today.view.lines.none { it is StatusLine.Cautioned }, "$now ${today.view}")
        }
    }

    @Test
    fun aNightPostponedToALaterDateIsNamedOnceTheSevenDaysAreOver() {
        val history = postponedSeparation()

        val day7 = LocalDate(2027, 10, 10)

        fun postponedFrom(
            night: LocalDate,
            now: String,
        ) = history.snapshot(history.at(now)).mikvahNights.postponedFrom(night)
        assertNull(postponedFrom(day7, "2027-10-10T14:00"), "day 7")
        assertEquals(day7.plusDays(1), postponedFrom(day7, "2027-10-10T22:00"), "the night before it")
        assertNull(postponedFrom(day7.plusDays(-1), "2027-10-10T22:00"), "a night of the seven days does not count")
        assertNull(postponedFrom(day7, "2027-10-11T14:00"), "its own day")
    }
}
