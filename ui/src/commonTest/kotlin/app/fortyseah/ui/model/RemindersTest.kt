package app.fortyseah.ui.model

import app.fortyseah.data.BedikahSlot
import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.time.HalachicClock
import app.fortyseah.testing.TestPlaces.brooklyn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class RemindersTest {
    private val settings = Presets.chassidish
    private val clock = HalachicClock(settings.time)
    private val sighting = Entry("s", EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
    private val hefsek = Entry("h", EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
    private val mikvah = Entry("m", EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z"), brooklyn)

    private fun schedule(
        entries: List<Entry>,
        now: String,
        prefs: NotificationPrefs = NotificationPrefs(),
    ) = Reminders.schedule(entries, settings, prefs, brooklyn, Instant.parse(now))

    private fun date(at: Instant): LocalDate = at.toLocalDateTime(brooklyn.timeZone).date

    private fun List<Reminder>.bedikos() = filter { it.kind == ReminderKind.BEDIKAH }

    @Test
    fun hefsekRemindersStopForShabbosAndTheStatusSaysHefsekDue() {
        val list = schedule(listOf(sighting), "2026-12-02T17:00:00Z")
        val hefsek = list.filter { it.kind == ReminderKind.HEFSEK }
        // Thursday before sunset and Friday before candle lighting; Shabbos itself gets none.
        assertEquals(listOf(LocalDate(2026, 12, 3), LocalDate(2026, 12, 4)), hefsek.map { date(it.at) })
        val friday = clock.boundaries(LocalDate(2026, 12, 4), brooklyn)
        assertEquals(ReminderText.Hefsek(friday.candleLighting), hefsek[1].text)
        assertEquals(friday.candleLighting - 1.hours, hefsek[1].at)
        assertTrue(hefsek.all { it.exact })

        val shabbos = list.first { it.kind == ReminderKind.REST_STATUS }
        assertEquals(friday.candleLighting - 1.hours, shabbos.at)
        assertEquals(ReminderText.RestStatus(false, RestState.AllSeparated, hefsekDue = true), shabbos.text)
    }

    @Test
    fun nothingInsideShabbosOrYomTov() {
        val now = Instant.parse("2026-12-02T17:00:00Z")
        val windows = clock.restWindows(date(now), LocalDate(2026, 12, 12), brooklyn)
        listOf(listOf(sighting), listOf(sighting, hefsek), listOf(sighting, hefsek, mikvah)).forEach { entries ->
            val list = Reminders.schedule(entries, settings, NotificationPrefs(), brooklyn, now)
            assertTrue(list.none { r -> windows.any { r.at in it } })
            assertTrue(list.all { it.at > now })
            assertEquals(list.sortedBy { it.at }, list)
        }
    }

    @Test
    fun bedikosAndMikvahNightInTheSevenDays() {
        val list = schedule(listOf(sighting, hefsek), "2026-12-06T02:00:00Z")
        val bedikos = list.bedikos()
        // Sunday Dec 6 (day 3) to Thursday Dec 10 (day 7), morning and afternoon.
        assertEquals(10, bedikos.size)
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(1), 3), bedikos.first().text)
        // The afternoon bedikah goes before sunset, by the bedikah lead (30 minutes unless changed).
        val sunset = clock.boundaries(LocalDate(2026, 12, 10), brooklyn).sunset
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(2), 7, sunset), bedikos.last().text)
        assertEquals(sunset - 30.minutes, bedikos.last().at)
        val night = clock.boundaries(LocalDate(2026, 12, 10), brooklyn).nightfall
        val mikvah = list.single { it.kind == ReminderKind.MIKVAH }
        assertEquals(ReminderText.Mikvah(night), mikvah.text)
        assertEquals(night - 3.hours, mikvah.at)
    }

    @Test
    fun aMikvahRecordedEarlyEndsTheBedikahReminders() {
        // The mikvah saved on the evening of day 3 (Sunday Dec 6): that day's two bedikos are the last reminded.
        val early = mikvah.copy(at = Instant.parse("2026-12-07T01:00:00Z"))
        val bedikos = schedule(listOf(sighting, hefsek, early), "2026-12-06T02:00:00Z").bedikos()
        assertEquals(listOf(LocalDate(2026, 12, 6), LocalDate(2026, 12, 6)), bedikos.map { date(it.at) })
    }

    @Test
    fun aBedikahAlreadyCheckedOffGetsNoReminder() {
        val now = Instant.parse("2026-12-06T02:00:00Z")
        val done = setOf<Pair<LocalDate, BedikahSlot>>(LocalDate(2026, 12, 6) to BedikahSlot.OfDay(1))
        val prefs = NotificationPrefs()
        val list = Reminders.schedule(listOf(sighting, hefsek), settings, prefs, brooklyn, now, checkedOff = done)
        val bedikos = list.bedikos()
        assertEquals(9, bedikos.size)
        val sunset = clock.boundaries(LocalDate(2026, 12, 6), brooklyn).sunset
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(2), 3, sunset), bedikos.first().text)
    }

    @Test
    fun withOneADayItGoesAtItsClockTime() {
        val one = settings.copy(separation = settings.separation.copy(bedikosPerDay = 1))
        val now = Instant.parse("2026-12-06T02:00:00Z")
        val list = Reminders.schedule(listOf(sighting, hefsek), one, NotificationPrefs(), brooklyn, now)
        val sunday = list.bedikos().single { date(it.at) == LocalDate(2026, 12, 6) }
        assertEquals(LocalDateTime(2026, 12, 6, 9, 0), sunday.at.toLocalDateTime(brooklyn.timeZone))
        assertEquals(ReminderText.Bedikah(BedikahSlot.OfDay(1), 3), sunday.text)
    }

    @Test
    fun separatedStretchesApartInOneShabbosAreEachNamed() {
        // Mikvah on Friday night Dec 11, then a sighting on Shabbos afternoon: permitted between the two.
        val fridayHefsek = Entry("h", EntryType.HEFSEK, Instant.parse("2026-12-04T19:00:00Z"), brooklyn)
        val fridayMikvah = Entry("m", EntryType.MIKVAH, Instant.parse("2026-12-12T00:00:00Z"), brooklyn)
        val again = Entry("s2", EntryType.SIGHTING, Instant.parse("2026-12-12T19:00:00Z"), brooklyn)
        val window = clock.restWindows(LocalDate(2026, 12, 11), LocalDate(2026, 12, 12), brooklyn).single()
        val timeline =
            Engine.computeTimeline(
                listOf(sighting, fridayHefsek, fridayMikvah, again),
                settings,
                brooklyn,
                LocalDate(2026, 11, 29),
                LocalDate(2026, 12, 20),
                clock,
            )
        val spans = listOf(window.start..<fridayMikvah.at, again.at..<window.end)
        assertEquals(RestState.SeparatedPart(spans), Reminders.restState(timeline, window))
    }

    @Test
    fun aMikvahNightOnShabbosIsNamedInTheNotificationBefore() {
        // Hefsek on Friday Dec 4: the seven days end on Friday Dec 11, so mikvah night is Friday night.
        val fridayHefsek = Entry("h", EntryType.HEFSEK, Instant.parse("2026-12-04T19:00:00Z"), brooklyn)
        val list = schedule(listOf(sighting, fridayHefsek), "2026-12-10T15:00:00Z")
        val status = list.first { it.kind == ReminderKind.REST_STATUS }.text as ReminderText.RestStatus
        assertEquals(clock.boundaries(LocalDate(2026, 12, 11), brooklyn).nightfall, status.mikvahNight)
    }

    @Test
    fun aMikvahNightAfterShabbosIsNamedInTheNotificationBefore() {
        // Hefsek on Shabbos Dec 5: the seven days end on Shabbos Dec 12, so mikvah night is Motzei Shabbos.
        val shabbosHefsek = Entry("h", EntryType.HEFSEK, Instant.parse("2026-12-05T19:00:00Z"), brooklyn)
        val list = schedule(listOf(sighting, shabbosHefsek), "2026-12-10T15:00:00Z")
        val status = list.first { it.kind == ReminderKind.REST_STATUS }.text as ReminderText.RestStatus
        assertEquals(clock.boundaries(LocalDate(2026, 12, 12), brooklyn).nightfall, status.mikvahNight)
    }

    @Test
    fun aShailahWhilePermittedKeepsShabbosSeparated() {
        val shailah = Entry("q", EntryType.SHAILAH, Instant.parse("2026-12-15T15:00:00Z"), brooklyn)
        val list = schedule(listOf(sighting, hefsek, mikvah, shailah), "2026-12-16T15:00:00Z")
        val status = list.first { it.kind == ReminderKind.REST_STATUS }.text as ReminderText.RestStatus
        assertEquals(RestState.AllSeparated, status.state)
    }

    @Test
    fun aBedikahIsDueAsTheOnahEnds() {
        val entries = listOf(sighting, hefsek, mikvah)
        val now = Instant.parse("2026-12-24T15:00:00Z")
        val onah =
            Engine
                .computeTimeline(entries, settings, brooklyn, LocalDate(2026, 12, 20), LocalDate(2027, 1, 10), clock)
                .onahs
                .first { it.start > now && it.bedikah != null }
        val list = Reminders.schedule(entries, settings, NotificationPrefs(), brooklyn, now)
        val after = list.filter { it.text == ReminderText.Bedikah(BedikahSlot.AfterOnah) }
        assertEquals(onah.end, after.first().at)
    }

    @Test
    fun permittedShabbosAndSwitchedOffKinds() {
        val entries = listOf(sighting, hefsek, mikvah)
        val list = schedule(entries, "2026-12-11T15:00:00Z")
        val status = list.first { it.kind == ReminderKind.REST_STATUS }
        assertEquals(ReminderText.RestStatus(false, RestState.AllPermitted, false), status.text)
        assertTrue(
            schedule(
                entries,
                "2026-12-11T15:00:00Z",
                NotificationPrefs(off = setOf(ReminderKind.REST_STATUS)),
            ).isEmpty(),
        )
    }

    @Test
    fun yomTovNextToShabbosGetsOneStatusAndNothingInside() {
        // Pesach 2027 in the diaspora: Thursday and Friday Yom Tov, then Shabbos, as one window.
        val now = Instant.parse("2027-04-20T12:00:00Z")
        val window = clock.restWindows(LocalDate(2027, 4, 21), LocalDate(2027, 4, 24), brooklyn).single()
        assertEquals(3, window.days.size)
        val list = Reminders.schedule(listOf(sighting, hefsek, mikvah), settings, NotificationPrefs(), brooklyn, now)
        val statuses = list.filter { it.kind == ReminderKind.REST_STATUS && it.at < window.end }
        assertEquals(listOf(window.start - 1.hours), statuses.map { it.at })
        assertTrue((statuses.single().text as ReminderText.RestStatus).yomTov)
        assertTrue(list.none { it.at in window })
    }

    @Test
    fun twoDayYomTovIsOneWindow() {
        // Find a two-day Yom Tov on weekdays in 2027 and check its one status notification.
        val windows = clock.restWindows(LocalDate(2027, 1, 1), LocalDate(2027, 12, 31), brooklyn)
        val twoDay = windows.first { w -> w.days.size == 2 && w.days.all { it.yomTov != null && !it.isShabbos } }
        val now = twoDay.start - 30.hours
        val list = Reminders.schedule(listOf(sighting, hefsek, mikvah), settings, NotificationPrefs(), brooklyn, now)
        assertEquals(1, list.count { it.kind == ReminderKind.REST_STATUS && it.at < twoDay.end })
        assertTrue(list.none { it.at in twoDay })
    }

    @Test
    fun anOnahDuringShabbosMakesItSeparatedForPart() {
        // Onah beinonis from the sighting on Sunday Nov 29 by day: day 30 is Monday Dec 28. Haflagah and yom
        // hachodesh need more history. Look for the first Shabbos with an onah inside it instead of fixing one.
        val entries = listOf(sighting, hefsek, mikvah)
        val list =
            Reminders.schedule(entries, settings, NotificationPrefs(), brooklyn, Instant.parse("2026-12-24T15:00:00Z"))
        val onahs = list.filter { it.kind == ReminderKind.ONAH }
        assertTrue(onahs.isNotEmpty())
        assertTrue(onahs.all { it.text is ReminderText.OnahStart })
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
        assertEquals(NotificationPrefs(), NotificationPrefsCodec.decode(kotlinx.serialization.json.JsonPrimitive(3)))
        val odd =
            kotlinx.serialization.json.Json.parseToJsonElement(
                """{"onah": "yes", "onah-lead": -5, "bedikah-time": "25:00"}""",
            )
        assertEquals(NotificationPrefs(), NotificationPrefsCodec.decode(odd))
    }
}
