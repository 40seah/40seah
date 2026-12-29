package app.fortyseah.screenkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.jetbrains.skia.Bitmap
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.nanoseconds

/**
 * A whole app, [content], kept on screen in [window] while [act] works it, its saved state [restored] from an earlier
 * [AppScene.save], as after the activity is recreated. Its delays run on [waits].
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> drawingApp(
    restored: Map<String, List<Any?>>? = null,
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    window: TestWindow = TestWindow.PHONE,
    content: @Composable () -> Unit,
    act: AppScene.() -> T,
): T {
    val app = AppScene(restored)
    return whileComposed(window.width, window.height, waits = waits, content = { app.Content(content) }) {
        app.on(it).act()
    }
}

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
    internal fun Content(app: @Composable () -> Unit) =
        CompositionLocalProvider(
            LocalNavigationEventDispatcherOwner provides phone,
            LocalSaveableStateRegistry provides registry,
            content = app,
        )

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

    /** Presses the phone's Back, and lets what it closes settle. */
    fun goBack() {
        pressBack()
        render()
    }

    /** Taps the middle of [text] with a finger, on the topmost layer that shows it, and lets what it opens settle. */
    fun tap(text: String) {
        time = scene.tapOn(scene.topmost(text)!!, time)
        render()
    }

    /** Taps the page's own [text], where a layer over it, such as the bar of tabs, says the same. */
    fun tapFirst(text: String) {
        time = scene.tapText(text, time)
    }

    /** Holds [text] until [held] has let the clock of delays pass, then drags it onto [target] and lets go. */
    fun drag(
        text: String,
        target: String,
        held: () -> Unit,
    ) = holding(text, held) { moveTo(middle(target)) }

    /** Holds [text] until [held] has let the clock of delays pass, and lets go after [act] has moved the finger. */
    fun holding(
        text: String,
        held: () -> Unit,
        act: HeldFinger.() -> Unit,
    ) {
        val finger = HeldFinger(middle(text))
        scene.finger(PointerEventType.Press, finger.at, time)
        held()
        render()
        finger.act()
        scene.finger(PointerEventType.Release, finger.at, time)
        render()
    }

    /** A finger down on the page, [at] a point in px. */
    inner class HeldFinger internal constructor(
        at: Offset,
    ) {
        var at = at
            private set

        /** Moves [to] a point in px and draws [frames], by default until what that moves has settled; none for 0. */
        fun moveTo(
            to: Offset,
            frames: Int = SETTLING_FRAMES,
        ) {
            at = to
            scene.finger(PointerEventType.Move, to, time)
            if (frames > 0) render(frames)
        }
    }

    /** The middle of [text], in px, on the topmost layer that shows it. */
    fun middle(text: String): Offset = scene.topmost(text)!!.boundsInRoot.center

    /** A finger goes down on [first] and, after [between], another on [second]; then the later and the earlier lift. */
    @OptIn(InternalComposeUiApi::class, ExperimentalComposeUiApi::class)
    fun withTwoFingers(
        first: String,
        second: String,
        between: () -> Unit = {},
        both: () -> Unit = {},
    ) {
        val at = listOf(first, second).map(::middle)

        fun fingers(
            does: PointerEventType,
            vararg down: Boolean,
        ) {
            val pointers =
                at.zip(down.toList()).mapIndexed { i, (place, isDown) ->
                    ComposeScenePointer(PointerId(i.toLong()), place, isDown, PointerType.Touch)
                }
            scene.sendPointerEvent(does, pointers, timeMillis = time.nanoseconds.inWholeMilliseconds)
            render()
        }
        fingers(PointerEventType.Press, true, false)
        between()
        render()
        fingers(PointerEventType.Press, true, true)
        both()
        render()
        fingers(PointerEventType.Release, true, false)
        fingers(PointerEventType.Release, false, false)
    }

    /** Does what a screen reader calls [action] to the piece that says [text]. */
    fun act(
        text: String,
        action: String,
    ) {
        scene.topmost(text)!!.performNamed(action)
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

    /** [ImageComposeScene.tapInPullDown] on the page on screen. */
    fun tapInPullDown(
        handle: String,
        icon: String,
    ) {
        time = scene.tapInPullDown(handle, icon, time)
    }

    /** Whether the button that says [text] is drawn as one that cannot be tapped. */
    fun isOff(text: String): Boolean =
        generateSequence(scene.topmost(text)) { it.parent }
            .any { SemanticsProperties.Disabled in it.config }

    /** Whether the choice that says [text] is the one chosen. */
    fun isChosen(text: String): Boolean =
        generateSequence(scene.topmost(text)) { it.parent }
            .any { it.config.getOrNull(SemanticsProperties.Selected) == true }

    /** Whether the switch that a screen reader calls [name] is on. */
    fun isOn(name: String): Boolean =
        scene.nodeNamed(name).config[SemanticsProperties.ToggleableState] == ToggleableState.On

    /** Whether the phone's screen stays on for anything drawn now. */
    fun keepsScreenOn(): Boolean = scene.placedNodes().any { it.keepsScreenOn() }

    /** [ImageComposeScene.texts] of the app as it is drawn now. */
    fun texts(): List<String> = scene.texts()

    /** How far across the window [text] stands, in px, a page still sliding counted where it is; null when not drawn. */
    fun across(text: String): Float? = scene.topmost(text)?.positionInRoot?.x

    /** How far down the window [text] stands, in px, over its top once scrolled away; null when not drawn. */
    fun down(text: String): Float? = scene.topmost(text)?.positionInRoot?.y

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
