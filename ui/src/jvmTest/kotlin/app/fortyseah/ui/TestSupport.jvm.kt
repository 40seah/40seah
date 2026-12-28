package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.LocalStore
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.sync.Sharing
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.doubleTapOn
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.pageScroll
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.scrollPageBy
import app.fortyseah.screenkit.scrollToFoot
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.swipeToNextPage
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.topmost
import app.fortyseah.screenkit.type
import app.fortyseah.screenkit.usePixels
import app.fortyseah.screenkit.whileComposed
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
import app.fortyseah.ui.text.RecentNotifications
import app.fortyseah.ui.today.TodayScreen
import app.fortyseah.zmanim.Onah
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.skia.Bitmap
import kotlin.coroutines.CoroutineContext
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

/** Goes on from the setup question on screen, if there is one, as its button does. */
fun AppModel.nextStep() {
    setup.current?.let(setup::nextStep)
}

/** [this] model with every setup question answered, in Brooklyn unless it has a place, so the app shows its tabs. */
fun AppModel.pastFirstRun() =
    apply {
        if (calendar.place() == null) locations.chooseDefaultPlace(brooklyn)
        setup.askNew()
        while (setup.current != null) nextStep()
    }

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
): T {
    val app = AppScene(restored)
    return whileComposed(window.width, window.height, waits = waits, content = { app.Content(model) }) {
        app.on(it).act()
    }
}

/** [drawingApp] once it has settled, its delays standing still but for [waits]. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> drawnStill(
    model: AppModel,
    waits: TestDispatcher = UnconfinedTestDispatcher(),
    act: AppScene.() -> T,
): T = drawingApp(model, waits = waits) { render().let { act() } }

/** The app on screen in [drawingApp]: what a test does to it, and reads from it. */
class AppScene internal constructor(
    restored: Map<String, List<Any?>>?,
) {
    private val registry = SaveableStateRegistry(restored) { true }
    private var leftToThePhone = false
    private val back = DirectNavigationEventInput()
    private val phone =
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher =
                NavigationEventDispatcher(onBackCompletedFallback = { leftToThePhone = true }).apply { addInput(back) }
        }
    private lateinit var scene: ImageComposeScene
    private var time = 0L

    @Composable
    internal fun Content(model: AppModel) =
        CompositionLocalProvider(
            LocalNavigationEventDispatcherOwner provides phone,
            LocalSaveableStateRegistry provides registry,
        ) { App(model) }

    internal fun on(scene: ImageComposeScene) = apply { this.scene = scene }

    /** Draws [frames], by default until what the last step set going has settled, the clock running on. */
    fun render(frames: Int = SETTLING_FRAMES) {
        time = scene.settle(time, frames)
    }

    /** Holds the phone's Back, the finger [progress] of the way across from [edge], and lets what it moves settle. */
    fun holdBack(
        progress: Float = 0f,
        edge: Int = NavigationEvent.EDGE_LEFT,
    ) {
        // A finger always starts at the edge: Compose moves the page wrongly when the first event is already part way.
        back.backStarted(NavigationEvent(swipeEdge = edge))
        render()
        if (progress > 0f) {
            back.backProgressed(NavigationEvent(swipeEdge = edge, progress = progress))
            render()
        }
    }

    /** Lets a held Back go early, before it counts, and what it moved settle. */
    fun letBackGo() {
        back.backCancelled()
        render()
    }

    /** Presses the phone's Back once, running [whileHeld] while the gesture is held: true when it was the phone's. */
    fun pressBack(whileHeld: () -> Unit = {}): Boolean {
        holdBack()
        whileHeld()
        back.backCompleted()
        return leftToThePhone
    }

    /** Taps the middle of [text] with a finger, on the topmost layer that shows it, and lets what it opens settle. */
    fun tap(text: String) {
        time = scene.tapOn(scene.topmost(text)!!, time)
        render()
    }

    /** Taps the middle of [text] twice in a tenth of a second, whatever the first tap opened there. */
    fun doubleTap(text: String) {
        time = scene.doubleTapOn(scene.topmost(text)!!, time)
        render()
    }

    /** What [read] makes of the app's pixels as it is drawn now. */
    fun <T> pixels(read: (Bitmap) -> T): T = scene.render(time).usePixels(read)

    /** Taps the icon that a screen reader calls [name], and lets what it opens settle. */
    fun tapIcon(name: String) {
        time = scene.tapOn(scene.nodeNamed(name), time)
        render()
    }

    /** Whether the button that says [text] is drawn as one that cannot be tapped. */
    fun isOff(text: String): Boolean =
        generateSequence(scene.topmost(text)) { it.parent }
            .any { SemanticsProperties.Disabled in it.config }

    /** [ImageComposeScene.texts] of the app as it is drawn now. */
    fun texts(): List<String> = scene.texts()

    /** How far across the window [text] stands, in px, a page still sliding counted where it is; null when not drawn. */
    fun across(text: String): Float? = scene.topmost(text)?.positionInRoot?.x

    /** What a screen reader calls each icon drawn now. */
    fun icons(): List<String> = scene.placedNodes().flatMap(::descriptionsOf)

    /** Types [text] into the one field on screen. */
    fun type(text: String) = scene.type(0, text)

    /** Scrolls the page on top by [px], as a finger would, and lets it settle. */
    fun scrollPageBy(px: Float) {
        scene.scrollPageBy(px)
        render()
    }

    /** Scrolls the page on top to its foot, and lets it settle. */
    fun scrollToFoot() {
        scene.scrollToFoot()
        render()
    }

    /** Swipes to the next page of the pager on screen, and lets it settle. */
    fun swipeToNextPage() {
        time = scene.swipeToNextPage(time)
    }

    /** How far the page on top is scrolled down, in px. */
    fun pageScroll(): Float = scene.pageScroll()

    /** The app's saved state, as the phone keeps it when the activity is recreated. */
    fun save(): Map<String, List<Any?>> = registry.performSave()
}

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
