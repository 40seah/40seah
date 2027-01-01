package app.fortyseah.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import app.fortyseah.calendar.ui.CalendarScreen
import app.fortyseah.calendar.ui.GRID_FONT_SCALE
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.HolidayLevel
import app.fortyseah.calendar.ui.res.calendar_hebrew
import app.fortyseah.calendar.ui.res.calendar_holidays
import app.fortyseah.calendar.ui.res.calendar_options
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.design.parts.pagePadding
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.setup_later_in_settings
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.isDescribedFrom
import app.fortyseah.screenkit.pixelsOf
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.read
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.shows
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whereDrawn
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.shell.WhatsNew
import app.fortyseah.shell.WhatsNewList
import app.fortyseah.shell.WhatsNewSheet
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.add
import app.fortyseah.testing.at
import app.fortyseah.testing.days147
import app.fortyseah.testing.findings
import app.fortyseah.testing.freshDriver
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.testing.tenthsFromShevat
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.calendar.TintKey
import app.fortyseah.ui.calendar.rememberTints
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.status
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_name
import app.fortyseah.ui.res.bedikah_week_day
import app.fortyseah.ui.res.setup_later
import app.fortyseah.ui.res.slot_morning
import app.fortyseah.ui.res.testing_notice_body
import app.fortyseah.ui.res.testing_notice_title
import app.fortyseah.ui.res.welcome_line
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.settings.ravQuestionTitle
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.ui.today.MissingBedikahDialog
import app.fortyseah.ui.today.NotificationList
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.res.location_recommended
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** Drawing the tabs also checks every text they use exists and every layout measures. */
@OptIn(ExperimentalComposeUiApi::class)
class TabsScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val clock = TestClock(now)
    private val platform = ReminderPhone(homeIcon = HomeIcon.RING)

    private fun model(at: Instant = now) = sampleModel(at)

    /** A large font size, as the phone's setting: settings are drawn at it, and no word on Welcome may break. */
    private val largeFont = 1.5f

    private val today = LocalDate(2026, 12, 11)

    /** The Calendar tab's month as the app draws it, with [model]'s tints. */
    @Composable
    private fun Calendar(
        model: AppModel,
        selected: LocalDate?,
        view: CalendarView,
        now: Instant = this.now,
    ) = CalendarScreen(
        brooklyn.dateOf(now),
        selected,
        0,
        { model.calendar.month(it, now) },
        {},
        view = view,
        legend = { TintKey() },
        behind = rememberTints(),
    )

    /** How far across this picture the ring in [square] stands, or null with none there. */
    private fun Bitmap.ringIn(square: Rect): Float? =
        pixelsOf(Palette.LIGHT.status.niddahText, within = square)
            .map { it.x }
            .toSet()
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toFloat()

    /**
     * The ring is on the days of the bedikos that were not clean and on no other, nearer its own day's number than the
     * next one's: over the wait's outline, beside today's circle and a picked day's, and under Pesach's line.
     */
    @Test
    fun aBedikahThatWasNotCleanHasARingInItsOwnSquare() {
        val now = Instant.parse("2027-04-23T17:00:00Z")
        val ringed = listOf(13, 17, 20, 22, 23).map { LocalDate(2027, 4, it) }
        val history =
            History().apply {
                sighting("2027-04-08T10:00")
                ringed.forEach { bloodOnBedikah("${it}T10:00") }
            }
        val model = sampleModel(now, history = history)
        val page = @Composable {
            Calendar(model, ringed[3], CalendarView(holidays = HolidayLevel.TIMES), now)
        }
        inEveryLanguage { suffix, rtl ->
            lightAndDark("calendar-ring-$suffix", rtl, read = { palette, image ->
                assertTrue(image.shows(palette.status.niddahText), "in $suffix")
            }, content = page)
            val names = read { ringed.map { shortDateText(it) } }
            for (window in listOf(TestWindow.PHONE, TestWindow.TINY, TestWindow.TABLET)) {
                val name = "calendar-ring-$suffix-${window.name.lowercase()}"
                drawnWhole(name, window, rtl, asPage = true, check = { scene ->
                    val (days, others) =
                        scene.whereDrawn(
                            { node -> names.any { isDescribedFrom(node, it) } },
                            { SemanticsProperties.Selected in it.config },
                        )
                    scene.render(0).usePixels { image ->
                        assertEquals(ringed.size, days.size, name)
                        days.forEach { day ->
                            val fromMiddle = (assertNotNull(image.ringIn(day), "a ring in $name") - day.center.x)
                            assertTrue(if (rtl) fromMiddle < 0 else fromMiddle > 0, "at its end in $name")
                            assertTrue(abs(fromMiddle) <= Sizes.Touch.value, "beside its own number in $name")
                        }
                        others.forEach { assertNull(image.ringIn(it), "no other has one in $name") }
                    }
                }, content = page)
            }
        }
    }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = model()
        val both = CalendarView(otherDates = true)
        themed("calendar-$suffix", rtl) { Calendar(model, null, CalendarView()) }
        themed("calendar-dates-$suffix", rtl) { Calendar(model, today, both) }
        themed("calendar-hebrew-$suffix", rtl, dark = true) { Calendar(model, null, both.copy(hebrew = true)) }
        // April 2027 has the whole of Pesach.
        lightAndDark("calendar-times-$suffix", rtl) {
            Calendar(model, LocalDate(2027, 4, 7), CalendarView(holidays = HolidayLevel.TIMES))
        }
        themed("calendar-large-text-$suffix", rtl, fontScale = LARGEST_FONT) { Calendar(model, null, both) }
        themed("settings-$suffix", rtl) { SettingsScreen(model, platform) }
        themed("settings-large-text-$suffix", rtl, fontScale = largeFont) { SettingsScreen(model, platform) }
        lightAndDark("settings-export-$suffix", rtl) { SettingCard(CardKind.EXPORT, model, platform) }
        lightAndDark("settings-shabbos-$suffix", rtl) { SettingCard(CardKind.SHABBOS, model, platform) }
        val keeps147 = sampleModel(now, days147())
        lightAndDark("settings-bedikos-$suffix", rtl) { SettingCard(CardKind.BEDIKOS, keeps147, platform) }
        val notified = sampleModel(now, days147()).apply { settings.setNotificationPrefs(everyReminderOn) }
        themed("settings-bedikos-asks-$suffix", rtl) {
            SettingCard(CardKind.BEDIKOS, notified, ReminderPhone(false))
        }
        themed("settings-bedikos-off-$suffix", rtl) { SettingCard(CardKind.BEDIKOS, model, platform) }
        lightAndDark("settings-auto-save-$suffix", rtl) { SettingCard(CardKind.AUTO_SAVE, model, platform) }
        val title = string(Res.string.testing_notice_title)
        assertTrue(title in model.textsOn(CardKind.MINHAG, platform), "notice on Minhag card")
        ravShots(suffix, rtl)
        missedBedikahShots(suffix, rtl)
        dayEntryShots(suffix, rtl)
        model.settings.choosePreset(PresetId.CUSTOM)
        themed("settings-rule-$suffix", rtl) {
            SettingCard(Card.Rule("separation.mikvah-night-after-rest-day"), model, platform)
        }
        themed("settings-zmanim-$suffix", rtl) { SettingCard(CardKind.ZMANIM, model, platform) }
        (CalendarTime.entries.map { it.key } + ZmanimTable.key(LuachZman.DAWN)).forEach { key ->
            lightAndDark(
                "settings-${key.replace('.', '-')}-$suffix",
                rtl,
            ) { SettingCard(Card.Zman(key), model, platform) }
        }
        themed("settings-past-periods-$suffix", rtl) { SettingCard(CardKind.PAST_PERIODS, model, platform) }
        model.settings.setNotificationPrefs(everyReminderOn)
        themed("settings-notifications-$suffix", rtl) { SettingCard(CardKind.NOTIFICATIONS, model, platform) }
        model.settings.choosePreset(PresetId.MORDECHAI_WILLIG)
        themed("settings-notifications-morning-$suffix", rtl) {
            SettingCard(CardKind.NOTIFICATIONS, model, platform)
        }
        // On a phone with a version, so About offers What's new.
        val versioned = VersionedPhone("0.1.2")
        lightAndDark("settings-about-$suffix", rtl) { SettingCard(CardKind.ABOUT, model, versioned) }
        lightAndDark("settings-report-$suffix", rtl) { SettingCard(CardKind.REPORT, model, versioned) }
        // Shabbos noon: its status was sent on Friday and stays on the card until havdalah.
        val fourth = tenthsFromShevat(4).last()
        val bedikahAlone =
            sampleModel(fourth.at(12), history = findings(tenthsFromShevat(3)))
                .apply { settings.choosePreset(PresetId.MORDECHAI_ELIYAHU) }
        mapOf(
            "notifications" to model(Instant.parse("2026-12-12T17:00:00Z")),
            "notifications-bedikah-alone" to bedikahAlone,
        ).forEach { (name, model) ->
            val onShabbos = runBlocking { recentNotifications(model, false) }
            assertTrue(onShabbos.earlier.isNotEmpty(), name)
            onSheet("$name-$suffix", rtl) { NotificationList(onShabbos) }
        }
        whatsNewShots(suffix, rtl)
        firstRunShots(suffix, rtl)
    }

    /** The questions her rav is asked each time: one raised by a sighting after sunset, then answered. */
    private fun ravShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val store = freshStore(clock).also { it.add(History(brooklyn).apply { sighting("2026-11-10T16:55") }) }
        val model = AppModel(store, platform, clock).also { it.locations.chooseDefaultPlace(brooklyn) }
        model.settings.choosePreset(PresetId.SHULCHAN_ARUCH)
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, RAV_EACH_TIME)
        assertTrue(RavQuestion.SIGHTING_AFTER_SUNSET in model.calendar.ravQuestions(now))
        lightAndDark("settings-rav-open-$suffix", rtl) { SettingCard(CardKind.RAV, model, platform) }
        val question = string(ravQuestionTitle(RavQuestion.SIGHTING_AFTER_SUNSET))
        // Its first row is the question raised, which opens the dialog for his answer.
        drawnWhole("settings-rav-answer-$suffix", TestWindow.PHONE, rtl, open = { it.tapText(question, 0) }) {
            SettingCard(CardKind.RAV, model, platform)
        }
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, "earlier-day")
        lightAndDark("settings-rav-answered-$suffix", rtl) { SettingCard(CardKind.RAV, model, platform) }
        drawnWhole("settings-rav-large-$suffix", TestWindow.TINY, rtl, LARGEST_FONT, asPage = true) {
            SettingCard(CardKind.RAV, model, platform)
        }
        drawnWhole("settings-rav-take-back-$suffix", TestWindow.PHONE, rtl, open = { it.tapText(question, 0) }) {
            SettingCard(CardKind.RAV, model, platform)
        }
    }

    /**
     * The question about a missed day 7, at its longest: by a minhag that counts a bedikah for a while after sunset, and
     * the seven days start again but for a bedikah of another day.
     */
    private fun missedBedikahShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val missing =
            MissingBedikah(
                7,
                asked = true,
                LocalDate(2027, 1, 14),
                startsAgain = true,
                byOtherDays = true,
                countedUntil = LocalDate(2027, 1, 14).at(17, 38),
            )
        val rules = Presets.of(PresetId.OVADIA_YOSEF).separation
        val dialog = @Composable { MissingBedikahDialog(missing, rules, brooklyn.timeZone) {} }
        val opened = { scene: ImageComposeScene -> scene.settle(0) }
        drawnWhole("missed-bedikah-large-$suffix", TestWindow.TINY, rtl, LARGEST_FONT, open = opened, content = dialog)
        lightAndDark("missed-bedikah-$suffix", rtl, frames = SETTLING_FRAMES, content = dialog)
    }

    /**
     * The cards of a hefsek's day and a mikvah's, which are listed with no time, and of today, permitted weeks before
     * the next onah, then every entry deleted.
     */
    private fun dayEntryShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val store = freshStore(clock).also { it.add(sampleCycle()) }
        val model = AppModel(store, platform, clock).pastFirstRun()
        val dates =
            mapOf(
                "hefsek" to LocalDate(2026, 12, 3),
                "mikvah" to LocalDate(2026, 12, 10),
                "permitted" to LocalDate(2026, 12, 11),
            )
        dates.forEach { (name, date) ->
            onSheet("day-card-$name-$suffix", rtl) {
                DayCardContent(checkNotNull(model.calendar.day(date)), {}, {}, {})
            }
        }
        store.entries.active().forEach { store.entries.delete(it.id) }
        lightAndDark("settings-deleted-$suffix", rtl) { SettingCard(CardKind.DELETED, model, platform) }
    }

    /** A sheet's content, light and dark, on the sheet's own background, as the app shows it. */
    private fun onSheet(
        name: String,
        rtl: Boolean,
        content: @Composable ColumnScope.() -> Unit,
    ) = lightAndDark(name, rtl) {
        Surface(color = color(LocalPalette.current.background)) { Column(Modifier.pagePadding(), content = content) }
    }

    /** What's new after skipping 0.1.1, then 0.1.2's alone, from the changelogs the build bundles. */
    private fun whatsNewShots(
        language: String,
        rtl: Boolean,
    ) {
        val notes = runBlocking { changelogs.notes(WhatsNew("0.1.2", "0.1.0"), language) }
        assertEquals(listOf("0.1.2", "0.1.1"), notes.map { it.version })
        val card = textsDrawn(SETTLING_FRAMES) { WhatsNewSheet(WhatsNew("0.1.2"), changelogs) {} }
        assertTrue(notes.first().items.first() in card, "the card reads the app's language's changelog")
        val link = changelogs.link(language)
        onSheet("whats-new-skipped-$language", rtl) { WhatsNewList(notes, link) }
        onSheet("whats-new-$language", rtl) { WhatsNewList(notes.take(1), link) }
    }

    /** Every setup page, on a phone that has not been set up. */
    private fun firstRunShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = AppModel(freshStore(clock), platform, clock)
        val welcome = @Composable { FirstRun(SetupStep.WELCOME, model, platform, now) }
        lightAndDark("setup-welcome-$suffix", rtl, content = welcome)
        val shown = textsDrawn(content = welcome)
        listOf(
            Res.string.app_name,
            Res.string.welcome_line,
            Res.string.welcome_start,
            Res.string.testing_notice_title,
            Res.string.testing_notice_body,
        ).forEach { assertTrue(string(it) in shown, "${string(it)} on Welcome") }
        assertEquals(APP_NAME, string(Res.string.app_name), "the name on Welcome is the one in file names")
        // Past Welcome, so the steps after it show their Back as they do on a phone.
        model.nextStep()
        themed("setup-language-$suffix", rtl) { FirstRun(SetupStep.LANGUAGE, model, platform, now) }
        lightAndDark("setup-minhag-$suffix", rtl) { FirstRun(SetupStep.MINHAG, model, platform, now) }
        lightAndDark("setup-minhag-group-$suffix", rtl) { FirstRun(SetupStep.MINHAG_GROUP, model, platform, now) }
        model.platform = asksForLocation
        val where = @Composable { FirstRun(SetupStep.WHERE, model, asksForLocation, now) }
        lightAndDark("setup-where-$suffix", rtl, content = where)
        themed("setup-where-keyboard-$suffix", rtl, window = TestWindow.TYPING, content = where)
        val asks = textsDrawn(content = where)
        assertEquals(1, asks.count { it.length > LONGEST_LABEL }, "one text on why it asks for location: $asks")
        assertTrue(string(ZmanimRes.string.location_recommended) in asks, "$asks")
        model.platform = allowsLocation
        val allowed = textsDrawn { FirstRun(SetupStep.WHERE, model, allowsLocation, now) }
        assertTrue(allowed.none { it.length > LONGEST_LABEL }, "no text on it once allowed: $allowed")
        model.platform = asksForLocation
        model.locations.chooseDefaultPlace(brooklyn)
        themed("setup-where-picked-$suffix", rtl, content = where)
        val lockedPhone = { palette: Palette, bitmap: Bitmap ->
            assertTrue(bitmap.shows(palette.picture), "the locked phone in $suffix")
        }
        lightAndDark("setup-reminders-$suffix", rtl, read = lockedPhone) {
            FirstRun(SetupStep.REMINDERS, model, ReminderPhone(hasNeverSleepingList = true), now)
        }
        lightAndDark("setup-reminders-asks-$suffix", rtl) {
            FirstRun(SetupStep.REMINDERS, model, ReminderPhone(false), now)
        }
        model.setFlag(Flag.NEVER_SLEEPING, true)
        lightAndDark("setup-reminders-done-$suffix", rtl) {
            val phone = ReminderPhone(pausesWhenUnused = false, hasNeverSleepingList = true)
            FirstRun(SetupStep.REMINDERS, model, phone, now)
        }
        // Location turned off after a trip: the last known location, then the places of her entries.
        val traveled =
            sampleModel(now).apply {
                platform = asksForLocation
                locations.foundPlace(jerusalem)
                returnToApp()
            }
        lightAndDark("where-$suffix", rtl) { SettingCard(CardKind.WHERE, traveled, asksForLocation) }
        // The same page for the Zmanim tab, with another city on show.
        traveled.locations.chooseDefaultPlace(brooklyn)
        traveled.showZmanimAt(jerusalem)
        lightAndDark("zmanim-city-$suffix", rtl) { SettingCard(CardKind.ZMANIM_CITY, traveled, asksForLocation) }
    }

    private val asksForLocation = LocationPhone()
    private val allowsLocation = LocationPhone(locationAllowed = true)

    /** What the last question of the first run says on [platform]. */
    private fun remindersPage(platform: Platform): List<String> =
        textsDrawn { FirstRun(SetupStep.REMINDERS, model(), platform, now) }

    @Test
    fun theRemindersPageEndsWithLaterUntilTheyAreAllowed() {
        val later = string(Res.string.setup_later)
        val proceed = string(DesignRes.string.setup_continue)
        val before = remindersPage(ReminderPhone(false))
        assertTrue(later in before && proceed !in before, "$before")
        val after = remindersPage(ReminderPhone())
        assertTrue(proceed in after && later !in after, "$after")
        assertTrue(string(DesignRes.string.setup_later_in_settings) in after, "$after")
    }

    /** The app's own four tabs, in every window, at the normal and the largest text, in every language: whole. */
    @Test
    fun theAppsTabsAreWholeInEveryWindow() {
        val frame = @Composable { TabFrame(Tab.entries, Tab.Today, {}) { Box(it) } }
        inEveryWindow("tabs", mapOf("frame" to frame)) { name, window, fontScale, rtl, page ->
            drawnWhole(name, window, rtl, fontScale, content = page)
        }
    }

    @Test
    fun setupIsWholeInEveryWindow() {
        val phone =
            ReminderPhone(
                hasNeverSleepingList = true,
                canChooseLanguage = true,
                memoryDriver = ::freshDriver,
                homeIcon = HomeIcon.LETTERS,
            )
        val nowhere = AppModel(freshStore(clock), asksForLocation, clock)
        val inBrooklyn = AppModel(freshStore(clock), phone, clock).apply { locations.chooseDefaultPlace(brooklyn) }
        val pages: Map<String, @Composable () -> Unit> =
            (SetupStep.entries - SetupStep.TOUR).associate { step ->
                step.name.lowercase() to
                    { FirstRun(step, inBrooklyn, phone, now) }
            }
        wholeInEveryWindow("setup", pages + ("nowhere" to { FirstRun(SetupStep.WHERE, nowhere, asksForLocation, now) }))
    }

    @Test
    fun theTestingNoticeDrawsNothingOnceARavHasReviewedThePresets() {
        assertEquals(emptyList(), textsDrawn { TestingNotice(reviewed = true) })
    }

    /** Tzeis and candle lighting, with their notes: − and + stay on the screen, and the value grows with the text. */
    @Test
    fun theCardsOfTheCalendarsTimesAreWholeInEveryWindow() {
        val model = model()
        val heights = mutableMapOf<String, Int>()
        wholeInEveryWindow(
            "calendar-time",
            CalendarTime.entries.associate { time ->
                time.name.lowercase() to { SettingCard(Card.Zman(time.key), model, platform) }
            },
        ) { name, _, _, scene ->
            // The one text that a screen reader says as it changes.
            heights[name] =
                scene
                    .placedNodes()
                    .single { SemanticsProperties.LiveRegion in it.config }
                    .size.height
        }
        for (time in listOf("nightfall", "candle_lighting")) {
            val (usual, largest) = listOf("x1", "x2").map { heights.getValue("calendar-time-$time-tablet-$it-en") }
            assertTrue(largest > usual, "$time: $usual, then $largest")
        }
    }

    /** At its foot only where there is room, but whole wherever it is. */
    @Test
    fun inEveryWindowTheKeyOfTheTintsIsWhole() =
        wholeInEveryWindow("tint-key", mapOf("key" to { CapFontScale(GRID_FONT_SCALE) { TintKey() } }))

    @Test
    fun theKeyNamesEveryTintInPlainWords() {
        val names = textsDrawn { TintKey() }
        assertEquals(Tint.entries.size, names.size, "$names")
        assertTrue(names.none { "](" in it }, "$names")
    }

    /** From a tap to what is kept and drawn: on the pull-down's icons, and on the Calendar card of Settings. */
    @Test
    fun aTapOnTheCalendarsOptionsRedrawsIt() =
        inLanguage("en") { _, _ ->
            val model = model()
            val hebrew = string(CalendarRes.string.calendar_hebrew)
            // The pull-down's hint stands still, as in `LocationTest.pickingZmanimCity`.
            drawingApp(model) {
                fun timesNamed() = icons().count { "Candle lighting" in it }
                model.pages.selectTab(Tab.Calendar)
                render()
                assertEquals(0, timesNamed(), "pictures only, to begin with")
                assertTrue(string(Tint.NIDDAH.keyName) in texts(), "the key of the tints: ${texts()}")
                val (candles, shown) = CalendarRes.string.calendar_holidays to HolidayLevel.PICTURES.stateName
                tapInPullDown(string(CalendarRes.string.calendar_options), "${string(candles)}, ${string(shown)}")
                assertTrue(timesNamed() > 0, "${icons()}")
                model.pages.selectTab(Tab.Settings)
                model.pages.open(CardKind.CALENDAR)
                render()
                tap(hebrew)
                assertEquals(CalendarView(hebrew = true, holidays = HolidayLevel.TIMES), model.settings.calendarView)
            }
        }

    @Test
    fun theDayCardNamesItsHoliday() =
        inLanguage("en") { _, _ ->
            val day = assertNotNull(model().calendar.day(LocalDate(2027, 4, 22)))
            assertTrue("Pesach" in textsDrawn { DayCardContent(day, {}, {}, {}) })
        }

    /** Synthetic: 12:30 AM on Wednesday Dec 9, day 6, its bedikos still ahead and Tuesday's not checked off. */
    private val atNight = Instant.parse("2026-12-09T05:30:00Z")

    private fun modelAtNight(at: Instant = atNight) = sampleModel(at, EVERY_BEDIKAH, history = sampleSeparation())

    @Test
    fun atNightInTheSevenDaysTheBedikosSayWhichDayTheyAreOf() {
        val model = modelAtNight()
        // From sunset, when the count line is of Wednesday already, and the week page still calls Tuesday Today.
        val today = assertNotNull(modelAtNight(LocalDate(2026, 12, 8).at(21)).calendar.today())
        val ahead = assertNotNull(model.calendar.day(LocalDate(2026, 12, 9), atNight))
        inEveryLanguage { suffix, rtl ->
            val todayPage = @Composable { TodayShot(today) }
            val week = @Composable { BedikahWeekScreen(model.bedikos.bedikahDays(atNight), { _, _ -> }, {}, {}) }
            lightAndDark("today-after-sunset-$suffix", rtl, content = todayPage)
            lightAndDark("week-at-night-$suffix", rtl, content = week)
            onSheet("day-card-at-night-$suffix", rtl) { DayCardContent(ahead, {}, {}, {}) }
            val day = string(Res.string.bedikah_week_day, "5", read { shortDateText(LocalDate(2026, 12, 8)) })
            for (page in listOf(todayPage, week)) assertTrue(day in textsDrawn(content = page), "$day in $suffix")
        }
    }

    @Test
    fun aBedikahCannotBeTappedBeforeItMayBegin() {
        val model = modelAtNight()
        val morning = string(Res.string.slot_morning)

        fun taps(day: Int): Int {
            var ticked = 0
            val state = assertNotNull(model.calendar.day(LocalDate(2026, 12, day), atNight))
            whileComposed(content = { DayCardContent(state, {}, {}, {}, { ticked++ }) }) {
                it.tapText(morning, it.settle(0))
            }
            return ticked
        }
        assertEquals(listOf(1, 0), listOf(8, 9).map(::taps))
    }

    @Test
    fun englishScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewScreens() = inLanguage("he", ::shots)

    @Test
    fun yiddishScreens() = inLanguage("yi", ::shots)

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun todayMovesOnWhileTheAppStaysOpen() {
        val clock = TestClock(Instant.parse("2026-12-09T17:00:00Z"))
        val model = AppModel(freshStore(clock), NoPlatform, clock).pastFirstRun()
        val waits = UnconfinedTestDispatcher()
        drawingApp(model, waits = waits) {
            render()
            assertTrue(texts().any { it.startsWith("Wednesday") }, "${texts()}")
            clock.advance(1.days)
            waits.advance(1.minutes)
            render()
            assertTrue(texts().any { it.startsWith("Thursday") }, "${texts()}")
        }
    }

    private companion object {
        /** The longest a title, a button or a row's label is, in letters: a longer text explains. */
        const val LONGEST_LABEL = 40
    }
}
