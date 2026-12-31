package app.fortyseah.engine.rules

import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Occasion
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.places.Place
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces.boston
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.losAngeles
import app.fortyseah.testing.TestPlaces.melbourne
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.TestPlaces.pagoPago
import app.fortyseah.testing.at
import app.fortyseah.testing.byDay
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.startingClock
import app.fortyseah.testing.sunset
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** How long an onah lasts after a trip to another clock, by each minhag's sefer; every history is made-up. */
class OnahAfterTravelTest {
    /** Day 30 after the sample's sighting: the day onah of onah beinonis for every minhag. */
    private val day30 = LocalDate(2026, 12, 28)

    /** R. Mordechai Eliyahu (DT p. פז), and Chabad, for which no sefer rules: only by where she is. */
    private val onlyWhereSheIs = setOf(PresetId.MORDECHAI_ELIYAHU, PresetId.CHABAD)

    private fun sunrise(
        date: LocalDate,
        place: Place,
    ) = startingClock.boundaries(date, place).sunrise

    /** The day onah of [date] by [preset], for a woman at [where] who [left] others for it. */
    private fun History.dayOnah(
        date: LocalDate,
        preset: PresetId,
        where: Place,
        vararg left: PlaceLeft,
    ): VesesOnah =
        timeline(Presets.of(preset), date, date, where, left.toList()).onahs.single {
            it.slot == OnahSlot(date, Onah.DAY)
        }

    private fun assertKept(
        onah: VesesOnah,
        from: Instant,
        until: Instant,
        preset: PresetId,
        beginsBy: Place? = null,
        endsBy: Place? = null,
    ) {
        assertEquals(from, onah.start, preset.key)
        assertEquals(until, onah.end, preset.key)
        assertEquals(beginsBy, onah.beginsBy, preset.key)
        assertEquals(endsBy, onah.endsBy, preset.key)
    }

    /** SSH 184:2:7; Shevet HaLevi 4:98:3; NG Niddah 85:7; Minchas Shaul p. רפח; TH 1, 2:19. */
    @Test
    fun theOnahSheFliesEastInLastsUntilItHasEndedInBothPlaces() {
        val landed = jerusalem.at("2026-12-28T10:00")
        PresetId.bases.forEach { preset ->
            val onah = sampleSighting().dayOnah(day30, preset, jerusalem, PlaceLeft(brooklyn, landed))
            val byBoth = preset !in onlyWhereSheIs
            assertKept(
                onah,
                sunrise(day30, jerusalem),
                sunset(day30, if (byBoth) brooklyn else jerusalem),
                preset,
                endsBy = brooklyn.takeIf { byBoth },
            )
        }
    }

    @Test
    fun itLastsAsLongWhenItHadAlreadyEndedWhereSheLands() {
        val landed = sunset(day30, jerusalem) + 1.hours
        val onah = sampleSighting().dayOnah(day30, PresetId.CHASSIDISH, jerusalem, PlaceLeft(brooklyn, landed))
        assertEquals(sunset(day30, brooklyn), onah.end)
    }

    /** Chayei Halevi 184:23 for General Ashkenazi; for the rest it is not the onah she travels in. */
    @Test
    fun anOnahSheHasWholeWhereSheLandsGoesByThatPlace() {
        val before = sunrise(day30, jerusalem) - 1.minutes
        val after = sunset(day30, brooklyn)
        for (landed in listOf(before, after, before - 20.days)) {
            PresetId.bases.forEach { preset ->
                val onah = sampleSighting().dayOnah(day30, preset, jerusalem, PlaceLeft(brooklyn, landed))
                assertKept(onah, sunrise(day30, jerusalem), sunset(day30, jerusalem), preset)
            }
        }
    }

    @Test
    fun flyingWestTheOnahEndsLaterWhereSheIsAndNothingIsAdded() {
        val landed = jerusalem.at("2026-12-28T15:00")
        PresetId.bases.forEach { preset ->
            val onah = sampleSighting().dayOnah(day30, preset, brooklyn, PlaceLeft(jerusalem, landed))
            assertKept(onah, sunrise(day30, brooklyn), sunset(day30, brooklyn), preset)
        }
    }

    @Test
    fun aStopOnTheWayDoesNotHideThePlaceSheSetOutFrom() {
        val left =
            arrayOf(
                PlaceLeft(brooklyn, london.at("2026-12-28T09:00")),
                PlaceLeft(london, london.at("2026-12-28T14:00")),
            )
        val onah = sampleSighting().dayOnah(day30, PresetId.CHASSIDISH, jerusalem, *left)
        assertKept(onah, sunrise(day30, jerusalem), sunset(day30, brooklyn), PresetId.CHASSIDISH, endsBy = brooklyn)
    }

    /** Vestos Behalacha 184:4, siman 11, p. רסז: a vest's day after the day of the trip goes by where she is. */
    @Test
    fun afterANightAtAStopTheOnahLastsUntilItEndsThereAndNotWhereSheSetOutFrom() {
        val left =
            arrayOf(
                PlaceLeft(brooklyn, london.at("2026-12-27T09:00")),
                PlaceLeft(london, jerusalem.at("2026-12-28T14:00")),
            )
        listOf(PresetId.CHASSIDISH, PresetId.GENERAL_ASHKENAZI).forEach { preset ->
            val onah = sampleSighting().dayOnah(day30, preset, jerusalem, *left)
            assertKept(onah, sunrise(day30, jerusalem), sunset(day30, london), preset, endsBy = london)
        }
    }

    @Test
    fun aDayTripWestAndHomeEndsWithTheDayWhereSheWas() {
        val left =
            arrayOf(
                PlaceLeft(brooklyn, brooklyn.at("2026-12-28T10:00")),
                PlaceLeft(losAngeles, brooklyn.at("2026-12-28T16:00")),
            )
        val onah = sampleSighting().dayOnah(day30, PresetId.CHASSIDISH, brooklyn, *left)
        assertKept(onah, sunrise(day30, brooklyn), sunset(day30, losAngeles), PresetId.CHASSIDISH, endsBy = losAngeles)
    }

    @Test
    fun aTripOnOneClockChangesNothing() {
        val noon = brooklyn.at("2026-12-28T12:00")
        val toBoston = sampleSighting().dayOnah(day30, PresetId.CHASSIDISH, boston, PlaceLeft(brooklyn, noon))
        assertKept(toBoston, sunrise(day30, boston), sunset(day30, boston), PresetId.CHASSIDISH)
        // Jerusalem and Helsinki both keep UTC+2 in December.
        val morning = jerusalem.at("2026-12-28T12:00")
        val toHelsinki = sampleSighting().dayOnah(day30, PresetId.CHASSIDISH, helsinki, PlaceLeft(jerusalem, morning))
        assertKept(toHelsinki, sunrise(day30, helsinki), sunset(day30, helsinki), PresetId.CHASSIDISH)
    }

    /** Synthetic: day periods 27 days apart, so the haflagah's onah is on a day of its own. */
    private val twoPeriods = byDay(LocalDate(2026, 11, 29), LocalDate(2026, 12, 25))
    private val haflagah = LocalDate(2027, 1, 20)

    /** Four of them, a vest kavua of the interval, whose next onah is on [afterFour]. */
    private val fourPeriods = byDay(List(4) { LocalDate(2026, 11, 8).plusDays(27 * it) })
    private val afterFour = LocalDate(2027, 2, 24)

    /** TH 1, 2:19 and its note, pp. קכז to קכט. */
    @Test
    fun forROvadiaYosefOnlyAVestKavuaAndOnahBeinonisLastLonger() {
        val landed = PlaceLeft(brooklyn, jerusalem.at("2027-01-20T10:00"))
        val ends =
            listOf(PresetId.OVADIA_YOSEF, PresetId.SHULCHAN_ARUCH, PresetId.CHASSIDISH, PresetId.GENERAL_ASHKENAZI)
                .associateWith { twoPeriods.dayOnah(haflagah, it, jerusalem, landed).end }
        assertEquals(sunset(haflagah, jerusalem), ends[PresetId.OVADIA_YOSEF])
        assertEquals(setOf(sunset(haflagah, brooklyn)), (ends - PresetId.OVADIA_YOSEF).values.toSet())

        val flown = PlaceLeft(brooklyn, jerusalem.at("2027-02-24T10:00"))
        val onah = fourPeriods.dayOnah(afterFour, PresetId.OVADIA_YOSEF, jerusalem, flown)
        assertTrue(onah.reasons.any { it is Reason.Kavua })
        assertEquals(sunset(afterFour, brooklyn), onah.end)
    }

    /** Chayei Halevi 184:23, p. נח, after Migdalos Merkachim YD 35, p. קמד. */
    @Test
    fun forGeneralAshkenaziAnIntervalIsKeptByWhereSheSawAndWhereSheIsUntilHerNextPeriod() {
        val moved = PlaceLeft(brooklyn, jerusalem.at("2027-01-05T10:00"))
        listOf(PresetId.GENERAL_ASHKENAZI, PresetId.MORDECHAI_WILLIG).forEach { preset ->
            val onah = twoPeriods.dayOnah(haflagah, preset, jerusalem, moved)
            assertKept(onah, sunrise(haflagah, jerusalem), sunset(haflagah, brooklyn), preset, endsBy = brooklyn)
            // Day 30 goes by where she is.
            val beinonis = LocalDate(2027, 1, 23)
            val byDate = twoPeriods.dayOnah(beinonis, preset, jerusalem, moved)
            assertKept(byDate, sunrise(beinonis, jerusalem), sunset(beinonis, jerusalem), preset)
        }
        (PresetId.bases - PresetId.GENERAL_ASHKENAZI - PresetId.MORDECHAI_WILLIG).forEach { preset ->
            val onahs = twoPeriods.timeline(Presets.of(preset), haflagah, haflagah, jerusalem, listOf(moved)).onahs
            assertTrue(onahs.all { it.beginsBy == null && it.endsBy == null }, preset.key)
        }

        twoPeriods.add(EntryType.SIGHTING, jerusalem.at("2027-01-20T10:00"), where = jerusalem)
        val after = LocalDate(2027, 2, 15)
        val onah = twoPeriods.dayOnah(after, PresetId.GENERAL_ASHKENAZI, jerusalem, moved)
        assertKept(onah, sunrise(after, jerusalem), sunset(after, jerusalem), PresetId.GENERAL_ASHKENAZI)
    }

    /** Synthetic: blood on a bedikah in Brooklyn, whose own interval General Ashkenazi keeps through its flow. */
    @Test
    fun anIntervalGoesByWhereTheSightingItIsCountedFromWas() {
        val history = byDay(LocalDate(2026, 11, 29)).apply { bloodOnBedikah("2026-12-25T10:00") }
        history.add(EntryType.SIGHTING, jerusalem.at("2026-12-27T10:00"), where = jerusalem)
        val onah = history.dayOnah(haflagah, PresetId.GENERAL_ASHKENAZI, jerusalem)
        assertEquals(sunset(haflagah, brooklyn), onah.end)
        val fromTheFlow = history.dayOnah(LocalDate(2027, 1, 24), PresetId.GENERAL_ASHKENAZI, jerusalem)
        assertEquals(sunset(LocalDate(2027, 1, 24), jerusalem), fromTheFlow.end)
    }

    @Test
    fun forGeneralAshkenaziAnIntervalBeginsWithTheDayWhereSheSawAfterAFlightWest() {
        val history = History(jerusalem).apply { sightings("10:00", "2026-11-29", "2026-12-25") }
        val general = PresetId.GENERAL_ASHKENAZI
        val onah = history.dayOnah(haflagah, general, brooklyn)
        assertKept(onah, sunrise(haflagah, jerusalem), sunset(haflagah, brooklyn), general, beginsBy = jerusalem)
    }

    @Test
    fun forGeneralAshkenaziAVestKavuaOfAnIntervalIsKeptByBothPlacesAndOneOfADateIsNot() {
        val interval = fourPeriods.dayOnah(afterFour, PresetId.GENERAL_ASHKENAZI, jerusalem)
        assertTrue(interval.reasons.any { it is Reason.Kavua })
        assertEquals(sunset(afterFour, brooklyn), interval.end)

        // 3 Kislev, Teves and Shvat 5787: the date of the Hebrew month.
        val byDate = byDay(LocalDate(2026, 11, 13), LocalDate(2026, 12, 13), LocalDate(2027, 1, 11))
        val adar = LocalDate(2027, 2, 10)
        val date = byDate.dayOnah(adar, PresetId.GENERAL_ASHKENAZI, jerusalem)
        assertTrue(date.reasons.any { it is Reason.Kavua })
        assertEquals(sunset(adar, jerusalem), date.end)
    }

    @Test
    fun anOnahKeptOnlyBeforeAVestIsNotMadeLonger() {
        fun orZarua(vararg left: PlaceLeft) =
            twoPeriods
                .timeline(Presets.of(PresetId.CHASSIDISH), haflagah, haflagah, jerusalem, left.toList())
                .onahs
                .single { onah -> onah.reasons.all { it is Reason.Before } }
        val here = orZarua()
        assertEquals(here, orZarua(PlaceLeft(brooklyn, here.start + 1.hours)))
    }

    private val landed = PlaceLeft(brooklyn, jerusalem.at("2026-12-28T10:00"))

    @Test
    fun sheIsApartUntilTheLongerOnahEndsAndTheNextOneCountsFromItsEnd() {
        val end = sunset(day30, brooklyn)

        fun status(
            now: Instant,
            preset: PresetId,
        ) = Engine.status(sampleCycle().entries, Presets.of(preset), jerusalem, now, listOf(landed))
        assertEquals(SeparatedBy.ONAH, status(end - 1.minutes, PresetId.CHASSIDISH).separatedBy)
        assertEquals(end, status(end, PresetId.GENERAL_ASHKENAZI).lastOnahEnd)
        // The night of day 31 is over before the day of day 30 is, in Melbourne.
        val inMelbourne = PlaceLeft(brooklyn, melbourne.at("2026-12-28T09:00"))
        val after =
            Engine.status(sampleCycle().entries, Presets.of(PresetId.CHASSIDISH), melbourne, end, listOf(inMelbourne))
        assertEquals(end, after.lastOnahEnd)
    }

    /** General Sephardi keeps day 30 by day alone, with one bedikah near its end. */
    @Test
    fun aBedikahInTheAddedHoursIsInTheOnahAndTheReminderComesAsItEnds() {
        val settings = Presets.of(PresetId.SHULCHAN_ARUCH)
        val end = sunset(day30, brooklyn)
        val evening = jerusalem.at("2026-12-28T21:00")

        fun History.remindedAsItEnds(now: Instant) =
            snapshot(now, settings, jerusalem, listOf(landed))
                .occasions(1)
                .any { it is Occasion.BedikahAfterOnah && it.at == end.roundedLater() }
        val history = sampleCycle()
        assertTrue(history.remindedAsItEnds(evening))
        history.add(EntryType.BEDIKAH, evening, where = jerusalem)
        assertFalse(history.remindedAsItEnds(evening + 1.minutes))

        fun statusAt(now: Instant) = Engine.status(history.entries, settings, jerusalem, now, listOf(landed))
        assertEquals(SeparatedBy.ONAH, statusAt(end - 1.minutes).separatedBy)
        assertEquals(null, statusAt(end).separatedBy)
    }

    @Test
    fun theDayCardAndTheProblemReportGoByTheLongerOnahToo() {
        val settings = Presets.of(PresetId.SHULCHAN_ARUCH)
        val end = sunset(day30, brooklyn)
        val card = sampleCycle().snapshot(landed.at - 1.days, settings, jerusalem, listOf(landed)).day(day30)
        assertEquals(end.roundedLater() to brooklyn, card.onahs.single().let { it.end to it.endsBy })
        // Synthetic: day 30 is 12 January, the date too. By Pago Pago it is on into the afternoon after, in Melbourne.
        val crossed = PlaceLeft(pagoPago, melbourne.at("2027-01-12T10:00"))
        val history = History().apply { cycle("2026-12-14T10:00") }
        val dayAfter = history.snapshot(crossed.at, settings, melbourne, listOf(crossed)).day(LocalDate(2027, 1, 13))
        assertEquals(StatusLine.OnahNow(Onah.DAY), dayAfter.standing)
        val report = Engine.workings(sampleCycle().entries, settings, jerusalem, landed.at, listOf(landed))
        assertEquals(2, report.lines().count { "end=$end" in it }, "the status and the onah")
    }

    /** What Today shows at [now] by [preset], for a woman at [where] who [left] others for it. */
    private fun History.today(
        now: Instant,
        preset: PresetId,
        where: Place,
        vararg left: PlaceLeft,
    ) = snapshot(now, Presets.of(preset), where, left.toList()).today.view

    /** Day 30 and day 31, each night and day: after a trip the onahs overlap by hours. */
    @Test
    fun whileTwoOnahsAreOnTodayNamesTheOneThatEndsLast() {
        fun assertNamed(
            now: Instant,
            named: Onah,
            until: Instant,
            where: Place,
            landed: Instant,
        ) {
            val lines =
                sampleCycle().today(now, PresetId.CHASSIDISH, where, PlaceLeft(brooklyn, landed)).lines
            assertEquals(StatusLine.OnahNow(named), lines.first(), "$now")
            assertEquals(until.roundedLater(), assertIs<StatusLine.OnahTimes>(lines[1]).end, "$now")
        }
        val day31 = day30.plusDays(1)
        val inJerusalem = jerusalem.at("2026-12-28T10:00")
        assertNamed(inJerusalem, Onah.DAY, sunset(day30, brooklyn), jerusalem, inJerusalem)
        assertNamed(inJerusalem + 10.hours, Onah.NIGHT, sunrise(day31, jerusalem), jerusalem, inJerusalem)
        // In Melbourne the whole night of day 31 is inside the day onah of day 30.
        val inMelbourne = melbourne.at("2026-12-28T09:00")
        assertNamed(inMelbourne + 13.hours, Onah.DAY, sunset(day30, brooklyn), melbourne, inMelbourne)
    }

    /** Synthetic: two cycles at [where], 27 days apart, each begun at [time]; she is home in Brooklyn since. */
    private fun cyclesAt(
        where: Place,
        time: String,
        vararg dates: String,
    ) = History(where).apply { dates.forEach { cycle("${it}T$time") } }

    @Test
    fun anOnahThatBeginsTheEveningBeforeIsSaidOnThatDay() {
        val history = cyclesAt(jerusalem, "10:00", "2026-11-29", "2026-12-25")

        fun todayAt(now: String) = history.today(brooklyn.at(now), PresetId.MORDECHAI_WILLIG, brooklyn)
        val evening = LocalDate(2027, 1, 19)
        val begins = sunrise(haflagah, jerusalem).roundedEarlier()
        assertEquals(evening, brooklyn.dateOf(begins))
        todayAt("2027-01-18T12:00").let {
            assertEquals(1, it.permittedDays)
            assertEquals(StatusLine.NextOnah(Onah.NIGHT, evening, aWeekAway = false), it.lines.single())
        }
        todayAt("2027-01-19T21:00").let {
            assertEquals(null, it.permittedDays)
            assertEquals(StatusLine.NextOnahToday(Onah.NIGHT, begins, evening), it.lines.single())
        }
        assertEquals(StatusLine.OnahNow(Onah.DAY), todayAt("2027-01-19T23:45").lines.first())
    }

    /** By sunrise in London it begins at 2:55 AM in Brooklyn: Today says so the evening before, and opens that day. */
    @Test
    fun anOnahThatBeginsAfterMidnightIsOnTheCardOfTheEveningThatSaysItBeginsTonight() {
        val history = cyclesAt(london, "10:00", "2026-11-29", "2026-12-25")
        val evening = LocalDate(2027, 1, 19)
        val begins = sunrise(haflagah, london).roundedEarlier()
        assertEquals(haflagah, brooklyn.dateOf(begins))
        val settings = Presets.of(PresetId.MORDECHAI_WILLIG)
        val snapshot = history.snapshot(brooklyn.at("2027-01-19T21:00"), settings, brooklyn)
        val says = snapshot.today.view.lines
        assertEquals(listOf<StatusLine>(StatusLine.NextOnahToday(Onah.NIGHT, begins, evening)), says)
        for (date in listOf(evening, haflagah)) {
            assertEquals(listOf(begins to london), snapshot.day(date).onahs.map { it.start to it.beginsBy }, "$date")
        }
    }

    @Test
    fun aNightOnahThatBeginsInTheMorningIsNotSaidToBeginTonight() {
        val history = cyclesAt(jerusalem, "20:00", "2026-11-28", "2026-12-24")
        val settings = Presets.of(PresetId.MORDECHAI_WILLIG)
        val day = LocalDate(2027, 1, 19)
        val begins = sunset(day, jerusalem).roundedEarlier()
        val morning = history.snapshot(brooklyn.at("2027-01-19T08:00"), settings, brooklyn)
        assertEquals(
            StatusLine.NextOnahToday(Onah.DAY, begins, day),
            morning.today.view.lines
                .single(),
        )
        val reminded = morning.occasions(1).filterIsInstance<Occasion.OnahStart>().first()
        assertEquals(Onah.DAY to begins, reminded.onah to reminded.at)
        val dayBefore = history.today(brooklyn.at("2027-01-18T12:00"), PresetId.MORDECHAI_WILLIG, brooklyn)
        assertEquals(StatusLine.NextOnah(Onah.DAY, day, aWeekAway = false), dayBefore.lines.single())
    }

    /** By day in Melbourne it begins at 11 AM of the day before in Los Angeles, sooner than the night before it. */
    @Test
    fun theOnahsAreInTheOrderTheyBegin() {
        val history = History(melbourne).apply { sightings("10:00", "2026-11-29", "2026-12-25") }
        val onahs =
            history
                .timeline(Presets.of(PresetId.GENERAL_ASHKENAZI), haflagah, haflagah, losAngeles)
                .onahs
        assertTrue(onahs.zipWithNext().any { (a, b) -> a.slot > b.slot }, "$onahs")
        assertEquals(onahs.sortedBy { it.start }, onahs)
    }

    @Test
    fun aPlaceLeftIsRememberedForTwoDays() {
        val home = PlaceLeft(brooklyn, brooklyn.at("2026-12-01T12:00"))
        val stop = PlaceLeft(london, home.at + 6.hours)
        val lastMinute = PlaceLeft(jerusalem, home.at + 2.days - 1.minutes)
        val twoDays = PlaceLeft(jerusalem, home.at + 2.days)
        val outbound = emptyList<PlaceLeft>().afterMove(brooklyn, london, home.at).afterMove(london, jerusalem, stop.at)
        assertEquals(listOf(home, stop), outbound)
        assertEquals(outbound, outbound.afterMove(jerusalem, helsinki, stop.at + 1.days))
        assertEquals(listOf(home, stop, lastMinute), outbound.afterMove(jerusalem, brooklyn, lastMinute.at))
        assertEquals(listOf(stop, twoDays), outbound.afterMove(jerusalem, brooklyn, twoDays.at))
    }

    /** Picked and put right twice, 50 minutes apart: soon after she landed, later that day, and with no trip. */
    @Test
    fun aCityPickedByMistakeAndPutRightWithinTheHourIsNoPlaceSheLeft() {
        fun until(
            left: List<PlaceLeft>,
            where: Place,
        ) = sampleSighting().dayOnah(day30, PresetId.CHASSIDISH, where, *left.toTypedArray()).end
        for (trip in listOf(emptyList(), listOf(landed))) {
            for (at in listOf(landed.at + 5.minutes, landed.at + 4.hours)) {
                // Miami is on the clock of the place she left.
                for (mistake in listOf(losAngeles, miami)) {
                    val left =
                        listOf(at, at + 50.minutes).fold(trip) { left, picked ->
                            left
                                .afterMove(jerusalem, mistake, picked)
                                .afterMove(mistake, jerusalem, picked + 15.minutes)
                        }
                    assertEquals(until(trip, jerusalem), until(left, jerusalem), "$mistake $at")
                }
            }
            val at = landed.at + 4.hours
            val movedOn = trip.afterMove(jerusalem, losAngeles, at).afterMove(losAngeles, london, at + 5.minutes)
            assertEquals(until(trip, london), until(movedOn, london), "on to another place")
        }
    }
}
