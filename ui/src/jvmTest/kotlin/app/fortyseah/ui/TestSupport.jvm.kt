package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.sync.Sharing
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.drawingApp
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.type
import app.fortyseah.store.openDriver
import app.fortyseah.testing.History
import app.fortyseah.testing.SharingTestPhone
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.text.RecentNotifications
import app.fortyseah.ui.today.TodayScreen
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.ui.text.title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

// 40seah's own fixtures for its screen tests; the drawing support they share with the zmanim app is in :screenkit.

/** Opens the tour's database in memory, as a real phone does. */
val tourDriver = { openDriver(":memory:") }

/** Locks the app as she would: app lock on, then away from it long enough by [clock], and back. */
fun AppModel.lockAfterAway(clock: TestClock) {
    setFlag(Flag.APP_LOCK, true)
    leaveApp()
    clock.time += AppModel.LOCK_GRACE
    returnToApp()
    assertTrue(locked)
}

/** Checks that the page of [card] shows each of [names]. */
fun AppModel.assertShown(
    names: List<String>,
    card: Card,
) = assertEquals(emptyList(), names - textsOn(card).toSet(), "missing on $card")

/** Every text on the page of [card], on [platform]. */
fun AppModel.textsOn(
    card: Card,
    platform: Platform = NoPlatform,
): List<String> = textsDrawn { SettingCard(card, this, platform) }

/** Goes on from the setup question on screen, if there is one, as its button does. */
fun AppModel.nextStep() {
    setup.current?.let(setup::nextStep)
}

/** [this] model with every setup question answered, in Brooklyn unless it has a place, so the app shows its tabs. */
fun AppModel.pastFirstRun() =
    apply {
        if (calendar.place() == null) locations.chooseDefaultPlace(brooklyn)
        setup.askNew()
        finishSetup()
    }

/** Goes through what is left of setup, of a calendar of its own or [fromAnotherPhone], and gives its steps in order. */
fun AppModel.finishSetup(fromAnotherPhone: Boolean = false): List<SetupStep> =
    generateSequence(setup.current) { step ->
        setup.nextStep(step, fromAnotherPhone)
        setup.current
    }.toList()

/** The app as it starts on a [phone] in use, a minute after the last save in [store]. */
fun startedLater(
    store: LocalStore,
    clock: TestClock,
    phone: Platform = NoPlatform,
): AppModel {
    clock.advance(1.minutes)
    return AppModel(store, phone, clock).pastFirstRun()
}

/**
 * The app on a [phone] that can share, [pastFirstRun] unless it is not [setUp]; its syncs and their waits run on
 * [waits], in virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun appOn(
    phone: SharingTestPhone,
    clock: TestClock,
    platform: Platform = NoPlatform,
    waits: TestDispatcher = UnconfinedTestDispatcher(),
    setUp: Boolean = true,
    onSynced: () -> Job? = { null },
) = AppModel(phone.store, platform, clock, phone.phone, CoroutineScope(waits), onSynced)
    .apply { if (setUp) pastFirstRun() }

/** What the app on a phone that can share shares with. */
val AppModel.shares: Sharing get() = checkNotNull(sharing)

/** What the Sharing page says first. */
val AppModel.line: SharingLine get() = shares.status().line

/** The one entry saved and waiting to be confirmed. */
val AppModel.waiting: StoredEntry get() = saves.confirming.single()

/** Opens the group of [preset], on a page that lists the groups, and taps it there. */
fun AppScene.pickMinhag(preset: PresetId) {
    tap(string(checkNotNull(preset.group).title))
    tap(string(presetTitle(preset)))
}

/** [this] model on Custom, with a rule and a nightfall of 50 minutes that she set herself. */
fun AppModel.withCustomOfHerOwn() =
    apply {
        settings.choosePreset(PresetId.CUSTOM)
        assertTrue(settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        settings.setCalendarTimes(settings.halachic().time.copy(nightfall = TwilightRule.MinutesAfterSunset(50)))
    }

/** Presses the round button, which opens an entry that counts down until it is saved. */
fun AppModel.press() = entry.press(checkNotNull(calendar.today()).view.action)

/** Opens the Sharing page as from Settings, and then the page of [kind] if that is another. */
fun AppModel.openSharing(kind: CardKind = CardKind.SHARING) {
    pages.selectTab(Tab.Settings)
    listOf(CardKind.SHARING, kind).forEach { pages.open(it) }
}

/**
 * Draws the app for [model] and presses the phone's Back once, running [whileHeld] while the gesture is held: true
 * when the app left it to the phone.
 */
fun pressBack(
    model: AppModel,
    whileHeld: () -> Unit = {},
): Boolean = drawingApp(model) { pressBack(whileHeld) }

/**
 * The app for [model] kept on screen in [window] while [act] works it, its saved state [restored] from an earlier
 * [AppScene.save], as after the activity is recreated. Its delays run on [waits].
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> drawingApp(
    model: AppModel,
    restored: Map<String, List<Any?>>? = null,
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    window: TestWindow = TestWindow.PHONE,
    act: AppScene.() -> T,
): T = drawingApp(restored, waits, window, content = { App(model) }, act = act)

/** [drawingApp] once it has settled, its delays standing still but for [waits]. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> drawnStill(
    model: AppModel,
    waits: TestDispatcher = UnconfinedTestDispatcher(),
    act: AppScene.() -> T,
): T = drawingApp(model, waits = waits) { render().let { act() } }

/** [this] model with one past period saved and confirmed, by day on [date], with the mikvah after it. */
fun AppModel.withPastPeriod(date: LocalDate) =
    apply {
        records.savePastPeriods(listOf(PastPeriod(date, Onah.DAY)), wentToMikvah = true)
        saves.confirmed()
    }

/**
 * The sample history, or [history], in Brooklyn, on a phone whose clock reads [at], keeping the bedikos of [bedikos] if
 * given.
 */
fun sampleModel(
    at: Instant,
    bedikos: BedikahPlan? = null,
    phone: Platform = NoPlatform,
    history: History = sampleCycle(),
): AppModel {
    val clock = TestClock(at)
    val store = freshStore(clock).also { it.add(history) }
    bedikos?.let(store.settings::saveBedikahPlan)
    return AppModel(store, phone, clock).pastFirstRun()
}

/** Today as drawn in a test: nothing happens on a tap. */
@Composable
fun TodayShot(
    state: TodayState,
    openShailahs: Int = 0,
    card: @Composable () -> Unit = {},
    onChangeLocation: (() -> Unit)? = null,
) = TodayScreen(
    state,
    {},
    onLine = { lineAction(it, {}, {}) },
    openShailahs = openShailahs,
    card = card,
    notifications = { RecentNotifications(null, emptyList(), allOff = false) },
    onChangeLocation = onChangeLocation,
)

/** [draft] on [model]'s entry screen, as drawn in a test: nothing happens on a tap. */
@Composable
fun EntryShot(
    model: AppModel,
    draft: EntryDraft = checkNotNull(model.entry.draft),
) = EntryScreen(
    draft = draft,
    now = model.now(),
    currentPlace = model.calendar.place(),
    recentPlaces = emptyList(),
    sunset = model.calendar::sunset,
    entryDay = model.calendar::entryDay,
    mikvahNights = model.calendar::mikvahNights,
    actions = NoEntryActions,
    onSearchPlace = {},
    preview = model.shailahs::previewDraft,
)

/** An entry screen that does nothing, for drawing it. */
private object NoEntryActions : EntryActions {
    override fun cancel() {}

    override fun pause() {}

    override fun tick(step: Duration) {}

    override fun submit() {}

    override fun pickType(type: EntryType) {}

    override fun showMore() {}

    override fun pickDate(date: LocalDate) {}

    override fun pickClock(time: LocalTime) {}

    override fun pickPlace(to: Place) {}

    override fun deleteEditing() {}

    override fun saveOn(date: LocalDate) {}

    override fun saveNow() {}

    override fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    ) {}

    override fun pickKind(kind: ShailahKind) {}

    override fun pickSlot(slot: BedikahSlot) {}

    override fun pickOutcome(outcome: ShailahOutcome) {}

    override fun setNote(note: String) {}
}
