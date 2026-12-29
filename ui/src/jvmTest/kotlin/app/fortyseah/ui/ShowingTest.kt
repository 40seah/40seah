package app.fortyseah.ui

import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.sync.ShowResult
import app.fortyseah.design.res.ok
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.value_off
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.string
import app.fortyseah.testing.Couple
import app.fortyseah.testing.DELETED_ENTRY
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.SAMPLE_KAVUA
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.boston
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.miami
import app.fortyseah.testing.add
import app.fortyseah.testing.at
import app.fortyseah.testing.fileThatSets
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.nightfall
import app.fortyseah.ui.model.BackupReminders
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PHONE_KEYS
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ReminderSpan
import app.fortyseah.ui.model.ToConfirmCodec
import app.fortyseah.ui.model.Waiting
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_delete
import app.fortyseah.ui.res.entry_save
import app.fortyseah.ui.res.missing_bedikah_checked
import app.fortyseah.ui.res.notif_onah_note
import app.fortyseah.ui.res.notify_permitted_shabbos
import app.fortyseah.ui.res.notify_separated_shabbos
import app.fortyseah.ui.res.preset_custom
import app.fortyseah.ui.res.refused_text
import app.fortyseah.ui.res.refused_title
import app.fortyseah.ui.res.saved_edit
import app.fortyseah.ui.res.setup_done
import app.fortyseah.ui.res.slot_morning
import app.fortyseah.ui.res.type_shailah
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.settings.HowTo
import app.fortyseah.ui.text.checkOffReminder
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.text.scheduledReminders
import app.fortyseah.ui.text.typeNameResource
import app.fortyseah.ui.tour.TourPage
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.place.PlaceSetting
import app.fortyseah.zmanim.ui.res.change_location
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** A phone that shows another's calendar: the same screens, which refuse a change. Synthetic histories throughout. */
class ShowingTest {
    /** Noon in Brooklyn on day 5 of her seven days, with a day not recorded and a shailah still open. */
    private val couple = Couple(TestClock(Instant.parse("2027-01-05T17:00:00Z")))
    private val clock = couple.clock
    private val hers = couple.hers.apply { add(separation()).also { settings.saveBedikahPlan(EVERY_BEDIKAH) } }
    private val herShailah = hers.entries.active().single { it.type == EntryType.SHAILAH }
    private val his = couple.his
    private val hisPhone =
        object : ReminderPhone(canPickFiles = true, backupName = "Google") {
            override val canRequestLocation = true
            var asked = 0

            override var locationAllowed = false

            override fun requestNotifications() {
                asked++
            }
        }
    private val herModel by lazy { appOn(couple.herPhone, clock) }
    private val hisModel = appOn(couple.hisPhone, clock, hisPhone)

    private fun separation() =
        History().apply {
            sighting(SIGHTED + "T10:00")
            hefsek("2026-12-31T15:00")
            bedikah("2027-01-02T09:00")
            shailah("2027-01-04T09:00")
        }

    private fun pair() = runBlocking { couple.pair(hisModel.shares) }

    /** Her phone sends what is new, and his takes it. */
    private fun sync() =
        runBlocking {
            couple.herSharing.sync()
            hisModel.shares.sync()
        }

    private fun assertHersIsShown(message: String? = null) =
        assertEquals(hers.changeLog.current(), his.changeLog.current(), message)

    /** Every way there is to change the calendar, each with what it would need to do it. */
    private val writers: Map<String, suspend AppModel.() -> Unit> =
        run {
            val entry = hers.entries.active().first { it.type == EntryType.HEFSEK }
            val pattern = KavuaPattern(KavuaKind.HAFLAGAH, Onah.DAY, 28, 0, listOf(entry.id), inOnahs = false)
            mapOf(
                "press" to { press().also { leaveApp() } },
                "pressOn" to
                    {
                        this.entry
                            .pressOn(
                                NOT_RECORDED,
                                checkNotNull(calendar.day(NOT_RECORDED)).action,
                            ).also { entry(this) }
                    },
                "saveOn" to { press().also { this.entry.saveOn(NOT_RECORDED) } },
                "saveNow" to { press().also { this.entry.saveNow() } },
                "tapBedikah" to
                    {
                        bedikos
                            .bedikahDays()
                            .flatMap {
                                it.ticks
                            }.forEach { bedikos.tapBedikah(it, NOT_RECORDED) }
                            .also { this.entry.cancel() }
                    },
                "checkOff" to { bedikos.checkOff(BedikahSlot.OfDay(1)) },
                "checkOffReminder" to { checkOffReminder(mapOf("slot" to "1", "day" to "$NOT_RECORDED")) },
                "askAboutBedikah" to { bedikos.askAboutBedikah(bedikos.bedikahDays().last()).also { entry(this) } },
                "answerMissingBedikah checked" to { bedikos.answerMissingBedikah(NOT_RECORDED, checked = true) },
                "answerMissingBedikah missed" to { bedikos.answerMissingBedikah(NOT_RECORDED, checked = false) },
                "openEntry" to
                    { this.entry.openEntry(entry.id).also { this.entry.setNote("his").also { this.entry.submit() } } },
                "deleteEditing" to
                    {
                        this.entry
                            .openEntry(entry.id)
                            .also { this.entry.deleteEditing() }
                            .also { this.entry.cancel() }
                    },
                "restore" to { records.restore(DELETED_ENTRY) },
                "answerNow" to { shailahs.answerNow(herShailah.id, ShailahOutcome.CONTINUE) },
                "savePastPeriods" to
                    {
                        records.savePastPeriods(
                            listOf(PastPeriod(LocalDate(2026, 10, 25), Onah.DAY)),
                            wentToMikvah = true,
                        )
                    },
                "choosePreset" to { settings.choosePreset(PresetId.CHABAD) },
                "startCustomFrom" to { settings.startCustomFrom(PresetId.CHABAD) },
                "setRule" to { settings.setRule("vestos.kavua-activation", "automatic-simple") },
                "setCalendarTimes" to
                    { settings.setCalendarTimes(settings.halachic().time.copy(candleLightingMinutes = 40)) },
                "remindOfBedikos" to { settings.remindOfBedikos(BedikahPlan.NONE) },
                "answerRav" to { settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null) },
                "decideKavua" to { settings.decideKavua(pattern, KavuaChoice.ACCEPTED) },
                "correctPlace" to {
                    (if (this === hisModel) his else hers).keepWaiting(entry)
                    saves.correctPlace(london)
                },
                "importFile" to { records.importFile(anotherPhonesFile, PASSPHRASE) },
            )
        }

    private fun entry(model: AppModel) = model.entry.submit()

    /** [entry] waits to be confirmed on this phone. */
    private fun LocalStore.keepWaiting(entry: StoredEntry) =
        settings.put(PhoneValue.TO_CONFIRM, ToConfirmCodec.encode(listOf(Waiting(entry))))

    @Test
    fun nothingOnHisPhoneWrites() {
        pair()
        val before = his.changeLog.current()
        val pages = hisModel.pages.stack.toList()
        writers.forEach { (name, write) ->
            runBlocking { hisModel.write() }
            assertEquals(name !in NOT_TAPS, hisModel.refused, name)
            hisModel.sawRefused()
            assertEquals(before, his.changeLog.current(), name)
            assertNull(hisModel.entry.draft, name)
            assertEquals(pages, hisModel.pages.stack, name)
        }
    }

    /** Each on a phone of its own, so none leans on what another did. */
    @Test
    fun theSameCallsWriteOnHerPhone() =
        writers.keys.forEach { name ->
            ShowingTest().run {
                val before = hers.changeLog.current()
                runBlocking { herModel.apply { writers.getValue(name)() } }
                assertTrue(before != hers.changeLog.current(), name)
            }
        }

    @Test
    fun hisTimesAreForTheCityOfHerLatestEntry() {
        hers.entries.add(EntryType.BEDIKAH, clock.now() - 1.hours, miami)
        hers.entries.add(EntryType.BEDIKAH, clock.now() + 1.days, london)
        pair()
        assertEquals(miami, hisModel.calendar.place())
        assertEquals(brooklyn, hisModel.locations.place)
        herModel.locations.chooseDefaultPlace(miami)
        assertEquals(herModel.calendar.today()?.view, hisModel.calendar.today()?.view)
        assertEquals(miami, hisModel.calendar.today()?.place)
        // Where he is moves only his own times.
        hisModel.locations.foundPlace(jerusalem)
        assertEquals(miami, hisModel.calendar.place())
        assertEquals(jerusalem, hisModel.locations.place)
    }

    @Test
    fun withNoEntryItIsHisOwnCity() {
        hers.entries.active().forEach { hers.entries.delete(it.id) }
        pair()
        assertEquals(brooklyn, hisModel.calendar.place())
    }

    private fun textsOn(
        model: AppModel,
        open: AppModel.() -> Unit = {},
    ): List<String> = drawnStill(model.apply(open)) { texts() }

    @Test
    fun theStatusBeforeShabbosReadsTheSameAsHers() {
        // Friday morning, a week after her mikvah: her shailah still waits, then is answered OK.
        hers.add(History().apply { mikvah("2027-01-07T20:00") })
        clock.time = Instant.parse("2027-01-15T15:00:00Z")
        pair()
        hisModel.turnOn(ReminderKind.REST_STATUS)
        herModel.settings.setNotificationPrefs(hisModel.settings.notificationPrefs())

        fun sameOnBoth(text: StringResource) {
            val (his, hers) = listOf(hisModel, herModel).map { runBlocking { recentNotifications(it, false) } }
            assertEquals(hers, his)
            assertEquals(string(text), his.next?.text?.text)
        }
        sameOnBoth(Res.string.notify_separated_shabbos)
        hers.entries.edit(herShailah.id, outcome = ShailahOutcome.CONTINUE)
        sync()
        sameOnBoth(Res.string.notify_permitted_shabbos)
    }

    @Test
    fun hisScreensReadTheSameAsHersButForWhatIsNotHis() {
        pair()
        // The same phone, with the same reminders of its own.
        herModel.platform = hisPhone
        herModel.setup.sawWhatsNew()
        herModel.settings.setNotificationPrefs(hisModel.settings.notificationPrefs())
        val sighting = hers.entries.active().first { it.type == EntryType.SIGHTING }
        val pages: Map<String, AppModel.() -> Unit> =
            mapOf(
                "today" to { },
                "week" to { pages.openBedikahWeek() },
                "shailos" to { pages.openShailahList() },
                "day" to { pages.showDay(NOT_RECORDED) },
                "entry" to { entry.openEntry(sighting.id) },
                "zmanim" to { pages.selectTab(Tab.Zmanim) },
                "settings" to { pages.selectTab(Tab.Settings) },
                "rule" to { pages.open(Card.Rule("vestos.kavua-activation")) },
            )
        val notHis = listOf(CardKind.BACKUP, CardKind.EXPORT, CardKind.DELETED)
        // Sharing is told from each side (SharingScreenshotTest), and no row leads from it to pairing on his phone.
        val sharing = setOf(CardKind.SHARING, CardKind.SHARE_AGREE, CardKind.SHARE_CODE)
        val cards = CardKind.entries - CardKind.ENTRY_PLACE - notHis - sharing
        val (backup, export, deleted) = notHis.map { string(it.title) }
        // What only hers reads, by page. The backup's row says when it last ran.
        val onlyHers =
            mapOf(
                "today" to listOf("${string(ZmanimRes.string.change_location)} · ${brooklyn.label}"),
                "settings" to listOf(backup, string(DesignRes.string.value_off), export, deleted),
                CardKind.NOTIFICATIONS.name to
                    listOf(string(ReminderKind.HEFSEK.title), string(Res.string.notif_onah_note)),
                CardKind.BEDIKOS.name to listOf(string(ReminderKind.BEDIKAH.title)),
                CardKind.HOW_TO.name to listOf(string(HowTo.NEW_PHONE.title)),
            )
        (pages + cards.associate { card -> card.name to { this.pages.open(card) } }).forEach { (name, open) ->
            val (hersReads, hisReads) =
                listOf(herModel, hisModel).map { model ->
                    textsOn(model) { this.pages.selectTab(Tab.Today).also { open() } }
                }
            assertEquals(onlyHers[name].orEmpty(), hersReads.without(hisReads), name)
            assertEquals(emptyList(), hisReads.without(hersReads), name)
        }
    }

    /** These but for one of each in [others]. */
    private fun List<String>.without(others: List<String>) =
        toMutableList().also { left -> others.forEach { left -= it } }

    /** A tap on the line with [words], and then on each of [then], opens the one window, and OK leaves all as it was. */
    private fun AppScene.assertRefused(
        words: String,
        vararg then: String,
    ) {
        val before = texts()
        tap(before.first { words in it })
        then.forEach(::tap)
        assertTrue(texts().containsAll(REFUSED), "after a tap on $words: ${texts()}")
        tap(string(DesignRes.string.ok))
        assertFalse(texts().any { it in REFUSED })
        assertEquals(before, texts(), "after OK on $words")
    }

    @Test
    fun aTapThatWouldWriteOpensTheOneWindow() {
        hers.entries.delete(herShailah.id)
        hers.settings.saveHalachic(Presets.of(PresetId.CHASSIDISH))
        pair()
        val add = { action: Action -> string(typeNameResource(action.type)) }
        drawnStill(hisModel) {
            assertRefused(add(checkNotNull(hisModel.calendar.today()).view.action))
            assertRefused(string(Res.string.slot_morning))
            assertRefused(ASKED, string(Res.string.missing_bedikah_checked))
            hisModel.pages.openBedikahWeek()
            render()
            assertRefused(string(Res.string.type_shailah))
            hisModel.pages.back()
            hisModel.pages.showDay(NOT_RECORDED)
            render()
            assertRefused(add(checkNotNull(hisModel.calendar.day(NOT_RECORDED)).action))
            // Custom's page does not open behind the window, as the preset is not Custom.
            hisModel.pages.open(CardKind.MINHAG)
            render()
            assertRefused(string(Res.string.preset_custom))
        }
        assertHersIsShown()
    }

    @Test
    fun nothingButATapOpensTheWindow() {
        val old = mapOf("slot" to "1", "day" to "$NOT_RECORDED")
        pair()
        hisModel.entry.openEntry(herShailah.id)
        hisModel.turnOn(ReminderKind.ONAH)
        val events: Map<String, suspend AppModel.() -> Unit> =
            mapOf(
                "Done on an old reminder" to { checkOffReminder(old) },
                "a file" to { records.importFile(anotherPhonesFile, PASSPHRASE) },
                "leaving with an entry open" to { leaveApp() },
                "coming back" to { returnToApp() },
                "the phone's place" to { locations.foundPlace(jerusalem) },
                "a city for his zmanim" to { locations.chooseDefaultPlace(london) },
                "his own settings" to {
                    settings.setAutoSaveSeconds(5)
                    settings.changeCalendarView { it.copy(hebrew = true) }
                },
                "a later file of hers" to { couple.sheAdds().also { sync() } },
            )
        events.forEach { (name, event) ->
            runBlocking { hisModel.event() }
            assertFalse(hisModel.refused, name)
        }
        assertFalse(appAgain().refused)
        assertTrue(textsOn(hisModel).none { it in REFUSED })
    }

    @Test
    fun theWindowGoesWithHerCalendar() {
        pair()
        hisModel.bedikos.checkOff(BedikahSlot.OfDay(1))
        assertTrue(hisModel.refused)
        runBlocking { hisModel.shares.stop() }
        assertFalse(hisModel.refused)
        hisModel.pastFirstRun().press()
        assertNotNull(hisModel.entry.draft)
        assertFalse(hisModel.refused)
    }

    @Test
    fun anEntryOfHersOpensAndIsNotChanged() {
        val sighting = hers.entries.active().last { it.type == EntryType.SIGHTING }
        hers.entries.edit(sighting.id, place = miami, note = "her own words")
        pair()
        drawnStill(hisModel.apply { pages.showDay(LocalDate.parse(SIGHTED)) }) {
            tap(string(Res.string.type_sighting))
            assertTrue(texts().any { "her own words" in it } && texts().any { "Miami" in it }, "${texts()}")
            assertFalse(checkNotNull(hisModel.entry.draft).autoSave.running)
            assertRefused(string(Res.string.entry_delete), string(Res.string.entry_delete))
            tap(string(Res.string.entry_save))
            assertTrue(texts().containsAll(REFUSED))
            tap(string(DesignRes.string.ok))
        }
        assertNull(hisModel.entry.draft)
        // Nothing is left that leaving the app would try to save.
        hisModel.leaveApp()
        assertFalse(hisModel.refused)
        assertHersIsShown()
    }

    @Test
    fun anEntryLeftOpenIsDroppedWhenHerCalendarArrives() {
        hisModel.press()
        hisModel.pages.open(CardKind.AUTO_SAVE)
        pair()
        assertNull(hisModel.entry.draft)
        assertEquals(listOf<Page>(Page.Home(Tab.Today)), hisModel.pages.stack)
        // What was still counting down for it ends too.
        hisModel.entry.tick(1.hours)
        hisModel.leaveApp()
        assertHersIsShown()
    }

    @Test
    fun aSaveLeftToConfirmIsNotAskedAboutAfterHersCame() {
        val edit = string(Res.string.saved_edit)
        drawnStill(hisModel.apply { bedikos.checkOff(BedikahSlot.OfDay(1)) }) {
            assertTrue(edit in texts())
            pair()
            render()
            assertFalse(edit in texts())
        }
        assertHersIsShown()
    }

    @Test
    fun doneOnAnOldReminderDoesNothing() =
        runBlocking {
            his.add(separation())
            his.settings.saveBedikahPlan(EVERY_BEDIKAH)
            hisModel.settings.setNotificationPrefs(everyReminderOn)
            val old = scheduledReminders(hisModel, false, ReminderSpan.ANDROID).firstNotNullOf { it.done }
            couple.pair(hisModel.shares)
            hisModel.checkOffReminder(old)
            assertHersIsShown()
        }

    private fun AppModel.turnOn(kind: ReminderKind) =
        settings.setNotificationPrefs(settings.notificationPrefs().turned(kind, true))

    @Test
    fun hisRemindersStartOffAndHersNeverCome() =
        runBlocking {
            // His own were on, for his own calendar.
            hisModel.settings.setNotificationPrefs(NotificationPrefs())
            couple.pair(hisModel.shares)
            hisModel.locations.chooseDefaultPlace(london)
            assertTrue(hisModel.settings.notificationPrefs().allOff)
            assertEquals(emptyList(), scheduledReminders(hisModel, false, ReminderSpan.IPHONE))
            hisPhone.notificationsAllowed = false
            HIS_REMINDERS.forEach { hisModel.turnOn(it) }
            assertEquals(1, hisPhone.asked, "asked for with the first")
            // Before her mikvah, with the shailah answered, and after it.
            hers.entries.edit(herShailah.id, outcome = ShailahOutcome.CONTINUE)
            sync()
            val before = scheduledReminders(hisModel, false, ReminderSpan.IPHONE)
            hers.add(History().apply { mikvah("2027-01-07T20:00") })
            clock.time = Instant.parse("2027-01-08T15:00:00Z")
            sync()
            val scheduled = before + scheduledReminders(hisModel, false, ReminderSpan.IPHONE)
            assertEquals(HIS_REMINDERS, scheduled.map { it.reminder.kind }.toSet())
            assertTrue(scheduled.all { it.done == null })
            // A time in one names the city it is for, hers and not his, and never on a locked phone.
            assertTrue(scheduled.any { "Brooklyn" in it.text.text })
            assertTrue(scheduled.none { "London" in it.text.text || "Brooklyn" in it.text.public })
            assertTrue(hisModel.reminders.backups(BackupReminders.entries.toSet()).isNotEmpty())
        }

    @Test
    fun aMikvahSheEnteredAheadDoesNotMoveHisPhoneBackToTheCityShePressedItIn() {
        // Entered in Brooklyn at 2 PM for its nightfall, before she went to Miami, where she recorded a bedikah at 5 PM.
        val night = LocalDate(2027, 1, 7)
        clock.time = night.at(14)
        hers.entries.add(EntryType.MIKVAH, nightfall(night), brooklyn)
        clock.advance(3.hours)
        hers.entries.add(EntryType.BEDIKAH, clock.now(), miami)
        pair()
        assertEquals(miami, hisModel.calendar.place())
        clock.time = nightfall(night) + 10.minutes
        assertEquals(miami, hisModel.calendar.place(), "after nightfall in Brooklyn")
    }

    @Test
    fun aMikvahSheEntersAheadTellsHisPhoneHerCityAtOnce() {
        // Her last entry before it was in Brooklyn; she enters it in Miami at 2 PM, or moves it there from Brooklyn.
        val night = LocalDate(2027, 1, 7)
        clock.time = night.at(9)
        val mikvah = hers.entries.add(EntryType.MIKVAH, nightfall(night), brooklyn)
        clock.advance(1.hours)
        hers.entries.add(EntryType.BEDIKAH, clock.now(), brooklyn)
        pair()
        assertEquals(brooklyn, hisModel.calendar.place())
        clock.advance(4.hours)
        hers.entries.edit(mikvah.id, at = nightfall(night, miami), place = miami)
        sync()
        assertEquals(miami, hisModel.calendar.place())
        clock.time = nightfall(night) + 10.minutes
        assertEquals(miami, hisModel.calendar.place(), "after nightfall in Brooklyn")
    }

    @Test
    fun noReminderFallsOnShabbosInHerCity() {
        pair()
        HIS_REMINDERS.forEach { hisModel.turnOn(it) }
        val zmanim = HalachicClock(hisModel.settings.halachic().time)
        var sent = 0
        repeat(CYCLES) { i ->
            val start = LocalDate(2027, 1, 24).plusDays(CYCLE * i)
            hers.add(
                History(jerusalem).apply {
                    sighting("${start}T10:00")
                    hefsek("${start.plusDays(4)}T13:00")
                    mikvah("${start.plusDays(11)}T21:30")
                },
            )
            clock.time = hers.entries
                .active()
                .last()
                .at + 1.hours
            sync()
            assertEquals(jerusalem, hisModel.calendar.place())
            hisModel.reminders.schedule(ReminderSpan.IPHONE).ahead.forEach { reminder ->
                val day = jerusalem.dateOf(reminder.at)
                val rest = zmanim.restWindows(day, day, jerusalem)
                assertTrue(rest.none { reminder.at >= it.start && reminder.at < it.end }, "$reminder")
                sent++
            }
        }
        assertTrue(sent > CYCLES, "$sent reminders")
    }

    @Test
    fun noWindowOpensOnHisPhone() {
        hisModel.bedikos.checkOff(BedikahSlot.OfDay(1))
        hisModel.press().also { hisModel.leaveApp() }
        hisModel.returnToApp()
        assertTrue(hisModel.saves.confirming.isNotEmpty())
        hisPhone.timeZone = jerusalem.timeZone
        hisModel.locations.checkTravel()
        assertNotNull(hisModel.locations.travel)
        pair()

        fun assertNoWindow() {
            assertEquals(emptyList(), hisModel.saves.confirming)
            assertNull(hisModel.locations.travel)
            assertNull(hisModel.offer())
        }
        assertNoWindow()
        assertNull(his.settings[PhoneValue.TO_CONFIRM], "not even kept")
        hisModel.locations.checkTravel()
        assertNoWindow()
        hisModel.locations.foundPlace(jerusalem)
        assertNoWindow()
        hisModel.locations.chooseDefaultPlace(london)
        assertNoWindow()
        assertNull(hisModel.setup.current)
    }

    @Test
    fun stillInHisCityIsKeptByWhereHisPhoneWasNotByHerCity() {
        hisPhone.timeZone = london.timeZone
        hisModel.locations.stayedInPlace()
        hers.add(History(jerusalem).apply { bedikah("2027-01-05T09:00") })
        pair()
        assertEquals(jerusalem, hisModel.calendar.place())
        assertEquals(brooklyn, hisModel.locations.place)
        // On Brooklyn's clock, so he has not left it, though it is another clock than hers.
        hisModel.locations.foundPlace(boston)
        assertEquals(london.tzId, his.settings.text(PlaceSetting.STAYED_IN_ZONE))
    }

    private fun reportOf(model: AppModel): String = runBlocking { model.records.report().text("What he wrote", "en") }

    @Test
    fun hisReportHoldsNothingOfHers() {
        hisModel.locations.chooseDefaultPlace(london)
        pair()
        val his = reportOf(hisModel)
        val ofHers =
            hers.entries.active().map { it.id } + hers.settings.storedRules().keys + couple.relay.files.keys +
                listOf(checkNotNull(brooklyn.label), "wording", SAMPLE_KAVUA, "rav.", "bedikos =")
        assertEquals(emptyList(), ofHers.filter { it in his }, his)
        assertTrue("London" in his, his)
        assertFalse("== Records" in his || "== Worked out" in his, his)
        val hersReport = reportOf(herModel)
        listOf(his, hersReport).forEach { report ->
            assertTrue("== Sharing\nStatus: " in report, report)
            assertEquals(
                emptyList(),
                couple.relay.files.keys
                    .filter { it in report },
            )
        }
        assertTrue("== Records" in hersReport)
    }

    @Test
    fun aLaterFileKeepsHisReminderChoices() {
        pair()
        hisModel.turnOn(ReminderKind.ONAH)
        hisModel.settings.changeCalendarView { it.copy(hebrew = true) }
        couple.sheAdds()
        sync()
        assertHersIsShown()
        assertTrue(hisModel.settings.notificationPrefs().on(ReminderKind.ONAH))
        assertTrue(hisModel.settings.calendarView.hebrew)
    }

    @Test
    fun noCopyIsOfferedOrMade() {
        assertTrue(hisModel.records.canExport())
        pair()
        assertFalse(hisModel.records.canExport())
        assertFalse(hisModel.offers(CardKind.BACKUP) || hisModel.offers(CardKind.EXPORT))
        assertEquals(
            ImportResult.NOT_A_FILE,
            runBlocking { hisModel.records.importFile(anotherPhonesFile, PASSPHRASE) },
        )
        assertHersIsShown()
    }

    @Test
    fun onlyHerPhoneAsksAboutAShailahFromBeforeTheUpdate() {
        pair()
        listOf(hers, his).forEach { it.settings.putTime(PhoneValue.OLD_SHAILAHS, clock.now() + 1.minutes) }
        val held = StatusLine.ShailahPending(herShailah.id, herShailah.date)
        assertEquals(herShailah.id, herModel.shailahs.old(held)?.id)
        assertNull(hisModel.shailahs.old(held))
    }

    @Test
    fun aSpotFromBeforeHerHefsekIsOpenOnNeitherPhone() {
        hers.add(History().apply { spotting("2026-12-30T10:00") })
        pair()
        listOf(herModel, hisModel).forEach { model ->
            assertEquals(listOf(herShailah.id), model.shailahs.openShailahs().map { it.id })
        }
    }

    @Test
    fun onlyHerPhoneKeepsTheDaysThatAnUpdateIsComparedBy() {
        pair()
        listOf(herModel, hisModel).forEach { it.leaveApp() }
        assertNotNull(hers.settings[PhoneValue.ENTRY_DAYS])
        assertNull(his.settings[PhoneValue.ENTRY_DAYS])
    }

    @Test
    fun afterStoppingThePhoneIsLikeNew() {
        hisModel.setFlag(Flag.APP_LOCK, true)
        hisModel.locations.chooseDefaultPlace(london)
        pair()
        hisModel.turnOn(ReminderKind.ONAH)
        hisModel.pages.selectTab(Tab.Settings)
        runBlocking { hisModel.shares.stop() }
        assertTrue(hisModel.canEdit)
        // Nothing of hers is left, only what a new phone starts on.
        assertEquals(listOf(SettingsCodec.PRESET), his.changeLog.current().map { it.rowId })
        assertEquals(Presets.of(PresetId.NEW_PHONE), hisModel.settings.halachic())
        assertEquals(SetupStep.WELCOME, hisModel.setup.current)
        assertEquals(SetupStep.WELCOME, appAgain().setup.current)
        assertEquals(NotificationPrefs(), hisModel.settings.notificationPrefs())
        assertEquals(listOf<Page>(Page.Home(Tab.Today)), hisModel.pages.stack)
        assertTrue(hisModel.flag(Flag.APP_LOCK))
        assertEquals(london, hisModel.calendar.place())
        hisModel.pastFirstRun()
        assertEquals(Offer.PAST_PERIODS, hisModel.offer())
    }

    @Test
    fun theTourOnHisPhoneLeavesRecordingOutAndNeverOpensByItself() {
        hisPhone.memoryDriver = tourDriver
        // As one set up before there was a tour, which his own calendar would now be shown.
        his.settings.put(PhoneValue.ASKED, JsonPrimitive(SetupStep.TOUR.number - 1))
        hisModel.setup.sawWhatsNew()

        fun opensByItself() = appAgain().apply { setup.askNew() }.setup.current
        assertEquals(SetupStep.TOUR, opensByItself())
        pair()
        assertNull(opensByItself())
        drawingApp(hisModel) {
            hisModel.pages.open(CardKind.TOUR)
            render()
            (TourPage.entries - TourPage.RECORD).forEach { page ->
                assertTrue(string(page.title) in texts(), "$page: ${texts()}")
                val last = page == TourPage.entries.last()
                tap(string(if (last) Res.string.setup_done else DesignRes.string.setup_continue))
            }
            assertEquals(listOf<Page>(Page.Home(Tab.Today)), hisModel.pages.stack, "Done closes it")
        }
    }

    @Test
    fun onceHersGoesAPhoneAskedWhatWasNewIsAskedAllOfSetup() {
        hisPhone.memoryDriver = tourDriver
        his.settings.put(PhoneValue.ASKED, JsonPrimitive(SetupStep.TOUR.number - 1))
        hisModel.setup.sawWhatsNew()
        hisModel.setup.askNew()
        hisModel.setup.endSetup(SetupStep.TOUR)
        pair()
        assertNull(hisModel.setup.current)
        runBlocking { hisModel.shares.stop() }
        assertEquals(
            SetupStep.entries - setOf(SetupStep.LANGUAGE, SetupStep.ANOTHER_CITY, SetupStep.CODE),
            generateSequence(hisModel.setup.current) { hisModel.run { nextStep().let { setup.current } } }.toList(),
        )
    }

    /** The app started afresh on his phone. */
    private fun appAgain(platform: Platform = hisPhone) = appOn(couple.hisPhone, clock, platform, setUp = false)

    @Test
    fun aFalseFileNeitherTakesTheLockOffNorStopsTheAppFromOpening() {
        val list = JsonArray(listOf(JsonPrimitive(true)))
        for (key in PHONE_KEYS) {
            RecordsFile.apply(his, fileThatSets(key, list))
        }
        assertFalse(appAgain().locked, "it was never on")
        hisModel.setFlag(Flag.APP_LOCK, true)
        listOf(JsonPrimitive(false), list).forEach { RecordsFile.apply(his, fileThatSets(Flag.APP_LOCK.key, it)) }
        assertTrue(appAgain().locked)
    }

    @Test
    fun whatHisPhoneKeptAboutACalendarGoesWithEachChangeOfIt() {
        val ofTheCalendar = listOf(PhoneValue.TO_CONFIRM, PhoneValue.ENTRY_DAYS)

        fun keepAll() {
            ofTheCalendar.forEach { his.settings.put(it, JsonPrimitive("any")) }
            hisModel.setFlag(Flag.PAST_PERIODS_OFFER, true)
            hisModel.pages.showDay(NOT_RECORDED)
        }

        fun assertAllGone(moment: String) {
            ofTheCalendar.forEach { assertNull(his.settings[it], "$it $moment") }
            assertFalse(hisModel.flag(Flag.PAST_PERIODS_OFFER), moment)
            assertNull(hisModel.pages.calendarDay, moment)
        }
        keepAll()
        pair()
        assertAllGone("as hers came")
        keepAll()
        runBlocking { hisModel.shares.stop() }
        assertAllGone("as hers went")
    }

    @Test
    fun hiddenDetailsStayHiddenAndTheRemindersStartOver() {
        val hidden = NotificationPrefs(discreet = true, discreetText = "Water the plants")
        hisModel.settings.setNotificationPrefs(hidden.withLead(ReminderKind.MIKVAH, 5.hours))
        pair()
        assertEquals(hidden.copy(off = ReminderKind.entries.toSet()), hisModel.settings.notificationPrefs())
        hisModel.turnOn(ReminderKind.ONAH)
        runBlocking { hisModel.shares.stop() }
        assertEquals(hidden, hisModel.settings.notificationPrefs())
    }

    @Test
    fun aPhoneThatAlreadyLetsRemindersComeIsNotAskedAgain() {
        pair()
        hisPhone.notificationsAllowed = true
        hisModel.turnOn(ReminderKind.ONAH)
        assertEquals(0, hisPhone.asked)
    }

    @Test
    fun whatsNewWaitsForTheNextUpdateOnlyOnAPhoneThatIsNew() {
        val updated =
            object : ReminderPhone() {
                override val appVersion = "9.9.9"
            }
        val model = appOn(couple.anotherPhone(), clock, updated, setUp = false)
        runBlocking { couple.pair(model.shares) }
        assertNull(model.setup.whatsNew())
        // One that was in use before sees what its update brought.
        val inUse = appAgain(updated)
        runBlocking { couple.pair(inUse.shares) }
        assertNotNull(inUse.setup.whatsNew())
    }

    @Test
    fun theCityOfAnEntryOfHersIsNeverTakenForHisOwn() {
        val forNow = hers.entries.add(EntryType.BEDIKAH, clock.now(), miami)
        pair()
        his.keepWaiting(forNow)
        val own = hisModel.locations.location
        hisModel.saves.correctPlace(london)
        assertEquals(own, hisModel.locations.location)
    }

    @Test
    fun hisZmanimAreForHisOwnCity() {
        hers.entries.add(EntryType.BEDIKAH, clock.now(), miami)
        pair()
        hisModel.locations.chooseDefaultPlace(london)
        val read = textsOn(hisModel) { pages.selectTab(Tab.Zmanim) }
        assertTrue(read.any { "London" in it } && read.none { "Miami" in it }, "$read")
        // The card of a time shows it for tonight, there too.
        val nightfall: AppModel.() -> Unit = { pages.open(Card.Zman(CalendarTime.NIGHTFALL.key)) }
        val here = textsOn(hisModel, nightfall)
        hisModel.locations.chooseDefaultPlace(miami)
        assertTrue(here != textsOn(hisModel, nightfall), "$here")
    }

    @Test
    fun hersAlreadyOnCustomOpensNoPageBehindTheWindow() {
        hers.settings.saveHalachic(Presets.custom(PresetId.CHASSIDISH))
        pair()
        drawnStill(hisModel.apply { pages.open(CardKind.MINHAG) }) {
            assertRefused(string(Res.string.preset_custom))
        }
    }

    @Test
    fun whatIsOpenStaysWhenHerCalendarCannotBeSaved() =
        runBlocking {
            val shares = hisModel.shares
            val code = shares.newCode()
            couple.herSharing.share(code.text)
            hisModel.pages.showDay(NOT_RECORDED)
            val needed =
                (0..100).first { room ->
                    couple.hisPhone.room = room
                    val shown = shares.lookForCalendar(code) == ShowResult.SHOWN
                    if (!shown) assertEquals(NOT_RECORDED, hisModel.pages.calendarDay, "room for $room")
                    shown
                }
            assertTrue(needed > 1)
            assertNull(hisModel.pages.calendarDay)
        }

    @Test
    fun whereHeIsIsAskedOnlyForHisZmanim() {
        val asks = string(CardKind.WHERE.title)
        val tabs = Tab.entries.map { string(it.label) }
        // The phone found his city, and then he turned location off.
        hisPhone.locationAllowed = true
        hisModel.locations.foundPlace(london)
        pair()
        hisPhone.locationAllowed = false
        hisModel.returnToApp()
        (Tab.entries - Tab.Zmanim).forEach { tab ->
            val read = textsOn(hisModel) { pages.selectTab(tab) }
            assertFalse(asks in read, "$tab: $read")
        }
        drawnStill(hisModel.apply { pages.selectTab(Tab.Zmanim) }) {
            assertTrue(asks in texts() && texts().containsAll(tabs), "asked, with the tabs to leave by: ${texts()}")
            hisModel.locations.chooseDefaultPlace(jerusalem)
            render()
            assertFalse(asks in texts())
        }
        // With nothing of hers to go by and no city of his own, no screen can be worked out.
        val model = appOn(couple.anotherPhone(), clock, hisPhone, setUp = false)
        hers.entries.active().forEach { hers.entries.delete(it.id) }
        runBlocking { couple.pair(model.shares) }
        assertFalse(tabs.any { it in textsOn(model) })
    }

    @Test
    fun hisPhoneIsAskedNoQuestionOfSetupWhileItShowsHers() {
        // Her calendar comes in the middle of his first run, where his code is shown.
        val fresh = couple.anotherPhone()

        fun open() = appOn(fresh, clock, hisPhone, setUp = false)
        val model = open()
        assertEquals(SetupStep.WELCOME, model.setup.current)
        runBlocking { couple.pair(model.shares) }
        assertNull(model.setup.current)
        model.setup.askNew()
        assertNull(model.setup.current)
        assertNull(open().setup.current)
        assertFalse(model.flag(Flag.PAST_PERIODS_OFFER))
        // Nor, with a reminder on, whether they may come while the phone pauses the app.
        hisPhone.notificationsAllowed = true
        model.turnOn(ReminderKind.ONAH)
        model.setup.askNew()
        assertNull(model.setup.current)
        assertNull(open().setup.current)
    }

    @Test
    fun aPhoneThatDoesNotShareAsksNeitherKeyStoreNorServer() {
        // Any call to the key store would throw.
        couple.hisPhone.lock.busy = true
        val model = appAgain()
        assertFalse(model.shares.on || model.viewing)
        assertTrue(model.canEdit)
        model.press()
        model.leaveApp()
        assertFalse("== Sharing" in reportOf(model))
        assertEquals(emptyList(), couple.relay.calls)
        assertNull(AppModel(his, hisPhone, clock, phone = null).sharing)
    }

    private companion object {
        /** In Today's line about a day with no bedikah recorded. */
        const val ASKED = "did you check"

        /** What the window says when a tap is refused. */
        val REFUSED by lazy { listOf(string(Res.string.refused_title), string(Res.string.refused_text)) }

        /** Of [writers], what runs without a tap in the app, or shows its own answer. */
        val NOT_TAPS = setOf("checkOffReminder", "importFile")
        val HIS_REMINDERS = setOf(ReminderKind.ONAH, ReminderKind.MIKVAH, ReminderKind.REST_STATUS)
        const val PASSPHRASE = "correct horse"
        const val SIGHTED = "2026-12-27"

        /** Day 1 of the seven days, with no bedikah recorded. */
        val NOT_RECORDED = LocalDate(2027, 1, 1)
        const val CYCLE = 28
        const val CYCLES = 13

        /** A file with an entry that neither phone has, sealed once: that takes about a second. */
        val anotherPhonesFile: ByteArray by lazy {
            val store = freshStore(TestClock(Instant.parse("2027-01-05T17:00:00Z")))
            store.add(History(london).apply { sighting("2026-08-02T10:00") })
            runBlocking { AppModel(store, NoPlatform, phone = null).records.exportFile(PASSPHRASE) }
        }
    }
}
