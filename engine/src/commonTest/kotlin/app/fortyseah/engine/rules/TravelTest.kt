package app.fortyseah.engine.rules

import app.fortyseah.engine.facts.Occasion
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.places.Place
import app.fortyseah.testing.History
import app.fortyseah.testing.TestPlaces
import app.fortyseah.testing.at
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.flagKinds
import app.fortyseah.testing.mikvahDue
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** Times after travel: an open cycle goes by where she is, a closed one by where she was (ADR 0082); made-up. */
class TravelTest {
    /** Mikvah night of the samples' hefsek on 3 December: the evening of day 7. */
    private val mikvahEvening = LocalDate(2026, 12, 10)

    /** By the Chassidish preset, or [preset]. */
    private fun History.timelineAt(
        where: Place,
        preset: PresetId = PresetId.CHASSIDISH,
    ): Timeline = timelineAt(where, Presets.of(preset))

    private fun History.timelineAt(
        where: Place,
        settings: HalachicSettings,
    ): Timeline = timeline(settings, LocalDate(2026, 11, 25), LocalDate(2027, 12, 31), where)

    private fun nightfall(place: Place) = nightfall(mikvahEvening, place)

    @Test
    fun theOpenCycleTakesTheTimesOfWhereSheIsForEveryMinhag() {
        // NG Niddah 59:13, p. תצג; SSH pp. רעט and יז; TK 17:28; DT p. פז; Minchas Shaul p. קנב; TH 2, 13:2 note, p. רצו.
        PresetId.bases.forEach { preset ->
            val timeline = sampleSeparation().timelineAt(TestPlaces.jerusalem, preset)
            val clock = HalachicClock(Presets.of(preset).time)
            val nightfall = clock.boundaries(mikvahEvening, TestPlaces.jerusalem).nightfall
            assertEquals(nightfall, timeline.cycles.last().mikvahNight, preset.key)
            assertEquals(nightfall, timeline.cycles.last().sevenDaysEnd, preset.key)
        }
    }

    @Test
    fun theHefsekDeadlineOfAnOpenCycleIsWhereSheIsNow() {
        val cycle = sampleSighting().timelineAt(TestPlaces.jerusalem).cycles.last()
        assertEquals(
            chassidishClock.hefsekDeadline(cycle.earliestHefsekDate, TestPlaces.jerusalem),
            cycle.earliestHefsekDeadline,
        )
    }

    /** The sample's sighting, entered in Jerusalem, in the history of a woman now in Brooklyn. */
    private fun sightingInJerusalem() =
        History().apply {
            add(EntryType.SIGHTING, Instant.parse("2026-11-29T08:00:00Z"), where = TestPlaces.jerusalem)
        }

    /** The sample's hefsek is on its first day, in its time where it was made. */
    @Test
    fun aHefsekInItsTimeWasNeverAwaitedWhereverSheSawOrIsNow() {
        fun assertNoWait(timeline: Timeline) =
            assertTrue(timeline.separatedSpans.none { it.by == SeparatedBy.AWAITING_HEFSEK })
        assertNoWait(sampleSeparation().timelineAt(TestPlaces.jerusalem))
        val seenInJerusalem = sightingInJerusalem().apply { hefsek("2026-12-03T15:00") }
        assertNoWait(seenInJerusalem.timelineAt(TestPlaces.brooklyn))
        assertNoWait(seenInJerusalem.apply { mikvah("2026-12-10T20:00") }.timelineAt(TestPlaces.brooklyn))
    }

    @Test
    fun theDaysAheadAwaitNoHefsekThatIsStillInTimeWhereSheIs() {
        val history = sightingInJerusalem()
        val thursday = history.snapshot(history.at("2026-12-01T12:00")).tints(LocalDate(2026, 12, 3))
        assertTrue(thursday.shades.none { it.by == SeparatedBy.AWAITING_HEFSEK }, "${thursday.shades}")
    }

    /** The first day for it went by in Jerusalem, and the hefsek was made there the day after. */
    @Test
    fun aWaitBeginsAtTheDeadlineWhereTheHefsekWasMade() {
        val history =
            sampleSighting().apply {
                add(EntryType.HEFSEK, Instant.parse("2026-12-04T11:00:00Z"), where = TestPlaces.jerusalem)
                add(EntryType.MIKVAH, Instant.parse("2026-12-11T18:00:00Z"), where = TestPlaces.jerusalem)
            }
        val wait =
            history
                .timelineAt(
                    TestPlaces.brooklyn,
                ).separatedSpans
                .single { it.by == SeparatedBy.AWAITING_HEFSEK }
        assertEquals(chassidishClock.hefsekDeadline(LocalDate(2026, 12, 3), TestPlaces.jerusalem), wait.start)
    }

    @Test
    fun aHefseksOwnCheckStaysWhereItWasRecorded() {
        // Friday 4 December: after sunset in Brooklyn.
        val h = sampleSighting().apply { hefsek("2026-12-04T16:40") }
        assertTrue(FlagKind.HEFSEK_AFTER_SUNSET in h.timelineAt(TestPlaces.jerusalem).flagKinds())
    }

    @Test
    fun aClosedCycleKeepsItsTimesWhereverSheIsNow() {
        val timeline = sampleCycle().timelineAt(TestPlaces.jerusalem)
        assertEquals(nightfall(TestPlaces.brooklyn), timeline.cycles.last().mikvahNight)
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
    fun movingWestTakesTheNewPlacesTimes() {
        val timeline = sampleSeparation(place = TestPlaces.jerusalem).timelineAt(TestPlaces.brooklyn)
        assertEquals(nightfall(TestPlaces.brooklyn), timeline.cycles.last().mikvahNight)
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

    /** The night of the last day of Pesach 5787, a Thursday, is Yom Tov abroad only (YT 200 n. כז, pp. תרה to תרו). */
    @Test
    fun aWomanFromEretzYisraelPreparesAbroadOnTheSecondNightItselfForROvadiaYosef() {
        val fromIsrael = mikvahDue(LocalDate(2027, 4, 28), TestPlaces.jerusalem)

        fun abroad(preset: PresetId) = fromIsrael.timelineAt(TestPlaces.brooklyn, preset)
        val beforeYomTov = MikvahPreparation(LocalDate(2027, 4, 27), yomTov = true)
        val roy = abroad(PresetId.OVADIA_YOSEF)
        assertEquals(beforeYomTov.copy(thatNight = true), roy.cycles.last().preparation)
        // The note before Yom Tov names the night by either, and says when she prepares.
        listOf(PresetId.OVADIA_YOSEF to true, PresetId.MORDECHAI_ELIYAHU to false).forEach { (preset, thatNight) ->
            val eve = TestPlaces.brooklyn.at("2027-04-27T12:00")
            val snapshot = fromIsrael.snapshot(eve, Presets.of(preset), TestPlaces.brooklyn)
            val rest = snapshot.occasions(days = 1).filterIsInstance<Occasion.Rest>().first()
            assertEquals(
                abroad(preset)
                    .cycles
                    .last()
                    .mikvahNight
                    ?.roundedLater(),
                assertNotNull(rest.mikvahNight),
            )
            assertEquals(thatNight, rest.preparesThatNight, preset.key)
            assertTrue(
                snapshot.today.view.lines
                    .any { it is StatusLine.PrepareMikvah },
                preset.key,
            )
        }
        // Before Yom Tov, like the women there: Yom Tov Sheni Kehilchaso 3:31; Maamar Mordechai, Moadim 66:36.
        listOf(PresetId.GENERAL_ASHKENAZI, PresetId.MORDECHAI_ELIYAHU).forEach {
            assertEquals(beforeYomTov, abroad(it).cycles.last().preparation, it.key)
        }
        // Her rav's answer that he settled it, from before the rule was a setting, keeps to where she is.
        val noted =
            SettingsCodec.withRavAnswers(
                Presets.of(PresetId.OVADIA_YOSEF),
                mapOf(RavQuestion.YOM_TOV_FOR_A_VISITOR to RAV_NOTED),
            )
        val asBefore =
            fromIsrael.timeline(noted, LocalDate(2027, 4, 1), LocalDate(2027, 5, 1), TestPlaces.brooklyn)
        assertEquals(beforeYomTov, asBefore.cycles.last().preparation)
    }

    @Test
    fun aSecondNightOnShabbosAFirstNightAndAVisitToEretzYisraelArePreparedForAsWhereSheIs() {
        // Shavuos 5787 is a Friday, and Shabbos abroad: no night to prepare on. The last days of Pesach's first night
        // is Yom Tov in Eretz Yisrael too.
        mapOf(LocalDate(2027, 6, 11) to LocalDate(2027, 6, 10), LocalDate(2027, 4, 27) to LocalDate(2027, 4, 27))
            .forEach { (daySeven, eve) ->
                val abroad =
                    mikvahDue(daySeven, TestPlaces.jerusalem).timelineAt(TestPlaces.brooklyn, PresetId.OVADIA_YOSEF)
                assertEquals(MikvahPreparation(eve, yomTov = true), abroad.cycles.last().preparation)
            }
        // He writes of a visit abroad only.
        val fromAbroad =
            mikvahDue(LocalDate(2027, 4, 28))
                .timelineAt(TestPlaces.jerusalem, PresetId.OVADIA_YOSEF)
        assertNull(fromAbroad.cycles.last().preparation)
    }

    @Test
    fun aVestOnahStillMovesMikvahNightAfterTravel() {
        // Synthetic: a night sighting; the night of day 30 falls on mikvah night after a hefsek on its 22nd day.
        val h =
            History().apply {
                sighting("2026-11-28T20:00")
                hefsek("2026-12-20T15:00")
            }
        val timeline = h.timelineAt(TestPlaces.jerusalem)
        val moved = timeline.cycles.last().mikvahNightDate
        assertTrue(moved != null && moved > LocalDate(2026, 12, 27))
        assertEquals(
            h
                .timelineAt(TestPlaces.brooklyn)
                .cycles
                .last()
                .mikvahNightDate,
            moved,
        )
        assertTrue(FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH in timeline.flagKinds())
    }
}
