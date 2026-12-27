package app.fortyseah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties.Selected
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.design.parts.pagePadding
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.parshaText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.screenkit.FONT_SCALES
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.heard
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.nodeShowing
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.pageRoom
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.scrollsUpAndDown
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whereDrawn
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.add
import app.fortyseah.testing.days147
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.calendar.CalendarScreen
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.model.HolidayLevel
import app.fortyseah.ui.model.MonthGrid
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.WhatsNew
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_name
import app.fortyseah.ui.res.calendar_holidays
import app.fortyseah.ui.res.calendar_no_room
import app.fortyseah.ui.res.calendar_options
import app.fortyseah.ui.res.notif_allow
import app.fortyseah.ui.res.notif_keep
import app.fortyseah.ui.res.notif_never_sleeping
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_later
import app.fortyseah.ui.res.setup_later_in_settings
import app.fortyseah.ui.res.testing_notice_body
import app.fortyseah.ui.res.testing_notice_title
import app.fortyseah.ui.res.welcome_line
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.today.NotificationList
import app.fortyseah.ui.today.WhatsNewList
import app.fortyseah.ui.today.WhatsNewSheet
import app.fortyseah.ui.today.notesOf
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.KosherZmanim
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.res.location_recommended
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** Drawing the tabs also checks every text they use exists and every layout measures. */
@OptIn(ExperimentalComposeUiApi::class)
class TabsScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val clock = TestClock(now)
    private val platform = NoPlatform

    private fun model(at: Instant = now) = sampleModel(at)

    /** A large font size, as the phone's setting: settings are drawn at it, and no word on Welcome may break. */
    private val largeFont = 1.5f

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = model()
        val today = LocalDate(2026, 12, 11)
        val civil = { offset: Int -> model.month(offset, hebrew = false, now) }
        themed("calendar-$suffix", rtl) {
            CalendarScreen(today, null, 0, civil, {})
        }
        themed("calendar-dates-$suffix", rtl) {
            CalendarScreen(today, today, 0, civil, {}, otherDates = true)
        }
        themed("calendar-hebrew-$suffix", rtl, dark = true) {
            CalendarScreen(
                today,
                null,
                0,
                { model.month(it, hebrew = true, now) },
                {},
                hebrew = true,
                otherDates = true,
            )
        }
        // April 2027 has the whole of Pesach.
        lightAndDark("calendar-times-$suffix", rtl) {
            CalendarScreen(today, LocalDate(2027, 4, 7), 0, civil, {}, holidays = HolidayLevel.TIMES)
        }
        themed("calendar-large-text-$suffix", rtl, fontScale = LARGEST_FONT) {
            CalendarScreen(today, null, 0, civil, {}, otherDates = true)
        }
        themed("settings-$suffix", rtl) { SettingsScreen(model, platform) }
        themed("settings-large-text-$suffix", rtl, fontScale = largeFont) { SettingsScreen(model, platform) }
        themed("settings-minhag-$suffix", rtl) { SettingCard(Card(CardKind.MINHAG), model, platform) }
        lightAndDark("settings-export-$suffix", rtl) { SettingCard(Card(CardKind.EXPORT), model, platform) }
        val keeps147 = sampleModel(now, days147())
        lightAndDark("settings-bedikos-$suffix", rtl) { SettingCard(Card(CardKind.BEDIKOS), keeps147, platform) }
        themed("settings-bedikos-off-$suffix", rtl) { SettingCard(Card(CardKind.BEDIKOS), model, platform) }
        themed("settings-minhag-dark-$suffix", rtl, dark = true) { SettingCard(Card(CardKind.MINHAG), model, platform) }
        val title = string(Res.string.testing_notice_title)
        assertTrue(title in textsDrawn { SettingCard(Card(CardKind.MINHAG), model, platform) }, "notice on Minhag card")
        ravShots(suffix, rtl)
        model.choosePreset(PresetId.CUSTOM)
        model.open(Card(CardKind.CUSTOM))
        themed("settings-custom-$suffix", rtl) { SettingCard(Card(CardKind.CUSTOM), model, platform) }
        themed("settings-rule-$suffix", rtl) {
            SettingCard(Card(CardKind.RULE, "separation.mikvah-night-after-rest-day"), model, platform)
        }
        themed("settings-zmanim-$suffix", rtl) { SettingCard(Card(CardKind.ZMANIM), model, platform) }
        listOf(CalendarTime.NIGHTFALL.key, ZmanimTable.key(LuachZman.DAWN)).forEach { key ->
            themed(
                "settings-${key.replace('.', '-')}-$suffix",
                rtl,
            ) { SettingCard(Card(CardKind.ZMAN, key), model, platform) }
        }
        themed("settings-source-$suffix", rtl) {
            SettingCard(Card(CardKind.SOURCE, source = Source.MISSING_30TH), model, platform)
        }
        themed("settings-past-periods-$suffix", rtl) { SettingCard(Card(CardKind.PAST_PERIODS), model, platform) }
        model.setNotificationPrefs(everyReminderOn)
        themed("settings-notifications-$suffix", rtl) { SettingCard(Card(CardKind.NOTIFICATIONS), model, platform) }
        // On a phone with a version, so About offers What's new.
        val versioned = VersionedPhone("0.1.2")
        themed("settings-about-$suffix", rtl) { SettingCard(Card(CardKind.ABOUT), model, versioned) }
        lightAndDark("settings-report-$suffix", rtl) { SettingCard(Card(CardKind.REPORT), model, versioned) }
        // Shabbos noon: its status was sent on Friday and stays on the card until havdalah.
        val onShabbos = runBlocking { recentNotifications(model(Instant.parse("2026-12-12T17:00:00Z")), false) }
        assertTrue(onShabbos.earlier.isNotEmpty())
        onSheet("notifications-$suffix", rtl) { NotificationList(onShabbos) }
        whatsNewShots(suffix, rtl)
        firstRunShots(suffix, rtl)
    }

    /** The questions for her rav (ADR 0087): one open, from a night sighting's day 29, then one answered. */
    private fun ravShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val store = freshStore(clock).also { it.add(History(brooklyn).apply { sighting("2026-11-10T21:00") }) }
        val model = AppModel(store, platform, clock).also { it.locations.chooseDefaultPlace(brooklyn) }
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in model.ravQuestions(now))
        lightAndDark("settings-rav-open-$suffix", rtl) { SettingCard(Card(CardKind.RAV), model, platform) }
        model.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "never")
        lightAndDark("settings-rav-answered-$suffix", rtl) { SettingCard(Card(CardKind.RAV), model, platform) }
    }

    /** A sheet's content, light and dark, on the sheet's own background, as the app shows it. */
    private fun onSheet(
        name: String,
        rtl: Boolean,
        content: @Composable ColumnScope.() -> Unit,
    ) = lightAndDark(name, rtl) {
        Column(Modifier.background(color(LocalPalette.current.background)).pagePadding(), content = content)
    }

    /** What's new after skipping 0.1.1, then 0.1.2's alone, from the changelogs the build bundles (ADR 0073). */
    private fun whatsNewShots(
        language: String,
        rtl: Boolean,
    ) {
        val notes = runBlocking { notesOf(WhatsNew("0.1.2", "0.1.0"), language) }
        assertEquals(listOf("0.1.2", "0.1.1"), notes.map { it.version })
        val card =
            whileComposed(content = { WhatsNewSheet(WhatsNew("0.1.2")) {} }) {
                it.settle(0)
                it.texts()
            }
        assertTrue(notes.first().items.first() in card, "the card reads the app's language's changelog")
        onSheet("whats-new-skipped-$language", rtl) { WhatsNewList(notes, language) }
        onSheet("whats-new-$language", rtl) { WhatsNewList(notes.take(1), language) }
    }

    /** Every setup page, on a phone that has not been set up. */
    private fun firstRunShots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = AppModel(freshStore(clock), platform, clock)
        val welcome = @Composable { FirstRun(SetupStep.WELCOME, model, platform, now) }
        lightAndDark("setup-welcome-$suffix", rtl, content = welcome)
        val shown = textsDrawn(welcome)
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
        model.platform = asksForLocation
        val where = @Composable { FirstRun(SetupStep.WHERE, model, asksForLocation, now) }
        lightAndDark("setup-where-$suffix", rtl, content = where)
        themed("setup-where-keyboard-$suffix", rtl, window = TestWindow.TYPING, content = where)
        val asks = textsDrawn(where)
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
        // Location turned off after a trip: the last known location, then the places of her entries.
        val traveled =
            sampleModel(now).apply {
                platform = asksForLocation
                locations.foundPlace(jerusalem)
                returnToApp()
            }
        lightAndDark("where-$suffix", rtl) { SettingCard(Card(CardKind.WHERE), traveled, asksForLocation) }
        // The same page for the Zmanim tab, with another city on show.
        traveled.locations.chooseDefaultPlace(brooklyn)
        traveled.showZmanimAt(jerusalem)
        lightAndDark("zmanim-city-$suffix", rtl) { SettingCard(Card(CardKind.ZMANIM_CITY), traveled, asksForLocation) }
    }

    private val asksForLocation = LocationPhone()
    private val allowsLocation = LocationPhone(locationAllowed = true)

    /** What the last question of the first run says on [platform]. */
    private fun remindersPage(platform: Platform): List<String> =
        textsDrawn { FirstRun(SetupStep.REMINDERS, model(), platform, now) }

    @Test
    fun thePhonesOwnLinesComeOnceRemindersAreAllowed() {
        val allow = string(Res.string.notif_allow)
        val keep = string(Res.string.notif_keep)
        val never = string(Res.string.notif_never_sleeping)
        val before = remindersPage(ReminderPhone(false, hasNeverSleepingList = true))
        assertTrue(allow in before && keep !in before && never !in before, "$before")
        val samsung = remindersPage(ReminderPhone(hasNeverSleepingList = true))
        assertTrue(allow in samsung && keep in samsung && never in samsung, "$samsung")
        val other = remindersPage(ReminderPhone())
        assertTrue(keep in other && never !in other, "$other")
        // An iPhone, which never pauses the app, has nothing more to allow.
        val iPhone = remindersPage(allowsLocation)
        assertTrue(allow in iPhone && keep !in iPhone && never !in iPhone, "$iPhone")
    }

    @Test
    fun theRemindersPageEndsWithLaterUntilTheyAreAllowed() {
        val later = string(Res.string.setup_later)
        val proceed = string(Res.string.setup_continue)
        val before = remindersPage(ReminderPhone(false))
        assertTrue(later in before && proceed !in before, "$before")
        val after = remindersPage(ReminderPhone())
        assertTrue(proceed in after && later !in after, "$after")
        assertTrue(string(Res.string.setup_later_in_settings) in after, "$after")
    }

    @Test
    fun aLineIsTappedUntilItIsDone() {
        val keep = string(Res.string.notif_keep)
        var opened = 0

        fun lineOpens(pauses: Boolean): Int {
            val phone =
                object : ReminderPhone(pausesWhenUnused = pauses) {
                    override fun openPauseSetting() {
                        opened++
                    }
                }
            opened = 0
            whileComposed(content = { FirstRun(SetupStep.REMINDERS, model(), phone, now) }) {
                it.settle(it.tapOn(it.placedNodes().last { node -> keep in textsOf(node) }, it.settle(0)))
            }
            return opened
        }
        assertEquals(1, lineOpens(pauses = true))
        assertEquals(0, lineOpens(pauses = false), "done already")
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
            ReminderPhone(hasNeverSleepingList = true, canChooseLanguage = true, memoryDriver = tourDriver)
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

    /**
     * The calendar on a five-week and a six-week month, civil and Hebrew, with the other calendar's dates or the times,
     * each opened on its month.
     */
    private val calendars: Map<String, @Composable () -> Unit> by lazy {
        val model = model()
        val today = LocalDate(2026, 12, 11)
        listOf(false, true)
            .flatMap { hebrew ->
                val month = { offset: Int -> model.month(offset, hebrew, now) }
                val grid = if (hebrew) "hebrew" else "civil"
                listOf(5, 6).flatMap { weeks ->
                    val shown = (0..MONTHS_AHEAD).map { month(it)!! }.first { it.weeks.size == weeks }
                    listOf(false, true).map { otherDates ->
                        val name = "$grid-$weeks-weeks-${if (otherDates) "dates" else "times"}"
                        name to
                            @Composable {
                                CalendarScreen(
                                    today,
                                    shown.first,
                                    0,
                                    month,
                                    {},
                                    hebrew = hebrew,
                                    otherDates = otherDates,
                                    holidays = if (otherDates) HolidayLevel.PICTURES else HolidayLevel.TIMES,
                                )
                            }
                    }
                }
            }.toMap()
    }

    /**
     * One sweep for every check, as it draws hundreds of calendars. Upright, a screen has the whole month, its times
     * too; on its side or in half a screen it says instead that there is no room, where reading begins.
     */
    @Test
    fun inEveryWindowTheMonthIsWholeWithNoScrollingEachDayAFingerTallAndItsTimesShown() =
        wholeInEveryWindow("calendar", calendars) { name, window, fontScale, scene ->
            val (days, scrolling) = scene.whereDrawn({ Selected in it.config }, { it.scrollsUpAndDown() })
            assertTrue(scrolling.isEmpty(), "nothing scrolls: $name")
            assertEquals(window !in TOO_SHORT, days.isNotEmpty(), "room for the month: $name")
            if (days.isEmpty()) {
                val said = scene.nodeShowing(string(Res.string.calendar_no_room)).boundsInRoot
                val before = if (name.endsWith(ENGLISH)) said.left else window.pageRoom(1f).width - said.right
                assertTrue(before < 40, "says there is no room, where reading begins: $name, at $said")
            } else {
                assertTrue(days.size >= 35, "the month's days drawn: $name")
                assertTrue(days.all { it.height >= Sizes.Touch.value - 0.5f }, "a finger tall: $name")
                if ("-times" in name) scene.assertTimesShown(days.size / DayOfWeek.entries.size, name)
                val roomy = window == TestWindow.PHONE && fontScale == 1f
                if (roomy) assertTrue(string(Tint.NIDDAH.keyName) in scene.texts(), "the key: $name")
            }
        }

    @Test
    fun aMonthOfFiveWeeksShowsWhereSixDoNotFit() =
        calendars.filterKeys { it.startsWith("civil") }.forEach { (name, page) ->
            whileComposed(height = 420, content = page) { scene ->
                val (days, _) = scene.whereDrawn({ Selected in it.config }, { false })
                assertEquals("5-weeks" in name, days.isNotEmpty(), name)
            }
        }

    /** Each of the [weeks] has its times, with a gap from one to the next; the sweep itself finds one cut short. */
    private fun ImageComposeScene.assertTimesShown(
        weeks: Int,
        name: String,
    ) {
        val time = Regex("""\d+:\d\d""")
        val (times, _) = whereDrawn({ node -> textsOf(node).any(time::matches) }, { false })
        assertTrue(times.size >= weeks * 2, "candle lighting and havdalah each week: $name has ${times.size}")
        val gap = Space.Tight.value - 0.5f
        assertTrue(times.none { a -> times.any { it != a && it.inflate(gap / 2).overlaps(a.inflate(gap / 2)) } }, name)
    }

    /** The strip takes from the page's height: the month then goes under the tabs, and no frame shows the note. */
    @Test
    fun pullingThePageDownOnTheSmallestPhoneKeepsTheMonth() =
        FONT_SCALES.forEach { fontScale ->
            calendars.filterKeys { "6-weeks" in it }.forEach { (name, page) ->
                whileInWindow(TestWindow.TINY, fontScale = fontScale, asPage = true, content = page) { scene ->
                    val strip = string(Res.string.calendar_holidays)
                    listOf(true, false).fold(0L) { from, down ->
                        val moves = scene.tapOn(scene.nodeNamed(string(Res.string.calendar_options)), from)
                        val still =
                            (1..SETTLING_FRAMES).fold(moves) { time, frame ->
                                val (days, _) = scene.whereDrawn({ Selected in it.config }, { false })
                                assertTrue(days.size >= 35, "$name at $fontScale, frame $frame, pulled down $down")
                                scene.settle(time, frames = 1)
                            }
                        assertEquals(down, scene.heard().any { it.startsWith(strip) }, "the strip: $name")
                        still
                    }
                }
            }
        }

    /**
     * Every parsha's name, in every language, on one line of its own right under its week's days, on an ordinary phone
     * at the largest text; the Shabbos square then shows its civil date, as every day does.
     */
    @Test
    fun everyParshaFitsOnTheLineUnderItsWeek() {
        val month = model().month(0, hebrew = true, now)!!
        // One Shabbos of each parsha, joined ones too, from as many years as it takes for all to come.
        val named =
            generateSequence(LocalDate(2026, 12, 12)) { it.plusDays(7) }
                .takeWhile { it.year < 2060 }
                .map { KosherZmanim().calendarDay(it, inIsrael = false) }
                .filter { it.parsha != null }
                .distinctBy { it.parsha }
                .toList()
        inEveryLanguage { suffix, rtl ->
            named.chunked(month.weeks.size).forEachIndexed { i, shabbosos ->
                val weeks =
                    month.weeks.mapIndexed { w, week ->
                        week.map {
                            if (it.day.isShabbos) it.copy(day = shabbosos.getOrElse(w) { _ -> it.day }) else it
                        }
                    }
                val grid = month.copy(weeks = weeks)
                val page =
                    @Composable { CalendarScreen(month.first, null, 0, { grid }, {}, hebrew = true, otherDates = true) }
                val name = "calendar-parshiyos-$i-$suffix"
                val shown = composed { keep -> keep(shabbosos.map { parshaText(it.parsha!!) }) }
                val check = { scene: ImageComposeScene ->
                    scene.assertUnderItsDays(shown, name)
                    if (i == 0) scene.assertShabbosShowsItsCivilDate(grid)
                }
                drawnWhole(name, TestWindow.PHONE, rtl, LARGEST_FONT, asPage = true, check = check, content = page)
            }
        }
    }

    /** Each of the parshiyos [shown] is on one line, right under the days of a week. */
    private fun ImageComposeScene.assertUnderItsDays(
        shown: List<String>,
        name: String,
    ) {
        val (lines, days) = whereDrawn({ textsOf(it).any(shown::contains) }, { Selected in it.config })
        assertEquals(shown.size, lines.size, "each parsha drawn: $name")
        assertTrue(lines.all { line -> days.any { abs(it.bottom - line.top) < 1 } }, "under its days: $name")
        val layouts = placedNodes().flatMap(::layoutsOf).filter { it.layoutInput.text.text in shown }
        assertTrue(layouts.all { it.lineCount == 1 }, "each on one line: $name")
    }

    /** The first Shabbos square of [grid], with the other calendar's dates on, holds its civil day of the month. */
    private fun ImageComposeScene.assertShabbosShowsItsCivilDate(grid: MonthGrid) {
        val shabbos =
            grid.weeks
                .first()
                .single { it.date.dayOfWeek == DayOfWeek.SATURDAY }
                .date
        val square = composed { it(shortDateText(shabbos)) }
        val (squares, numbers) =
            whereDrawn({ isDescribedFrom(it, square) }, { shabbos.day.toString() in textsOf(it) })
        assertTrue(numbers.any { squares.single().contains(it.center) }, "$shabbos shows ${shabbos.day}")
    }

    /** What a screen reader says of each day of April 2027, with the whole of Pesach, and every text on it. */
    private fun april(holidays: HolidayLevel): Pair<List<String>, List<String>> {
        val model = model()
        val page =
            @Composable {
                CalendarScreen(
                    LocalDate(2026, 12, 11),
                    LocalDate(2027, 4, 7),
                    0,
                    { model.month(it, hebrew = false, now) },
                    {},
                    holidays = holidays,
                )
            }
        return nodesDrawn(content = page, read = ::descriptionsOf) to textsDrawn(page)
    }

    @Test
    fun eachTapOfTheCandlesShowsMoreOfAHoliday() =
        inLanguage("en") { _, _ ->
            val (plain, noTimes) = april(HolidayLevel.OFF)
            assertTrue(plain.none { "Pesach" in it }, "$plain")
            val (named, _) = april(HolidayLevel.PICTURES)
            assertEquals(4, named.count { it.endsWith("· Pesach") }, "$named")
            val (timed, times) = april(HolidayLevel.TIMES)
            // Pesach begins on Wednesday evening April 21, by the settings' 18 minutes before sunset in Brooklyn.
            val lit =
                sampleModel(now).month(4, hebrew = false, now)!!.weeks.flatten().single {
                    it.date == LocalDate(2027, 4, 21)
                }
            val at = composed { it(timeText(assertNotNull(lit.restTime).at)) }
            assertTrue(timed.any { at in it }, "$timed")
            assertTrue(at.substringBefore(' ') in times - noTimes.toSet(), "$times")
        }

    @Test
    fun theDayCardNamesItsHoliday() =
        inLanguage("en") { _, _ ->
            val day = assertNotNull(model().day(LocalDate(2027, 4, 22)))
            assertTrue("Pesach" in textsDrawn { DayCardContent(day, {}, {}, {}) })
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

    /** Whether what a screen reader says for [node] starts with [start], as a day square's does with its date. */
    private fun isDescribedFrom(
        node: SemanticsNode,
        start: String,
    ) = descriptionsOf(node).any { it.startsWith(start) }

    private companion object {
        /** On its side or in half a screen, a phone is too short for even five weeks a finger tall. */
        val TOO_SHORT =
            setOf(
                TestWindow.SIDE,
                TestWindow.SIDE_TURNED,
                TestWindow.SMALL_SIDE,
                TestWindow.TINY_SIDE,
                TestWindow.SPLIT,
                TestWindow.SPLIT_SIDE,
            )

        /** How many months on from today's to look for a five-week and a six-week month. */
        const val MONTHS_AHEAD = 6

        /** The longest a title, a button or a row's label is, in letters: a longer text explains. */
        const val LONGEST_LABEL = 40
    }
}
