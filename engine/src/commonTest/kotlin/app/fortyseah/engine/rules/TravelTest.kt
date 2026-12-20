package app.fortyseah.engine.rules

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.time.plusDays
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

/** Times after travel: the open cycle goes by where she is, closed ones where she was (ADR 0082); made-up histories. */
class TravelTest {
    /** Mikvah night of the samples' hefsek on 3 December: the evening of day 7. */
    private val mikvahEvening = LocalDate(2026, 12, 10)

    private fun History.timelineAt(where: Place): Timeline =
        timeline(from = LocalDate(2026, 11, 25), to = LocalDate(2027, 12, 31), where = where)

    private fun nightfall(place: Place) = chassidishClock.boundaries(mikvahEvening, place).nightfall

    private fun Timeline.soonerFlags() = flags.filter { it.kind == FlagKind.SEVEN_DAYS_END_SOONER_HERE }

    @Test
    fun theOpenCycleTakesTheTimesOfWhereSheIsAndAsksARavWhenTheDaysEndSooner() {
        val timeline = sampleSeparation().timelineAt(TestPlaces.jerusalem)
        assertEquals(nightfall(TestPlaces.jerusalem), timeline.cycles.last().mikvahNight)
        assertEquals(nightfall(TestPlaces.jerusalem), timeline.cycles.last().sevenDaysEnd)
        assertEquals(1, timeline.soonerFlags().size)
    }

    @Test
    fun theHefsekDeadlineOfAnOpenCycleIsWhereSheIsNow() {
        val cycle = sampleSighting().timelineAt(TestPlaces.jerusalem).cycles.last()
        assertEquals(
            chassidishClock.hefsekDeadline(cycle.earliestHefsekDate, TestPlaces.jerusalem),
            cycle.earliestHefsekDeadline,
        )
    }

    @Test
    fun aHefseksOwnCheckStaysWhereItWasRecorded() {
        // Friday 4 December: after candle lighting in Brooklyn, before its sunset.
        val h = sampleSighting().apply { hefsek("2026-12-04T16:20") }
        assertTrue(FlagKind.HEFSEK_AFTER_CANDLE_LIGHTING in h.timelineAt(TestPlaces.jerusalem).flagKinds())
    }

    @Test
    fun aClosedCycleKeepsItsTimesWhereverSheIsNow() {
        val timeline = sampleCycle().timelineAt(TestPlaces.jerusalem)
        assertEquals(nightfall(TestPlaces.brooklyn), timeline.cycles.last().mikvahNight)
        assertTrue(timeline.soonerFlags().isEmpty())
    }

    @Test
    fun aCycleALaterSightingEndedKeepsTheHefseksPlace() {
        val h = sampleSeparation().apply { sighting("2026-12-20T10:00") }
        val ended = h.timelineAt(TestPlaces.jerusalem).cycles.first()
        assertEquals(nightfall(TestPlaces.brooklyn), ended.mikvahNight)
    }

    @Test
    fun aMikvahAtTheNewPlaceStillCountsAfterSheFliesHomeAndAnEarlyOneBeforeItIsSkipped() {
        val h = sampleSeparation()
        h.add(EntryType.MIKVAH, nightfall(TestPlaces.brooklyn) - 1.days)
        val real = h.add(EntryType.MIKVAH, nightfall(TestPlaces.jerusalem), where = TestPlaces.jerusalem)
        val home = h.timelineAt(TestPlaces.brooklyn)
        assertEquals(real.id, home.cycles.last().mikvahId)
        assertEquals(nightfall(TestPlaces.jerusalem), home.cycles.last().mikvahNight)
        assertEquals(1, home.soonerFlags().size)
    }

    @Test
    fun aMikvahBeforeNightfallWhereSheImmersedIsEarlyThere() {
        val h = sampleSeparation(place = TestPlaces.jerusalem)
        h.add(EntryType.MIKVAH, nightfall(TestPlaces.jerusalem), where = TestPlaces.brooklyn)
        for (where in listOf(TestPlaces.brooklyn, TestPlaces.jerusalem)) {
            val timeline = h.timelineAt(where)
            assertNull(timeline.cycles.last().mikvahId)
            assertTrue(FlagKind.MIKVAH_EARLY in timeline.flagKinds())
        }
    }

    @Test
    fun aLaterHefsekReplacesTheEarlierOnesNotice() {
        val h = sampleSeparation().apply { hefsek("2026-12-05T15:00") }
        val sooner = h.timelineAt(TestPlaces.jerusalem).soonerFlags()
        assertEquals(listOf(h.entries.last().id), sooner.map { it.entryId })
    }

    @Test
    fun noNoticeComparesAFallbackNightfall() {
        assertTrue(sampleSeparation().timelineAt(TestPlaces.tromso).soonerFlags().isEmpty())
    }

    @Test
    fun movingWestTakesTheNewPlacesTimesWithNoNotice() {
        val timeline = sampleSeparation(place = TestPlaces.jerusalem).timelineAt(TestPlaces.brooklyn)
        assertEquals(nightfall(TestPlaces.brooklyn), timeline.cycles.last().mikvahNight)
        assertTrue(timeline.soonerFlags().isEmpty())
    }

    @Test
    fun aVisitorToEretzYisraelKeepsOneDayOfYomTovForMikvahNight() {
        // The first 2027 day that is Yom Tov in Brooklyn but not in Jerusalem: the second day abroad.
        var secondDay = LocalDate(2027, 1, 1)
        while (!chassidishClock.calendarDay(secondDay, TestPlaces.brooklyn).isRestDay ||
            chassidishClock.calendarDay(secondDay, TestPlaces.jerusalem).isRestDay
        ) {
            secondDay = secondDay.plusDays(1)
        }
        // Mikvah night is the evening the second day's night begins: day 7 is the first day of Yom Tov.
        val hefsekDay = secondDay.plusDays(-8)
        val h =
            History().apply {
                sighting("${hefsekDay.plusDays(-6)}T10:00")
                hefsek("${hefsekDay}T15:00")
            }
        val home = h.timelineAt(TestPlaces.brooklyn).cycles.last()
        val visiting = h.timelineAt(TestPlaces.jerusalem).cycles.last()
        // At home the second day's night is Yom Tov: she prepares before it. Visiting, it is a weekday night after Yom Tov.
        assertEquals(false, home.preparation?.after)
        assertEquals(true, visiting.preparation?.after)
    }

    @Test
    fun aMoveEastInsideOneTimeZoneTakesItsTimesButAsksNothing() {
        val timeline = sampleSeparation().timelineAt(TestPlaces.boston)
        assertEquals(nightfall(TestPlaces.boston), timeline.cycles.last().mikvahNight)
        assertTrue(nightfall(TestPlaces.boston) < nightfall(TestPlaces.brooklyn))
        assertTrue(timeline.soonerFlags().isEmpty())
    }

    @Test
    fun twoZonesOnOneClockCountAsOneTimeZone() {
        // Jerusalem and Helsinki both keep UTC+2 in December; Helsinki's nightfall comes much sooner.
        val timeline = sampleSeparation(place = TestPlaces.jerusalem).timelineAt(TestPlaces.helsinki)
        assertEquals(nightfall(TestPlaces.helsinki), timeline.cycles.last().mikvahNight)
        assertTrue(nightfall(TestPlaces.helsinki) < nightfall(TestPlaces.jerusalem))
        assertTrue(timeline.soonerFlags().isEmpty())
    }
}
