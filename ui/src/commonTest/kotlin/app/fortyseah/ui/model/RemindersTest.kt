package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.RestState
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.hefsekDeadline
import app.fortyseah.testing.History
import app.fortyseah.testing.REMINDED
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.chassidishClock
import app.fortyseah.testing.days147
import app.fortyseah.testing.nightfall
import app.fortyseah.testing.rests
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.sampleSighting
import app.fortyseah.testing.sunset
import app.fortyseah.ui.everyReminderOff
import app.fortyseah.ui.everyReminderOn
import app.fortyseah.zmanim.instantIn
import app.fortyseah.zmanim.roundedEarlier
import app.fortyseah.zmanim.roundedLater
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RemindersTest {
    private val settings = REMINDED
    private val clock = chassidishClock
    private val sighting = sampleSighting().entries
    private val separation = sampleSeparation().entries
    private val cycle = sampleCycle().entries

    private fun schedule(
        entries: List<Entry>,
        now: Instant,
        prefs: NotificationPrefs = everyReminderOn,
        checkedOff: Set<Pair<LocalDate, BedikahSlot>> = emptySet(),
        settings: HalachicSettings = this.settings,
        span: ReminderSpan = ReminderSpan.ANDROID,
        hers: Boolean = true,
    ) = Reminders.schedule(Engine.snapshot(entries, settings, brooklyn, now, clock), prefs, span, checkedOff, hers)

    /** The reminders to open the app after it was last open on [opened] at noon, seen at [now] on the phone's clock. */
    private fun backups(
        opened: LocalDate,
        which: BackupReminders,
        now: LocalDateTime = LocalDateTime(opened, LocalTime(12, 0)),
        prefs: NotificationPrefs = everyReminderOn,
    ): List<LocalDateTime> {
        val snapshot = Engine.snapshot(cycle, settings, brooklyn, now.instantIn(brooklyn.timeZone), clock)
        return Reminders.backups(snapshot, prefs, opened, now, setOf(which))
    }

    @Test
    fun sixtyDaysHoldTheOnahEightDoNot() {
        val now = Instant.parse("2026-12-11T15:00:00Z")
        assertTrue(schedule(cycle, now).ahead.none { it.kind == ReminderKind.ONAH })
        assertTrue(schedule(cycle, now, span = ReminderSpan.IPHONE).ahead.any { it.kind == ReminderKind.ONAH })
    }

    @Test
    fun theSoonestAreKeptWhenThereAreTooMany() {
        // A hefsek to remind of every day for sixty days, and a note before each Shabbos and Yom Tov.
        val now = Instant.parse("2026-12-06T02:00:00Z")
        val kept = schedule(sighting, now, span = ReminderSpan.IPHONE).ahead
        assertEquals(ReminderSpan.IPHONE.max, kept.size)
        assertEquals(schedule(sighting, now).ahead, kept.take(schedule(sighting, now).ahead.size))
        assertTrue(kept.last().at < now + 59.days, "the last ones are left out: ${kept.last()}")
    }

    @Test
    fun theBackupComesAtElevenAfterItsDays() {
        val opened = LocalDate(2026, 12, 8)
        val due = listOf(LocalDateTime(2026, 12, 21, 11, 0), LocalDateTime(2026, 12, 23, 11, 0))
        assertEquals(due, backups(opened, BackupReminders.SAMSUNG))
    }

    @Test
    fun aBackupOnShabbosOrYomTovComesOnTheWeekdayBefore() {
        // Thirteen days on is Friday, April 23, 2027, in a Yom Tov that began on Wednesday night and ends after Shabbos.
        val opened = LocalDate(2027, 4, 10)
        val due = listOf(LocalDateTime(2027, 4, 21, 11, 0), LocalDateTime(2027, 4, 25, 11, 0))
        assertEquals(due, backups(opened, BackupReminders.SAMSUNG))
    }

    @Test
    fun aShabbosNeverMakesASamsungsTwoBackupsOne() {
        // Opened on each day of a week with no Yom Tov near, Friday, December 11 among them.
        for (day in 6..12) {
            val opened = LocalDate(2026, 12, day)
            assertEquals(2, backups(opened, BackupReminders.SAMSUNG).size, "opened on ${opened.dayOfWeek}")
        }
    }

    @Test
    fun aBackupAlreadyPastIsNotSet() {
        val opened = LocalDate(2026, 12, 8)
        val due = LocalDateTime(2026, 12, 23, 11, 0)
        assertEquals(emptyList(), backups(opened, BackupReminders.SAMSUNG, now = due))
        val before = LocalDateTime(2026, 12, 23, 10, 59)
        assertEquals(listOf(due), backups(opened, BackupReminders.SAMSUNG, now = before))
    }

    @Test
    fun withEveryKindOffThereIsNoBackup() {
        assertEquals(emptyList(), backups(LocalDate(2026, 12, 8), BackupReminders.PAUSED, prefs = everyReminderOff))
    }

    @Test
    fun theIPhonesBackupsBeginBeforeItsRemindersEndAndFillWhatItHolds() {
        val opened = LocalDate(2026, 12, 8)
        val dates = backups(opened, BackupReminders.IPHONE).map { it.date }
        assertEquals(6, dates.size)
        assertTrue(opened.daysUntil(dates.first()) <= 56, "$dates")
        assertTrue(dates.zipWithNext { a, b -> a.daysUntil(b) }.all { it in 27..33 }, "a month apart: $dates")
        assertEquals(64, ReminderSpan.IPHONE.max + dates.size)
    }

    private fun date(at: Instant): LocalDate = at.toLocalDateTime(brooklyn.timeZone).date

    private fun List<Reminder>.bedikos() = filter { it.kind == ReminderKind.BEDIKAH }

    @Test
    fun aMorningBedikahReminderIsNeverBeforeTheDaysBedikahMayBegin() {
        // Synthetic: a reminder set for 6:00 AM in Brooklyn in January, before the day's start (sunrise, 7:20 AM).
        val date = LocalDate(2027, 1, 8)
        val start = Instant.parse("2027-01-08T12:20:00Z")
        val sunset = Instant.parse("2027-01-08T21:45:00Z")
        val early = everyReminderOn.copy(bedikahTime = LocalTime(6, 0))
        assertEquals(start, early.bedikahAt(date, BedikahTime.MORNING, sunset, start, brooklyn.timeZone))
        assertEquals(
            Instant.parse("2027-01-08T14:00:00Z"),
            NotificationPrefs().bedikahAt(date, BedikahTime.MORNING, sunset, start, brooklyn.timeZone),
        )
    }

    @Test
    fun aMorningBedikahIsRemindedOfFromSunriseThoughOneFromDawnCounts() {
        // SSH 196:4:1 and BB 16:1 n. ב: best after sunrise. A reminder set for 4:00 AM, on Sunday, December 6, day 3.
        val early = everyReminderOn.copy(bedikahTime = LocalTime(4, 0))
        val at =
            schedule(separation, Instant.parse("2026-12-06T05:00:00Z"), early)
                .ahead
                .bedikos()
                .first()
                .at
        assertEquals(clock.boundaries(LocalDate(2026, 12, 6), brooklyn).sunrise, at)
    }

    @Test
    fun aBedikahBestMadeADayLaterIsRemindedThatMorningOrAroundShabbosAndYomTov() {
        /** When she is reminded of the bedikah of day 30 after a period at [onset], five days before it. */
        fun reminded(
            onset: String,
            prefs: NotificationPrefs = everyReminderOn,
        ): Instant {
            val h = History().apply { cycle(onset) }
            val now = h.at(onset) + 24.days
            val list = schedule(h.entries, now, prefs, settings = Presets.of(PresetId.MORDECHAI_WILLIG)).ahead
            return list.single { it.text == ReminderText.Bedikah(BedikahSlot.AfterOnah) }.at
        }

        fun day(
            month: Int,
            day: Int,
        ) = clock.boundaries(LocalDate(2027, month, day), brooklyn)
        assertEquals(Instant.parse("2027-02-02T14:00:00Z"), reminded("2027-01-03T10:00"), "her morning time, 9:00")
        // Day 31 is Shabbos, 6 February: as the night of day 30 ends, or once Shabbos is over after a day onset.
        assertEquals(day(2, 5).sunrise.roundedLater(), reminded("2027-01-07T03:00"))
        val shabbos = clock.restWindows(LocalDate(2027, 2, 6), LocalDate(2027, 2, 6), brooklyn).single()
        assertEquals(shabbos.end.roundedLater(), reminded("2027-01-07T10:00"))
        // Day 31 is Friday, 5 February, and her time is after candle lighting.
        val late = everyReminderOn.copy(bedikahTime = LocalTime(19, 0))
        assertEquals(day(2, 5).sunrise.roundedLater(), reminded("2027-01-06T10:00", late))
        // Day 31 is the first day of Pesach, 22 April.
        assertEquals(day(4, 21).sunrise.roundedLater(), reminded("2027-03-23T03:00"))
    }

    @Test
    fun everyHefsekDayIsRemindedUntilOneIsRecordedButShabbos() {
        val list = schedule(sighting, Instant.parse("2026-12-02T17:00:00Z")).ahead
        val hefsek = list.filter { it.kind == ReminderKind.HEFSEK }
        // Thursday before sunset, Friday before candle lighting, then Sunday on; Shabbos itself gets none.
        assertEquals(listOf(3, 4, 6, 7, 8, 9).map { LocalDate(2026, 12, it) }, hefsek.map { date(it.at) })
        val friday = clock.boundaries(LocalDate(2026, 12, 4), brooklyn)
        val deadline = friday.candleLighting.roundedEarlier()
        assertEquals(ReminderText.Hefsek(deadline), hefsek[1].text)
        assertEquals(deadline - 1.hours, hefsek[1].at)
        assertTrue(hefsek.all { it.exact })

        val shabbos = list.first { it.kind == ReminderKind.REST_STATUS }
        assertEquals(friday.candleLighting - 1.hours, shabbos.at)
        assertEquals(ReminderText.RestStatus(false, RestState.AllSeparated, hefsekDue = true), shabbos.text)
    }

    @Test
    fun nothingInsideShabbosOrYomTov() {
        val now = Instant.parse("2026-12-02T17:00:00Z")
        val windows = clock.restWindows(date(now), LocalDate(2026, 12, 12), brooklyn)
        listOf(sighting, separation, cycle).forEach { entries ->
            val list = schedule(entries, now).ahead
            assertTrue(list.none { r -> windows.any { r.at in it } })
            assertTrue(list.all { it.at > now })
            assertEquals(list.sortedBy { it.at }, list)
        }
    }

    @Test
    fun bedikosAndMikvahNightInTheSevenDays() {
        val list = schedule(separation, Instant.parse("2026-12-06T02:00:00Z")).ahead
        val bedikos = list.bedikos()
        // Sunday Dec 6 (day 3) to Thursday Dec 10 (day 7), morning and afternoon.
        assertEquals(10, bedikos.size)
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(1), 3), bedikos.first().text)
        // The afternoon bedikah goes before sunset, by the bedikah lead (30 minutes unless changed).
        val sunset = sunset(LocalDate(2026, 12, 10)).roundedEarlier()
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(2), 7, sunset), bedikos.last().text)
        assertEquals(sunset - 30.minutes, bedikos.last().at)
        val night = nightfall(LocalDate(2026, 12, 10)).roundedLater()
        val mikvah = list.single { it.kind == ReminderKind.MIKVAH }
        assertEquals(ReminderText.Mikvah(night), mikvah.text)
        assertEquals(night - 3.hours, mikvah.at)
    }

    @Test
    fun onlyTheBedikosSheKeepsAreReminded() {
        // Synthetic: days 1, 4 and 7, before sunset only (ADR 0088). From day 3, Sunday Dec 6: days 4 and 7.
        val plan = days147(BedikahTime.BEFORE_SUNSET)
        val bedikos =
            schedule(separation, Instant.parse("2026-12-06T02:00:00Z"), settings = settings.copy(bedikos = plan))
                .ahead
                .bedikos()
        val sunsets = listOf(7, 10).map { sunset(LocalDate(2026, 12, it)).roundedEarlier() }
        assertEquals(sunsets.map { it - 30.minutes }, bedikos.map { it.at })
        assertEquals(listOf(4, 7), bedikos.map { (it.text as ReminderText.Bedikah).day })
        // Keeping none, none is reminded.
        val none = settings.copy(bedikos = BedikahPlan.NONE)
        assertTrue(
            schedule(separation, Instant.parse("2026-12-06T02:00:00Z"), settings = none).ahead.bedikos().isEmpty(),
        )
    }

    @Test
    fun aMikvahRecordedEarlyKeepsTheBedikahReminders() {
        // The mikvah saved on the evening of day 3 (Sunday Dec 6) does not count, so day 7 is still reminded.
        val early = sampleSeparation().apply { mikvah("2026-12-06T20:00") }.entries
        val bedikos = schedule(early, Instant.parse("2026-12-06T02:00:00Z")).ahead.bedikos()
        assertEquals(10, bedikos.size)
        assertEquals(LocalDate(2026, 12, 10), date(bedikos.last().at))
    }

    @Test
    fun aBedikahAlreadyCheckedOffGetsNoReminder() {
        val now = Instant.parse("2026-12-06T02:00:00Z")
        val done = setOf<Pair<LocalDate, BedikahSlot>>(LocalDate(2026, 12, 6) to BedikahSlot.OfDay(1))
        val list = schedule(separation, now, checkedOff = done).ahead
        val bedikos = list.bedikos()
        assertEquals(9, bedikos.size)
        val sunset = sunset(LocalDate(2026, 12, 6)).roundedEarlier()
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(2), 3, sunset), bedikos.first().text)
    }

    @Test
    fun separatedStretchesApartInOneShabbosAreEachNamed() {
        // Mikvah on Friday night Dec 11, then a sighting on Shabbos afternoon: permitted between the two.
        val history = sampleSeparation("2026-12-04T14:00")
        val fridayMikvah = history.mikvah("2026-12-11T19:00")
        val again = history.sighting("2026-12-12T14:00")
        val window = clock.restWindows(LocalDate(2026, 12, 11), LocalDate(2026, 12, 12), brooklyn).single()
        val snapshot =
            Engine.snapshot(
                history.entries,
                settings,
                brooklyn,
                Instant.parse("2026-12-11T12:00:00Z"),
                clock,
            )
        val rest = snapshot.rests(ReminderSpan.ANDROID.days).single { it.at == window.start }
        val spans = listOf(window.start.roundedEarlier()..<fridayMikvah.at, again.at..<window.end.roundedLater())
        assertEquals(RestState.SeparatedPart(spans), rest.state)
    }

    @Test
    fun aMikvahNightOnShabbosIsNamedInTheNotificationBefore() {
        // Hefsek on Friday Dec 4: the seven days end on Friday Dec 11, so mikvah night is Friday night.
        val list = schedule(sampleSeparation("2026-12-04T14:00").entries, Instant.parse("2026-12-10T15:00:00Z")).ahead
        val status = list.first { it.kind == ReminderKind.REST_STATUS }.text as ReminderText.RestStatus
        assertEquals(nightfall(LocalDate(2026, 12, 11)).roundedLater(), status.mikvahNight)
    }

    @Test
    fun aMikvahNightAfterShabbosIsNamedInTheNotificationBefore() {
        // Hefsek on Shabbos Dec 5: the seven days end on Shabbos Dec 12, so mikvah night is Motzei Shabbos.
        val list = schedule(sampleSeparation("2026-12-05T14:00").entries, Instant.parse("2026-12-10T15:00:00Z")).ahead
        val status = list.first { it.kind == ReminderKind.REST_STATUS }.text as ReminderText.RestStatus
        assertEquals(nightfall(LocalDate(2026, 12, 12)).roundedLater(), status.mikvahNight)
    }

    @Test
    fun aShailahWhilePermittedKeepsShabbosSeparated() {
        val entries = sampleCycle().apply { shailah("2026-12-15T10:00") }.entries
        val list = schedule(entries, Instant.parse("2026-12-16T15:00:00Z")).ahead
        val status = list.first { it.kind == ReminderKind.REST_STATUS }.text as ReminderText.RestStatus
        assertEquals(RestState.AllSeparated, status.state)
    }

    private val onahWithBedikah =
        Engine
            .computeTimeline(
                cycle,
                settings,
                brooklyn,
                LocalDate(2026, 12, 20),
                LocalDate(2027, 1, 10),
                left = emptyList(),
                clock,
            ).onahs
            .first { it.start > Instant.parse("2026-12-24T15:00:00Z") && it.bedikah != null }

    @Test
    fun aBedikahIsDueAsTheOnahEnds() {
        val list = schedule(cycle, Instant.parse("2026-12-24T15:00:00Z")).ahead
        val after = list.filter { it.text == ReminderText.Bedikah(BedikahSlot.AfterOnah) }
        assertEquals(onahWithBedikah.told.endExclusive, after.first().at)
    }

    @Test
    fun permittedShabbosAndSwitchedOffKinds() {
        val list = schedule(cycle, Instant.parse("2026-12-11T15:00:00Z")).ahead
        val status = list.first { it.kind == ReminderKind.REST_STATUS }
        assertEquals(ReminderText.RestStatus(false, RestState.AllPermitted, false), status.text)
        assertTrue(
            schedule(
                cycle,
                Instant.parse("2026-12-11T15:00:00Z"),
                NotificationPrefs(off = setOf(ReminderKind.REST_STATUS)),
            ).ahead.isEmpty(),
        )
    }

    @Test
    fun yomTovNextToShabbosGetsOneStatusAndNothingInside() {
        // Pesach 2027 in the diaspora: Thursday and Friday Yom Tov, then Shabbos, as one window.
        val now = Instant.parse("2027-04-20T12:00:00Z")
        val window = clock.restWindows(LocalDate(2027, 4, 21), LocalDate(2027, 4, 24), brooklyn).single()
        assertEquals(3, window.days.size)
        val list = schedule(cycle, now).ahead
        val statuses = list.filter { it.kind == ReminderKind.REST_STATUS && it.at < window.end }
        assertEquals(listOf(window.start - 1.hours), statuses.map { it.at })
        assertTrue((statuses.single().text as ReminderText.RestStatus).yomTov)
        assertTrue(list.none { it.at in window })
    }

    @Test
    fun twoDayYomTovIsOneWindow() {
        // Find a two-day Yom Tov on weekdays in 2027 and check its one status notification.
        val windows = clock.restWindows(LocalDate(2027, 1, 1), LocalDate(2027, 12, 31), brooklyn)
        val twoDay = windows.first { w -> w.days.size == 2 && w.days.all { it.isYomTov && !it.isShabbos } }
        val now = twoDay.start - 30.hours
        val list = schedule(cycle, now).ahead
        assertEquals(1, list.count { it.kind == ReminderKind.REST_STATUS && it.at < twoDay.end })
        assertTrue(list.none { it.at in twoDay })
    }

    @Test
    fun anOnahDuringShabbosMakesItSeparatedForPart() {
        // Onah beinonis from the sighting on Sunday Nov 29 by day: day 30 is Monday Dec 28. Haflagah and yom
        // hachodesh need more history. Look for the first Shabbos with an onah inside it instead of fixing one.
        val list = schedule(cycle, Instant.parse("2026-12-24T15:00:00Z")).ahead
        val onahs = list.filter { it.kind == ReminderKind.ONAH && it.bedikahSlot == null }
        assertTrue(onahs.isNotEmpty())
        assertTrue(onahs.all { it.text is ReminderText.OnahStart })
    }

    @Test
    fun aHefsekReminderIsShownUntilItsDeadline() {
        val deadline = clock.hefsekDeadline(LocalDate(2026, 12, 3), brooklyn)
        val hefsek = ReminderText.Hefsek(deadline.roundedEarlier())
        assertTrue(schedule(sighting, deadline - 30.minutes).earlier.any { it.text == hefsek })
        // Past the minute it names, but not yet past the sunset itself.
        assertTrue(deadline.roundedEarlier() < deadline - 1.seconds)
        assertTrue(schedule(sighting, deadline - 1.seconds).earlier.any { it.text == hefsek })
        assertTrue(schedule(sighting, deadline + 1.minutes).earlier.none { it.text == hefsek })
    }

    @Test
    fun theShabbosStatusIsShownUntilShabbosEnds() {
        val window = clock.restWindows(LocalDate(2026, 12, 5), LocalDate(2026, 12, 5), brooklyn).single()
        val during = schedule(sighting, window.start + 20.hours).earlier
        val status = during.single { it.kind == ReminderKind.REST_STATUS }
        assertEquals(clock.boundaries(LocalDate(2026, 12, 4), brooklyn).candleLighting - 1.hours, status.at)
        assertEquals(ReminderText.RestStatus(false, RestState.AllSeparated, hefsekDue = true), status.text)
        assertTrue(schedule(sighting, window.end + 1.minutes).earlier.none { it.kind == ReminderKind.REST_STATUS })
    }

    @Test
    fun aBedikahIsShownUntilSunsetUnlessCheckedOff() {
        // Sunday Dec 6 is day 3; its morning bedikah went at 9:00.
        val day = LocalDate(2026, 12, 6)
        val morning = ReminderText.Bedikah(BedikahSlot.OfDay(1), 3)
        val now = Instant.parse("2026-12-06T16:00:00Z")
        assertTrue(schedule(separation, now).earlier.any { it.text == morning })
        val checked = setOf(day to BedikahSlot.OfDay(1))
        assertTrue(schedule(separation, now, checkedOff = checked).earlier.none { it.text == morning })
        val sunset = sunset(day)
        assertTrue(sunset.roundedEarlier() < sunset - 1.seconds)
        assertTrue(schedule(separation, sunset - 1.seconds).earlier.any { it.text == morning })
        assertTrue(schedule(separation, sunset + 1.minutes).earlier.none { it.text == morning })
    }

    @Test
    fun earlierIsLatestFirst() {
        // 4:15 PM on day 3: both of its bedikos have gone, and sunset has not.
        val now = Instant.parse("2026-12-06T21:15:00Z")
        val earlier = schedule(separation, now).earlier
        assertEquals(2, earlier.count { it.kind == ReminderKind.BEDIKAH })
        assertEquals(earlier.sortedByDescending { it.at }, earlier)
    }

    @Test
    fun anOnahReminderIsShownUntilTheOnahEnds() {
        val onah = onahWithBedikah
        val text = ReminderText.OnahStart(onah.slot.onah, onah.start.roundedEarlier())
        assertTrue(schedule(cycle, onah.start + 1.minutes).earlier.any { it.text == text })
        assertTrue(schedule(cycle, onah.end + 1.minutes).earlier.none { it.text == text })
    }

    @Test
    fun theBedikahAfterAnOnahIsShownForAsLongAsTodayAsksForIt() {
        val onah = onahWithBedikah
        val after =
            schedule(cycle, onah.end + 1.minutes).earlier.single {
                it.text ==
                    ReminderText.Bedikah(BedikahSlot.AfterOnah)
            }
        assertEquals(onah.bedikahAwaitedUntil ?: Instant.DISTANT_FUTURE, after.ends)
    }

    @Test
    fun theBedikahAfterAnOnahGoesByTheOnahSwitchAndIsOnlyHers() {
        val now = onahWithBedikah.end + 1.minutes

        fun reminded(
            prefs: NotificationPrefs,
            hers: Boolean = true,
        ) = schedule(cycle, now, prefs, hers = hers).earlier.any { it.bedikahSlot == BedikahSlot.AfterOnah }
        assertTrue(reminded(everyReminderOn.turned(ReminderKind.BEDIKAH, false)))
        assertFalse(reminded(everyReminderOn.turned(ReminderKind.ONAH, false)))
        assertFalse(reminded(everyReminderOn, hers = false))
    }

    @Test
    fun thePhoneRemindsOfTheSevenDaysBedikosOnlyOnceTurnedOn() {
        val now = Instant.parse("2026-12-06T02:00:00Z")
        assertTrue(schedule(separation, now, NotificationPrefs()).ahead.bedikos().isEmpty())
        assertTrue(schedule(separation, now, hers = false).ahead.bedikos().isEmpty())
        // What a phone stored before the switch had this meaning does not turn it on.
        val before = NotificationPrefsCodec.decode(Json.parseToJsonElement("""{"bedikos": true}"""))
        assertEquals(NotificationPrefs(), before)
        val on = NotificationPrefsCodec.decode(NotificationPrefsCodec.encode(before.turned(ReminderKind.BEDIKAH, true)))
        assertTrue(schedule(separation, now, on).ahead.bedikos().isNotEmpty())
    }

    @Test
    fun aDaysTwoBedikosDueAtOneMinuteAreTwoReminders() {
        val sunset = sunset(LocalDate(2026, 12, 7)).roundedEarlier()
        val at = (sunset - 30.minutes).toLocalDateTime(brooklyn.timeZone).time
        val now = Instant.parse("2026-12-07T15:00:00Z")
        val atOnce = schedule(separation, now, everyReminderOn.copy(bedikahTime = at)).ahead.bedikos()
        assertEquals(2, atOnce.count { it.at == sunset - 30.minutes })
    }

    @Test
    fun mikvahNightIsShownUntilDawn() {
        val night = nightfall(LocalDate(2026, 12, 10)).roundedLater()
        val dawn = clock.boundaries(LocalDate(2026, 12, 11), brooklyn).dawn
        val mikvah = ReminderText.Mikvah(night)
        assertTrue(schedule(separation, night + 2.hours).earlier.any { it.text == mikvah })
        assertTrue(schedule(separation, dawn + 1.minutes).earlier.none { it.text == mikvah })
    }

    @Test
    fun theYomTovStatusIsShownOnItsLastDayAndNothingFromInsideItAfter() {
        // Pesach 2027 in the diaspora: Thursday and Friday Yom Tov, then Shabbos, as one window.
        val window = clock.restWindows(LocalDate(2027, 4, 21), LocalDate(2027, 4, 24), brooklyn).single()
        val status = schedule(cycle, window.end - 2.hours).earlier.single { it.kind == ReminderKind.REST_STATUS }
        assertEquals(window.start - 1.hours, status.at)
        assertTrue(
            schedule(cycle, window.end + 1.hours).earlier.none {
                it.at in window ||
                    it.kind == ReminderKind.REST_STATUS
            },
        )
    }
}

class NotificationPrefsCodecTest {
    @Test
    fun roundTripAndDefaults() {
        val prefs =
            NotificationPrefs(
                off = setOf(ReminderKind.ONAH),
                leads =
                    NotificationPrefs.DEFAULT_LEADS +
                        (ReminderKind.HEFSEK to kotlin.time.Duration.parse("30m")) +
                        (ReminderKind.BEDIKAH to kotlin.time.Duration.parse("1h")),
                bedikahTime = kotlinx.datetime.LocalTime(8, 15),
                discreet = true,
                discreetText = "Water the plants",
            )
        assertEquals(prefs, NotificationPrefsCodec.decode(NotificationPrefsCodec.encode(prefs)))
        assertEquals(NotificationPrefs(), NotificationPrefsCodec.decode(JsonPrimitive(3)))
        val odd =
            Json.parseToJsonElement(
                """{"onah": "yes", "onah-lead": -5, "bedikah-time": "25:00"}""",
            )
        assertEquals(NotificationPrefs(), NotificationPrefsCodec.decode(odd))
    }
}
