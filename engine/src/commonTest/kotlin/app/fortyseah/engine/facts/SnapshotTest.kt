package app.fortyseah.engine.facts

import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MikvahNightAfterRestDay
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.engine.rules.TishaBavPutOff
import app.fortyseah.places.Place
import app.fortyseah.testing.History
import app.fortyseah.testing.REMINDED
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.fairbanks
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.chabadClock
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.customSeparation
import app.fortyseah.testing.lateSunsetSeparation
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.postponedSeparation
import app.fortyseah.testing.restEnd
import app.fortyseah.testing.rests
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.sunset
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The snapshot screens read. The histories are synthetic. */
class SnapshotTest {
    private val settings = Presets.of(PresetId.CHASSIDISH)
    private val clock = chassidishClock

    private fun snapshot(
        history: History,
        now: String,
    ) = Engine.snapshot(history.entries, settings, brooklyn, history.at(now), clock)

    @Test
    fun theDayIsNamedAsPeopleSayIt() {
        // Monday Dec 7 at 9 PM is still Monday, though the Hebrew date has moved on at sunset.
        val monday = snapshot(History(), "2026-12-07T21:00").today
        assertEquals(DayName.Weekday(DayOfWeek.MONDAY), monday.dayName)
        assertEquals(clock.hebrewDate(LocalDate(2026, 12, 8)), monday.hebrewDate)
        // Friday Dec 11: Shabbos from candle lighting, Motzei Shabbos from nightfall Saturday until midnight.
        val friday = clock.boundaries(LocalDate(2026, 12, 11), brooklyn)
        val before = Engine.snapshot(emptyList(), settings, brooklyn, friday.candleLighting - 1.minutes, clock)
        assertEquals(DayName.Weekday(DayOfWeek.FRIDAY), before.today.dayName)
        val lit = Engine.snapshot(emptyList(), settings, brooklyn, friday.candleLighting + 1.minutes, clock)
        assertEquals(DayName.Shabbos, lit.today.dayName)
        val end = nightfall(LocalDate(2026, 12, 12))
        val last = Engine.snapshot(emptyList(), settings, brooklyn, end - 1.minutes, clock)
        assertEquals(DayName.Shabbos, last.today.dayName)
        assertEquals(DayName.MotzeiShabbos, snapshot(History(), "2026-12-12T23:00").today.dayName)
        assertEquals(DayName.Weekday(DayOfWeek.SUNDAY), snapshot(History(), "2026-12-13T00:30").today.dayName)
    }

    @Test
    fun aMinhagWithItsOwnHavdalahRestsPastNightfallUntilIt() {
        val shabbos = LocalDate(2026, 12, 12)
        val nightfall = chabadClock.boundaries(shabbos, brooklyn).nightfall
        val end = chabadClock.restEnd(shabbos)

        fun at(moment: Instant) = History().snapshot(moment, Presets.of(PresetId.CHABAD))
        val afterNightfall = at(nightfall + 1.minutes)
        assertTrue(afterNightfall.resting)
        assertEquals(DayName.Shabbos, afterNightfall.today.dayName)
        assertEquals(DayName.MotzeiShabbos, at(end + 1.minutes).today.dayName)
        assertEquals(end, afterNightfall.rests().first { nightfall < it.ends }.ends)
    }

    @Test
    fun aMikvahNightRightAfterShabbosIsNamedFromTheEndOfShabbos() {
        val chabad = Presets.of(PresetId.CHABAD)

        fun named(
            hefsek: String,
            settings: HalachicSettings = chabad,
        ) = sampleSeparation(hefsek)
            .run { snapshot(at("2026-12-11T10:00"), settings) }
            .rests()
            .first()
            .mikvahNight

        // The seven days end on Shabbos, December 12, and then on Friday, whose night is in Shabbos itself.
        assertEquals(chabadClock.restEnd(LocalDate(2026, 12, 12)).roundedLater(), named("2026-12-05T14:00"))
        val friday = chabadClock.boundaries(LocalDate(2026, 12, 11), brooklyn).nightfall
        assertEquals(friday.roundedLater(), named("2026-12-04T14:00"))
        val thatNight = chabad.separation.copy(mikvahNightAfterRestDay = MikvahNightAfterRestDay.PREPARE_THAT_NIGHT)
        assertNull(named("2026-12-05T14:00", chabad.copy(preset = PresetId.CUSTOM, separation = thatNight)))
    }

    @Test
    fun aMikvahCountsFromTheNightfallOfHerMinhag() {
        // Synthetic: 45 minutes after sunset is past 6° and before 72 minutes.
        val sunset = sunset(LocalDate(2026, 12, 10))
        val history = sampleSeparation("2026-12-03T14:00").apply { add(EntryType.MIKVAH, sunset + 45.minutes) }

        fun permitted(minhag: PresetId) =
            history
                .snapshot(sunset + 2.hours, Presets.of(minhag))
                .today.view.action == Action.SIGHTING
        assertTrue(permitted(PresetId.CHABAD))
        assertFalse(permitted(PresetId.CHASSIDISH))
    }

    @Test
    fun theNextOnahBeinonisIsTheDayItsCardGivesThatReasonFor() {
        val history = sampleSighting()
        val now = snapshot(history, "2026-12-05T12:00")
        val next = assertNotNull(now.nextOnahBeinonis())

        fun beinonis(date: LocalDate) =
            now.day(date).onahs.any { onah -> onah.onah == Onah.DAY && onah.why.any { it is WhyLine.OnahBeinonis } }
        assertTrue(beinonis(next), "$next")
        assertEquals(emptyList(), (now.date..next.plusDays(-1)).filter(::beinonis), "none sooner")
        assertNull(snapshot(History(), "2026-12-05T12:00").nextOnahBeinonis())
    }

    @Test
    fun theDayCardFilesEntriesAndBedikosByTheEnginesDay() {
        // Synthetic: day 1 of the seven days is Friday Dec 4; a bedikah after its sunset is too late for it.
        val history = sampleSeparation().apply { bedikah("2026-12-04T09:00") }
        val late = history.bedikah("2026-12-04T18:00")
        val day = snapshot(history, "2026-12-05T12:00").day(LocalDate(2026, 12, 4))
        val bedikos = assertNotNull(day.sevenDay).bedikos
        assertEquals(1, day.sevenDay?.day)
        assertEquals(listOf(false, true), bedikos.map { it.timing.tooLate })
        assertTrue(late.id in day.entryIds)
    }

    @Test
    fun todayShowsTheBedikosOfTheDayOrThoseAnOnahCallsFor() {
        val history = sampleSeparation()
        val seven = history.snapshot(history.at("2026-12-06T10:00"), REMINDED).today
        assertEquals(3, seven.sevenDay?.day)
        assertNull(seven.afterOnah)
        assertNull(snapshot(history, "2026-12-06T10:00").today.sevenDay, "not reminded of any")
        assertNull(snapshot(sampleSighting(), "2026-12-01T10:00").today.sevenDay)
    }

    @Test
    fun todaysBedikosAreOfTheDayThatEndedUntilTheNextDaysMayBegin() {
        // Synthetic: day 1 is Friday Dec 4 and day 7 Thursday Dec 10; dawn is at about 5:20 AM.
        val history = sampleSeparation()

        fun sevenDay(at: String) = history.snapshot(history.at(at), REMINDED).today.sevenDay

        fun day(at: String) = sevenDay(at)?.day
        assertEquals(listOf(5, 5, 6), listOf("08T21:00", "09T05:00", "09T06:00").map { day("2026-12-$it") })
        assertNull(day("2026-12-04T00:30"), "before day 1's")
        assertEquals(7, day("2026-12-11T00:30"))
        assertNull(day("2026-12-11T08:00"))
        // What she enters now is of its date until midnight.
        assertEquals(
            listOf(true, false, true),
            listOf("08T21:00", "09T00:30", "09T08:00").map { sevenDay("2026-12-$it")?.isToday },
        )
    }

    @Test
    fun theDayInProgressTakesABedikahUntilTheMikvahOrASightingEndsTheSevenDays() {
        fun History.day(now: String) = snapshot(at(now), REMINDED).sevenDayInProgress?.day
        val history = sampleSeparation()
        assertEquals(listOf(5, 6), listOf("08T21:00", "09T06:00").map { history.day("2026-12-$it") })
        assertNull(history.day("2026-12-03T21:00"), "the evening of the hefsek")
        assertNull(sampleCycle().day("2026-12-10T21:00"), "after the mikvah")
        assertNull(history.apply { sighting("2026-12-08T20:00") }.day("2026-12-08T21:00"), "after a sighting")
    }

    @Test
    fun aSightingAfterMidnightLeavesNoBedikosToCheckOff() {
        val history = sampleSeparation().apply { sighting("2026-12-09T00:10") }
        val snapshot = history.snapshot(history.at("2026-12-09T00:30"), REMINDED)
        assertNull(snapshot.today.sevenDay)
        assertTrue(snapshot.sevenDaysSoFar.isEmpty())
        assertEquals(WhenWasIt.Known, snapshot.whenWasIt(EntryType.BEDIKAH, aboutBedikah = false))
    }

    @Test
    fun theCalendarAheadDrawsTheNextStepsOnTime() {
        // A sighting and nothing after: the days ahead show the hefsek and the mikvah on time.
        val ahead = snapshot(sampleSighting(), "2026-12-01T12:00")
        assertEquals(listOf(SeparatedBy.SEVEN_DAYS), ahead.tints(LocalDate(2026, 12, 6)).shades.map { it.by })
        assertTrue(ahead.tints(LocalDate(2026, 12, 15)).shades.isEmpty())
    }

    @Test
    fun aPastPeriodIsClosedByItsLikelyHefsekAndMikvah() {
        val history = History().apply { sighting("2026-11-01T10:00") }
        val start = history.entries.single().at
        val limit = Instant.parse("2026-12-20T12:00:00Z")
        val steps = snapshot(history, "2026-12-20T12:00").closing(start, limit, fitsOnly = true)
        assertEquals(listOf(EntryType.HEFSEK, EntryType.MIKVAH), steps.map { it.first })
        assertTrue(steps.first().second < steps.last().second)
    }

    @Test
    fun theDayCardFilesAHefsekOrMikvahOnTheDayItIsFor() {
        // Synthetic: a mikvah at 00:30 belongs to the evening before, as the entry screen shows it.
        val history = sampleSeparation()
        val mikvah = history.mikvah("2026-12-11T00:30")
        val snapshot = snapshot(history, "2026-12-12T12:00")
        assertTrue(mikvah.id in snapshot.day(LocalDate(2026, 12, 10)).entryIds)
        assertTrue(mikvah.id !in snapshot.day(LocalDate(2026, 12, 11)).entryIds)
    }

    private fun late(
        at: String,
        history: History = lateSunsetSeparation(),
    ) = history.snapshot(history.at(at), REMINDED)

    @Test
    fun beforeASunsetAfterMidnightTodayIsTheDayGoingOut() {
        val night = late("2026-06-17T00:30")
        assertEquals(StatusLine.DayOfSeven(1), night.today.view.standing)
        assertEquals(1, night.today.sevenDay?.day)
        assertEquals(listOf(1), night.sevenDaysSoFar.map { it.day })
        assertEquals(1, late("2026-06-17T01:00").today.sevenDay?.day, "after its sunset too, until day 2's may begin")
        assertEquals(7, late("2026-06-23T00:30").today.sevenDay?.day)
        // The earliest hefsek is on the 14th.
        val sighting = History(fairbanks).apply { sighting("2026-06-10T10:00") }
        val tooSoon = late("2026-06-14T00:20", sighting).today.view.lines
        assertEquals(StatusLine.EarliestHefsek(LocalDate(2026, 6, 14)), tooSoon.last())
        val due = late("2026-06-15T00:20", sighting).today.view.lines
        assertEquals(LocalDate(2026, 6, 14), assertIs<StatusLine.HefsekBy>(due.last()).date)
    }

    @Test
    fun mikvahNightIsTonightUntilItsNightfallAfterMidnight() {
        val evening = LocalDate(2026, 6, 22)
        val tonight = StatusLine.AfterNightfall(nightfall(evening, fairbanks).roundedLater(), evening)
        // Before sunset, and after it.
        listOf("2026-06-22T12:00", "2026-06-23T00:30", "2026-06-23T01:30").forEach { at ->
            val lines = lateSunsetSeparation().todayView(at).lines
            assertEquals(listOf(StatusLine.MikvahTonight, tonight), lines, at)
        }
    }

    @Test
    fun anOnahThatBeginsAfterMidnightIsOfTheEveningBefore() {
        val history = lateSunsetSeparation().apply { mikvah("2026-06-23T02:30") }
        val evening = LocalDate(2026, 7, 8)
        val before = late("2026-07-07T12:00", history).today.view
        assertEquals(StatusLine.NextOnah(Onah.NIGHT, evening, aWeekAway = false), before.standing)
        assertEquals(1, before.permittedDays)
        val today = assertIs<StatusLine.NextOnahToday>(late("2026-07-08T12:00", history).today.view.standing)
        assertEquals(evening, today.date)
        assertEquals(evening.plusDays(1), fairbanks.dateOf(today.start))
    }

    @Test
    fun theDayAfterShabbosIsNotNamedForItWhereNightfallIsAfterMidnight() {
        val sunday = LocalDate(2026, 6, 21)
        assertEquals(sunday, helsinki.dateOf(nightfall(sunday.plusDays(-1), helsinki)))
        val noon = History(helsinki).at("2026-06-21T12:00")
        val name = Engine.snapshot(emptyList(), settings, helsinki, noon, clock).today.dayName
        assertEquals(DayName.Weekday(DayOfWeek.SUNDAY), name)
    }

    @Test
    fun theCardOfTheDayGoingOutIsTodaysUntilItsSunset() {
        val night = late("2026-06-17T00:30")
        assertEquals(StatusLine.DayOfSeven(1), night.day(LocalDate(2026, 6, 16)).standing)
        assertEquals(StatusLine.DayOfSeven(2), night.day(LocalDate(2026, 6, 17)).standing)
    }

    @Test
    fun anEntryAfterMidnightIsListedOnTheCalendarsDateAndTickedOnTheDayItIsFor() {
        val history = lateSunsetSeparation()
        val bedikah = history.bedikah("2026-06-17T00:30")
        val shailah = history.add(EntryType.SHAILAH, "2026-06-17T00:35", aboutBedikah = true)
        val ids = listOf(bedikah.id, shailah.id)
        val snapshot = late("2026-06-17T12:00", history)
        val dayOne = snapshot.day(LocalDate(2026, 6, 16))
        assertEquals(ids, dayOne.sevenDay?.bedikos?.map { it.entryId })
        assertTrue(dayOne.entryIds.none { it in ids })
        assertEquals(ids, snapshot.day(LocalDate(2026, 6, 17)).entryIds)
    }

    @Test
    fun aSightingBeforeASunsetAfterMidnightEndsThatDaysBedikos() {
        val history = lateSunsetSeparation().apply { sighting("2026-06-19T00:30") }
        val after = late("2026-06-19T00:35", history)
        assertNull(after.today.sevenDay)
        assertNull(after.day(LocalDate(2026, 6, 18)).sevenDay)
        assertEquals(2, after.day(LocalDate(2026, 6, 17)).sevenDay?.day)
    }

    /** Where [entry], recorded in Brooklyn, goes in [to] by the snapshot at [now], and the day it is of there. */
    private fun History.moved(
        entry: Entry,
        to: Place,
        now: String,
    ): Pair<Instant, LocalDate> {
        val snapshot = snapshot(this, now)
        val at = snapshot.timeInPlace(entry.type, entry.at, entry.place, to, entry.id)
        return at to snapshot.entryDate(entry.type, at, to)
    }

    /** The nights [history] offers for a mikvah entered at [now], with tonight and whether its nightfall is ahead. */
    private fun assertNights(
        history: History,
        now: String,
        offered: List<LocalDate>,
        tonight: LocalDate,
        ahead: Boolean,
    ) {
        val nights = snapshot(history, now).mikvahNights
        assertEquals(offered to tonight, nights.offered to nights.tonight, now)
        val nightfall = nightfall(tonight).roundedLater()
        assertEquals(nightfall.takeIf { ahead }, nights.countsFrom, now)
    }

    @Test
    fun aMikvahDueIsOfTonightOrOnALaterDayOfLastNightToo() {
        val (wednesday, thursday, friday, shabbos) = (9..12).map { LocalDate(2026, 12, it) }
        // Mikvah night is Thursday Dec 10, with nightfall at 5:40 PM.
        val due = sampleSeparation()
        assertNights(due, "2026-12-09T14:00", emptyList(), wednesday, ahead = false)
        assertNights(due, "2026-12-09T22:00", emptyList(), wednesday, ahead = false)
        for (before in listOf("00:30", "05:59", "14:00", "17:00")) {
            assertNights(due, "2026-12-10T$before", listOf(thursday), thursday, ahead = true)
        }
        for (night in listOf("2026-12-10T18:00", "2026-12-11T00:30", "2026-12-11T05:00")) {
            assertNights(due, night, listOf(thursday), thursday, ahead = false)
        }
        for (day in listOf("08:00", "14:00", "17:00")) {
            assertNights(due, "2026-12-11T$day", listOf(thursday, friday), friday, ahead = true)
        }
        assertNights(due, "2026-12-11T18:00", listOf(friday), friday, ahead = false)
        assertNights(due, "2026-12-12T14:00", listOf(friday, shabbos), shabbos, ahead = true)
    }

    @Test
    fun afterShabbosAMikvahCanBeOfAnyNightSinceItBegan() {
        // Synthetic: mikvah night is Friday Dec 11.
        val due = sampleSeparation("2026-12-04T15:00")
        val (friday, shabbos, sunday) = (11..13).map { LocalDate(2026, 12, it) }
        assertNights(due, "2026-12-12T19:00", listOf(friday, shabbos), shabbos, ahead = false)
        assertNights(due, "2026-12-13T09:00", listOf(friday, shabbos, sunday), sunday, ahead = true)
        // From midday on Sunday, as on any day after mikvah night.
        assertNights(due, "2026-12-13T14:00", listOf(shabbos, sunday), sunday, ahead = true)
    }

    @Test
    fun aMikvahIsNeverOfAYomKippurNight() {
        // Yom Kippur 5787 is on a Monday: after it, Sunday's night cannot be meant; before it, only last night can.
        val monday = LocalDate(2026, 9, 21)
        val onAWeekday = mikvahDue(LocalDate(2026, 9, 17))
        assertNights(onAWeekday, "2026-09-21T20:30", listOf(monday), monday, ahead = false)
        assertNights(onAWeekday, "2026-09-20T14:00", listOf(monday.plusDays(-2)), monday.plusDays(-1), ahead = false)
        // Yom Kippur 5789 is on Shabbos.
        val shabbos = LocalDate(2028, 9, 30)
        assertNights(mikvahDue(LocalDate(2028, 9, 27)), "2028-09-30T20:30", listOf(shabbos), shabbos, ahead = false)
    }

    @Test
    fun aMikvahIsOfATishaBavNightOnlyWhereHerRavKeepsIt() {
        // Tisha B'Av 5786 is on a Thursday. On its night itself she can only mean the night before.
        val thursday = LocalDate(2026, 7, 23)
        val due = mikvahDue(LocalDate(2026, 7, 20))
        assertNights(due, "2026-07-23T14:00", listOf(thursday), thursday, ahead = true)
        assertNights(due, "2026-07-22T22:00", listOf(thursday.plusDays(-2)), thursday.plusDays(-1), ahead = false)
        // Tisha B'Av 5789 is put off from Shabbos to Sunday, July 22, by the setting.
        val putOff = mikvahDue(LocalDate(2029, 7, 19))
        val (friday, shabbos, sunday) = (20..22).map { LocalDate(2029, 7, it) }
        for ((rule, nights) in listOf(
            TishaBavPutOff.MOVES to listOf(friday, sunday),
            TishaBavPutOff.ASK_RAV to listOf(friday, shabbos, sunday),
        )) {
            val settings = customSeparation { it.copy(tishaBavPutOff = rule) }
            val offered = putOff.snapshot(putOff.at("2029-07-22T10:00"), settings).mikvahNights.offered
            assertEquals(nights, offered, "$rule")
        }
    }

    @Test
    fun aNightThatMovedIsOfferedOnItsOwnDate() {
        val moved = postponedSeparation()
        val (tenth, eleventh, twelfth) = (10..12).map { LocalDate(2027, 10, it) }
        assertNights(moved, "2027-10-10T22:00", emptyList(), tenth, ahead = false)
        assertNights(moved, "2027-10-11T14:00", listOf(eleventh), eleventh, ahead = true)
        assertNights(moved, "2027-10-12T14:00", listOf(eleventh, twelfth), twelfth, ahead = true)
    }

    @Test
    fun aMikvahWithNoneDueIsOfTheNightItsTimeGives() {
        val (wednesday, thursday) = (9..10).map { LocalDate(2026, 12, it) }
        for (history in listOf(History(), sampleSighting())) {
            assertNights(history, "2026-12-10T14:00", listOf(wednesday), thursday, ahead = false)
            assertNights(history, "2026-12-10T22:00", listOf(thursday), thursday, ahead = false)
        }
    }

    @Test
    fun tonightIsFoundWhereNightfallComesAfterMidnight() {
        // Synthetic: in Helsinki in June nightfall, 72 minutes after sunset, is past midnight.
        val june = LocalDate(2026, 6, 20)
        val nightfall = nightfall(june, helsinki)
        assertTrue(helsinki.dateOf(nightfall) > june)

        fun nights(at: Instant) = Engine.snapshot(emptyList(), settings, helsinki, at, clock).mikvahNights
        assertEquals(june, nights(nightfall - 1.minutes).tonight)
        assertEquals(june.plusDays(-1), nights(nightfall - 1.minutes).lastNight)
    }

    @Test
    fun aHefsekOrMikvahInAnotherCityIsOfItsOwnDayAtThatDaysUsualTime() {
        val history = sampleSeparation()
        val hefsek = history.entries.last()
        val mikvah = history.mikvah("2026-12-10T20:00")
        val now = "2026-12-13T10:00"
        val snapshot = snapshot(history, now)
        for (entry in listOf(hefsek, mikvah)) {
            val day = snapshot.entryDate(entry.type, entry.at, brooklyn)
            val usual = snapshot.usualTime(entry.type, day, jerusalem, except = entry.id)
            assertEquals(usual to day, history.moved(entry, jerusalem, now), "${entry.type}")
            // One not saved yet has no place among the others to keep.
            assertEquals(usual, snapshot.timeInPlace(entry.type, entry.at, brooklyn, jerusalem), "a new ${entry.type}")
        }
    }

    @Test
    fun aSavedHefsekPassesNoOtherEntryInAnotherCity() {
        // Synthetic: 1 PM in Brooklyn is after sunset in Jerusalem, and 3 PM is before Miami's usual time.
        val history = sampleSighting().apply { sighting("2026-12-04T13:00") }
        val hefsek = history.hefsek("2026-12-04T14:00")
        val next = history.sighting("2026-12-04T15:00")
        val now = "2026-12-05T21:00"
        assertEquals(next.at - 1.milliseconds, history.moved(hefsek, miami, now).first)
        val (at, day) = history.moved(hefsek, jerusalem, now)
        assertEquals(history.at("2026-12-04T13:00") + 1.milliseconds, at)
        assertEquals(LocalDate(2026, 12, 5), day, "its order wins over its day")
    }

    @Test
    fun aMikvahIsHeldInItsOrderButNeverBeforeNightfall() {
        // Synthetic: nightfall in Miami is later than in Brooklyn, after the first of these and before the second.
        val now = "2026-12-13T10:00"
        val nightfall = nightfall(LocalDate(2026, 12, 10), miami)
        for ((next, held) in listOf(nightfall - 5.minutes to false, nightfall + 5.minutes to true)) {
            val history = sampleSeparation()
            val mikvah = history.add(EntryType.MIKVAH, next - 1.minutes)
            history.add(EntryType.SIGHTING, next)
            val at = history.moved(mikvah, miami, now).first
            assertTrue(at >= nightfall)
            assertEquals(held, at == next - 1.milliseconds)
        }
    }

    @Test
    fun anEntryStillWaitingForItsTimeIsAtNoonOfItsDayInAnotherCity() {
        val snapshot = snapshot(History(), "2026-12-13T10:00")
        val noon = History().at("2026-12-04T12:00")
        val there = snapshot.timeInPlace(EntryType.SIGHTING, noon, brooklyn, jerusalem)
        assertEquals(History(jerusalem).at("2026-12-04T12:00"), there)
    }

    @Test
    fun afterTheMikvahTodayHasNothingToCheckOffWhileTheCardKeepsItsRecord() {
        // Synthetic: mikvah night is the evening of day 7, Thursday Dec 10; once she has gone, Today shows no ticks.
        val history = sampleSeparation().apply { mikvah("2026-12-10T19:00") }
        val snapshot = snapshot(history, "2026-12-10T20:00")
        assertNull(snapshot.today.sevenDay)
        assertEquals(7, snapshot.day(LocalDate(2026, 12, 10)).sevenDay?.day)
    }

    @Test
    fun theWeekdayByADateIsTheDayItselfOrTheLastBeforeShabbosAndYomTov() {
        val snapshot = snapshot(History(), "2027-01-07T12:00")
        assertEquals(LocalDate(2027, 1, 7), snapshot.weekdayBy(LocalDate(2027, 1, 7)))
        assertEquals(LocalDate(2027, 1, 8), snapshot.weekdayBy(LocalDate(2027, 1, 9)))
        // Pesach is on Thursday and Friday, then Shabbos: all three go back to Wednesday.
        for (day in 22..24) assertEquals(LocalDate(2027, 4, 21), snapshot.weekdayBy(LocalDate(2027, 4, day)))
    }

    @Test
    fun aPastDaysCardSaysWhatStoodThen() {
        // Synthetic: the hefsek of Thursday Dec 3 did not count, so on that day she waited.
        val cancelled = sampleSeparation().apply { bloodOnBedikah("2026-12-03T16:00") }
        val thursday = snapshot(cancelled, "2026-12-06T12:00").day(LocalDate(2026, 12, 3))
        assertEquals(StatusLine.AwaitingHefsek, thursday.standing)
        assertEquals(listOf("hefsek-2", "shailah-3"), thursday.entryIds)
        // One that counts stands, also after a bedikah that morning that was not clean, on any day for one.
        for (date in listOf(LocalDate(2026, 12, 3), LocalDate(2026, 12, 4))) {
            val good = sampleSeparation("${date}T15:00").apply { bloodOnBedikah("${date}T10:00") }
            assertEquals(StatusLine.HefsekToday, snapshot(good, "2026-12-06T12:00").day(date).standing, "$date")
        }
        // A bedikah not clean on Shabbos says nothing of the Friday before it.
        val history = sampleSighting()

        fun friday() = snapshot(history, "2026-12-06T12:00").day(LocalDate(2026, 12, 4))
        val alone = friday()
        history.bloodOnBedikah("2026-12-05T10:00")
        assertEquals(alone, friday())
    }

    @Test
    fun theRemindersFollowAHefsekMovedToTomorrow() {
        fun hefseks(
            history: History,
            now: String,
        ) = snapshot(history, now).occasions(days = 7).filterIsInstance<Occasion.Hefsek>()

        val thursday = sampleSighting().apply { bloodOnBedikah("2026-12-03T14:00") }
        val fridays = clock.boundaries(LocalDate(2026, 12, 4), brooklyn).candleLighting
        assertEquals(fridays.roundedEarlier(), hefseks(thursday, "2026-12-03T14:30").first().at)
        assertTrue(snapshot(thursday, "2026-12-03T14:30").rests().first().hefsekDue)
        // Not clean on Friday: the next is Shabbos, and the note before it no longer says that a hefsek is due.
        val friday = sampleSighting().apply { bloodOnBedikah("2026-12-04T14:00") }
        val shabbos = clock.boundaries(LocalDate(2026, 12, 5), brooklyn).sunset
        assertEquals(shabbos.roundedEarlier(), hefseks(friday, "2026-12-04T14:30").first().at)
        assertFalse(snapshot(friday, "2026-12-04T14:30").rests().first().hefsekDue)
        // Nor does it once a hefsek made on Friday is cancelled that night.
        val cancelled = sampleSeparation("2026-12-04T15:00").apply { bloodOnBedikah("2026-12-04T21:00") }
        assertFalse(snapshot(cancelled, "2026-12-04T21:30").rests().first().hefsekDue)
    }

    @Test
    fun occasionsNeverLookPastWhatTheEngineWorksOut() {
        val snapshot = snapshot(sampleSighting(), "2026-12-01T12:00")
        assertTrue(snapshot.occasions(Engine.LOOK_AHEAD_DAYS).isNotEmpty())
        assertFailsWith<IllegalArgumentException> { snapshot.occasions(Engine.LOOK_AHEAD_DAYS + 1) }
    }

    @Test
    fun everyMonthsTintsMatchARunOverItsOwnWeeks() {
        // Synthetic: two years of regular cycles, the last ended with a mikvah, so nothing is projected ahead.
        val history = History()
        var date = LocalDate(2025, 1, 5)
        var n = 0
        while (date < LocalDate(2026, 11, 20)) {
            history.sighting("${date}T${(8 + n % 12).toString().padStart(2, '0')}:00")
            history.hefsek("${date.plusDays(5)}T14:00")
            history.mikvah("${date.plusDays(12)}T21:00")
            date = date.plusDays(26 + n % 6)
            n++
        }
        val now = Instant.parse("2026-12-13T04:00:00Z")
        val snapshot = Engine.snapshot(history.entries, settings, brooklyn, now, clock)
        // A year each way puts months at every place in the snapshot's windows.
        for (offset in -12..12) {
            val days = YearMonth(2026, 12).plus(offset, DateTimeUnit.MONTH).days
            val alone =
                Engine.computeTimeline(
                    history.entries,
                    settings,
                    brooklyn,
                    days.start,
                    days.endInclusive,
                    left = emptyList(),
                    clock,
                )
            for (day in days) assertEquals(dayTints(day, alone, brooklyn.timeZone, now), snapshot.tints(day), "$day")
        }
    }
}
