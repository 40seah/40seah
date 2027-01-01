package app.fortyseah.screenkit

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.ScrollAxisRange
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.use
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.FrameTab
import app.fortyseah.design.parts.SHOWCASE
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.back
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.text.LocalUses24HourClock
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.breaksInsideAWord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import org.jetbrains.skiko.MainUIDispatcher
import java.awt.ComponentOrientation
import java.awt.EventQueue
import java.io.File
import java.util.Locale
import kotlin.coroutines.CoroutineContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/**
 * The windows screen tests draw in, in dp: a phone upright, typing and on its side, split screens, tablets and a
 * foldable.
 */
enum class TestWindow(
    val width: Int,
    val height: Int,
    val insets: TestInsets = TestInsets(),
) {
    /** A phone upright, which [ScreenshotTests.themed] draws at unless told otherwise. */
    PHONE(390, 844),

    /** [PHONE] with its keyboard open over the foot of the page. */
    TYPING(390, 844, TestInsets(keyboard = 300.dp)),

    /** A Pixel 7 on its side: the status bar along its top, the camera's cutout at its left, the gesture bar below. */
    SIDE(915, 412, TestInsets(statusBar = 24.dp, cutoutLeft = 52.dp, navigationBar = 16.dp)),

    /** [SIDE] turned the other way, with three-button navigation: the buttons at its left, the camera at its right. */
    SIDE_TURNED(915, 412, TestInsets(statusBar = 24.dp, cutoutRight = 52.dp, buttonsLeft = 48.dp)),

    /** A small phone (360 by 640) on its side, with its status bar. */
    SMALL_SIDE(640, 360, TestInsets(statusBar = 24.dp)),

    /** The smallest phone, or a larger one at its largest display size, upright, with three-button navigation. */
    TINY(320, 568, TestInsets(statusBar = 24.dp, navigationBar = 48.dp)),

    /** [TINY] on its side. */
    TINY_SIDE(568, 320, TestInsets(statusBar = 24.dp)),

    /** Half of [SIDE] in a split screen, the half by the camera: short, and narrower than a phone held upright. */
    SPLIT_SIDE(453, 412, TestInsets(statusBar = 24.dp, cutoutLeft = 52.dp, navigationBar = 16.dp)),

    /** Half of [PHONE] in a split screen. */
    SPLIT(390, 400),

    /** A seven-inch tablet on its side, with its status bar and gesture bar. */
    SMALL_TABLET(1024, 600, TestInsets(statusBar = 24.dp, navigationBar = 16.dp)),

    /** A foldable open, nearly square, with its status bar and gesture bar. */
    FOLDABLE(841, 701, TestInsets(statusBar = 24.dp, navigationBar = 16.dp)),

    /** A ten-inch tablet on its side, with its status bar and gesture bar. */
    TABLET(1280, 800, TestInsets(statusBar = 24.dp, navigationBar = 16.dp)),
    ;

    /** The middle of the window, in px at density 1, as [whileComposed] draws. */
    val middle: Offset get() = Offset(width / 2f, height / 2f)
}

/**
 * What a test window's status bar, camera cutout at either side, navigation bar (gestures or three buttons below, or
 * the buttons at the side of a phone on its side) and keyboard take.
 */
data class TestInsets(
    val statusBar: Dp = 0.dp,
    val cutoutLeft: Dp = 0.dp,
    val cutoutRight: Dp = 0.dp,
    val navigationBar: Dp = 0.dp,
    val buttonsLeft: Dp = 0.dp,
    val keyboard: Dp = 0.dp,
) {
    /** Across a window [width] dp wide, what is clear of the camera and the side buttons. */
    fun clearAcross(width: Float): ClosedFloatingPointRange<Float> =
        maxOf(cutoutLeft, buttonsLeft).value..width - cutoutRight.value
}

/**
 * [content] as on a phone whose bars, camera cutout and keyboard take [insets]. The desktop scene has none, and
 * Compose takes them only through this internal local.
 */
@OptIn(InternalComposeUiApi::class)
@Composable
private fun WithInsets(
    insets: TestInsets,
    content: @Composable () -> Unit,
) = with(LocalDensity.current) {
    CompositionLocalProvider(
        LocalPlatformWindowInsets provides
            object : PlatformWindowInsets {
                override val statusBars = PlatformInsets(top = insets.statusBar)
                override val navigationBars = PlatformInsets(left = insets.buttonsLeft, bottom = insets.navigationBar)
                override val systemBars =
                    PlatformInsets(left = insets.buttonsLeft, top = insets.statusBar, bottom = insets.navigationBar)
                override val displayCutout = PlatformInsets(left = insets.cutoutLeft, right = insets.cutoutRight)
                override val ime = PlatformInsets(bottom = insets.keyboard)
            },
        content = content,
    )
}

/** Three tabs named with design's own text, for drawing the tab frame as an app would fill it. */
enum class SampleTab(
    override val label: StringResource,
    override val icon: LineIcon,
) : FrameTab {
    First(Res.string.tab_today, LineIcon.TODAY),
    Second(Res.string.go_to_date, LineIcon.CALENDAR),
    Third(Res.string.back, LineIcon.SETTINGS),
}

/** The tab frame with [SampleTab]s, shown or hidden, around [page] or an empty one tagged [SAMPLE_PAGE]. */
@Composable
fun SampleFrame(
    showTabs: Boolean = true,
    page: @Composable (Modifier) -> Unit = { Box(it.testTag(SAMPLE_PAGE)) },
) = TabFrame(SampleTab.entries, SampleTab.First, {}, showTabs, page)

const val SAMPLE_PAGE = "page"

private val pageRooms = mutableMapOf<Pair<TestWindow, Float>, IntSize>()

/**
 * The room a page gets in this window at [fontScale]: in the tab frame, clear of the bars, camera and keyboard, in
 * whole dp rounded down, so a page drawn in it never has more room than the frame gives.
 */
fun TestWindow.pageRoom(fontScale: Float = 1f): IntSize =
    pageRooms.getOrPut(this to fontScale) {
        val (pages, _) =
            whereDrawn(this, fontScale = fontScale, content = {
                SampleFrame()
            }, first = { it.tagged(SAMPLE_PAGE) }) { false }
        pages.single().let { IntSize(it.width.toInt(), it.height.toInt()) }
    }

/** Where a test draws in [window]: the whole window with its insets, or [asPage], its page's room with none. */
private fun scene(
    window: TestWindow,
    asPage: Boolean,
    fontScale: Float,
): Triple<Int, Int, TestInsets> =
    if (asPage) {
        window.pageRoom(fontScale).let { Triple(it.width, it.height, TestInsets()) }
    } else {
        Triple(window.width, window.height, window.insets)
    }

/**
 * Images go to the module's build/screenshots, which CI uploads when a test fails. Each test starts in English; Hebrew
 * is drawn on the 24 hour clock, as phones in Israel show it. [palette] is the app's.
 */
@OptIn(ExperimentalComposeUiApi::class)
abstract class ScreenshotTests(
    private val palette: (dark: Boolean) -> Palette = Palette::of,
) {
    private val out = File("build/screenshots").also { it.mkdirs() }
    private val savedLocale = Locale.getDefault()

    @BeforeTest
    fun startInEnglish() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restoreLocale() = Locale.setDefault(savedLocale)

    /**
     * Draws [content] in [window], or [width] by [height] of it, in the app's theme, light or [dark], and saves it as
     * [name].png: [frames] frames on, or with [tap], once what it opens settles. [read] gets its pixels.
     */
    protected fun themed(
        name: String,
        rtl: Boolean = false,
        dark: Boolean = false,
        window: TestWindow = TestWindow.PHONE,
        width: Int = window.width,
        height: Int = window.height,
        fontScale: Float = 1f,
        tap: DpOffset? = null,
        frames: Int = 0,
        read: ((Bitmap) -> Unit)? = null,
        content: @Composable () -> Unit,
    ) {
        val density = Density(SCALE.toFloat(), fontScale)
        val page = @Composable { FortySeahTheme(dark, palette) { content() } }
        // Megabytes outside the Java heap, so it is closed here, never handed to the test.
        onScene(width * SCALE, height * SCALE, density, rtl, window.insets, content = page) { scene ->
            tap?.let { scene.tapAndSettle(it, density) } ?: scene.runOn(frames, scene.render())
        }.use { image ->
            save(name, image)
            read?.let(image::readPixels)
        }
    }

    /** The color of a picture's pixel [x] from its left and [y] from its top. */
    protected fun Bitmap.at(
        x: Dp,
        y: Dp,
    ): Int = getColor((x.value * SCALE).toInt(), (y.value * SCALE).toInt())

    private fun save(
        name: String,
        image: Image,
    ) = File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.use { it.bytes })

    /**
     * [content] in [window] or, [asPage], its page's room, at [fontScale] and one pixel per dp, after what [open] does,
     * its delays on [waits], saved as [name]; fails on what is cut off or a word broken in two, then runs [check].
     */
    protected fun drawnWhole(
        name: String,
        window: TestWindow,
        rtl: Boolean = false,
        fontScale: Float = 1f,
        asPage: Boolean = false,
        waits: CoroutineContext = UnconfinedTestDispatcher(),
        open: (ImageComposeScene) -> Long = { 0 },
        check: (ImageComposeScene) -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        val (width, _, insets) = scene(window, asPage, fontScale)
        whileInWindow(window, rtl, fontScale, asPage, waits = waits, content = content) { scene ->
            scene.render(open(scene)).use { save(name, it) }
            assertEquals(emptyList(), scene.cutOff(insets.clearAcross(width.toFloat())), "cut off in $name")
            check(scene)
        }
    }

    /** [themed] twice, as [name]-light and [name]-dark; [read] gets the pixels of each with its palette. */
    protected fun lightAndDark(
        name: String,
        rtl: Boolean = false,
        width: Int = TestWindow.PHONE.width,
        height: Int = TestWindow.PHONE.height,
        tap: DpOffset? = null,
        frames: Int = 0,
        read: ((Palette, Bitmap) -> Unit)? = null,
        content: @Composable () -> Unit,
    ) = listOf(false, true).forEach { dark ->
        themed(
            "$name-${if (dark) "dark" else "light"}",
            rtl,
            dark,
            width = width,
            height = height,
            tap = tap,
            frames = frames,
            read = read?.let { { bitmap -> it(palette(dark), bitmap) } },
            content = content,
        )
    }

    /** Switches the app to the language [tag] and draws [shots] in it, with the tag as the names' suffix. */
    protected fun inLanguage(
        tag: String,
        shots: (suffix: String, rtl: Boolean) -> Unit,
    ) {
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        shots(tag, !ComponentOrientation.getOrientation(locale).isLeftToRight)
    }

    /** [inLanguage] in English, Hebrew and Yiddish in turn. */
    protected fun inEveryLanguage(shots: (suffix: String, rtl: Boolean) -> Unit) =
        APP_LANGUAGES.forEach { inLanguage(it, shots) }

    /**
     * [check] on each of [pages] in every [TestWindow], at the normal and the largest font size, in English, Hebrew and
     * Yiddish, given a name for that drawing, such as today-plain-side-x2-he.
     */
    protected fun inEveryWindow(
        prefix: String,
        pages: Map<String, @Composable () -> Unit>,
        check: (name: String, window: TestWindow, fontScale: Float, rtl: Boolean, page: @Composable () -> Unit) -> Unit,
    ) = inEveryLanguage { suffix, rtl ->
        for (window in TestWindow.entries) {
            for (fontScale in FONT_SCALES) {
                for ((page, content) in pages) {
                    val name = "$prefix-$page-${window.name.lowercase()}-x${fontScale.toInt()}-$suffix"
                    check(name, window, fontScale, rtl, content)
                }
            }
        }
    }

    /**
     * Each of [pages] whole, or a scroll away, in the room a page gets in every window ([inEveryWindow]), after what
     * [open] does; then runs [check] on each drawing, given its name, window and font size.
     */
    protected fun wholeInEveryWindow(
        prefix: String,
        pages: Map<String, @Composable () -> Unit>,
        open: (ImageComposeScene) -> Long = { 0 },
        check: (name: String, window: TestWindow, fontScale: Float, scene: ImageComposeScene) -> Unit =
            { _, _, _, _ -> },
    ) = inEveryWindow(prefix, pages) { name, window, fontScale, rtl, page ->
        val checked = { scene: ImageComposeScene -> check(name, window, fontScale, scene) }
        drawnWhole(name, window, rtl, fontScale, asPage = true, open = open, check = checked, content = page)
    }

    /** Once what shows has settled, such as a sheet rising, taps [at] with a finger, then lets that settle too. */
    private fun ImageComposeScene.tapAndSettle(
        at: DpOffset,
        density: Density,
    ): Image {
        val shown = runOn(SETTLING_FRAMES, render())
        return runOn(SETTLING_FRAMES, shown, tapAt(at, SETTLING_FRAMES * FRAME_NANOS, density))
    }

    protected companion object {
        /** Pixels per dp in the images [themed] saves; [drawnWhole] saves the one it checks, at one. */
        const val SCALE = 2
    }
}

/** What [read] makes of this image's pixels; closes the image and its bitmap after. */
fun <T> Image.usePixels(read: (Bitmap) -> T): T = use { it.readPixels(read) }

/** What [read] makes of this image's pixels, the image left open. */
private fun <T> Image.readPixels(read: (Bitmap) -> T): T = Bitmap.makeFromImage(this).use(read)

/** Whether any pixel is exactly the palette's [rgb]. */
fun Bitmap.shows(rgb: Int): Boolean = pixelsOf(rgb).any()

/** The pixels, row by row, that are exactly the palette's [rgb], of those [within] a part of the picture. */
fun Bitmap.pixelsOf(
    rgb: Int,
    within: Rect = Rect(0f, 0f, width.toFloat(), height.toFloat()),
): Sequence<IntOffset> =
    sequence {
        for (y in within.top.toInt() until within.bottom.toInt()) {
            for (x in within.left.toInt() until within.right.toInt()) {
                if (getColor(x, y) and 0xFFFFFF == rgb) yield(IntOffset(x, y))
            }
        }
    }

/** The text of [key] in the language the test is in, its placeholders filled with [args] or, with none, left in it. */
fun string(
    key: StringResource,
    vararg args: Any,
): String = runBlocking { if (args.isEmpty()) getString(key) else getString(key, *args) }

/**
 * Two seconds of frames at 60 a second, enough for all motion but the celebration and the sky's opening; [runOn] stops
 * once nothing moves.
 */
const val SETTLING_FRAMES = 120

/** Frames into a page's slide, well before its end. */
const val MIDWAY_FRAMES = 4

/** One frame at 60 a second, in nanoseconds, for a scene's clock. */
const val FRAME_NANOS = 16_666_667L

/** The phone's largest font-size setting, which every screen has to hold. */
const val LARGEST_FONT = 2f

/** The normal font size and the largest, for a test drawn at both. */
val FONT_SCALES = listOf(1f, LARGEST_FONT)

/**
 * Draws up to [frames] more frames at 60 a second after the [first], drawn at [start] on the scene's clock, until
 * nothing moves (a `delay` is no motion: see [advance]); closes [first] and each frame but the last, handed back open.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun ImageComposeScene.runOn(
    frames: Int,
    first: Image,
    start: Long = 0L,
): Image {
    var shown = first
    for (i in 1..frames) {
        if (isStill()) break
        // A frame is megabytes outside the Java heap, which a collection would free only much later.
        shown.close()
        shown = render(start + i * FRAME_NANOS)
    }
    return shown
}

/** Whether nothing is moving or waits to be drawn. Compose does not count a `delay` still running. */
@OptIn(ExperimentalComposeUiApi::class)
private fun ImageComposeScene.isStill(): Boolean {
    // A state written since the last frame counts only once it is sent.
    Snapshot.sendApplyNotifications()
    return !hasInvalidations()
}

/**
 * A finger pressed at [from] px at [time], moved [step] a frame for [frames] frames and lifted (a tap with none, a fling
 * with some); hands back the time after it. Ours, as ui-test is not taken (see [placedNodes]).
 */
fun ImageComposeScene.touch(
    from: Offset,
    step: Offset,
    frames: Int,
    time: Long,
): Long {
    var at = from
    var now = time
    finger(PointerEventType.Press, at, now)
    repeat(frames) {
        at += step
        now += FRAME_NANOS
        finger(PointerEventType.Move, at, now)
        render(now).close()
    }
    finger(PointerEventType.Release, at, now)
    return now
}

/** What a finger does [at] a point in px at [time] on this scene's clock. */
fun ImageComposeScene.finger(
    does: PointerEventType,
    at: Offset,
    time: Long,
) {
    val _ = sendPointerEvent(does, at, type = PointerType.Touch, timeMillis = time.nanoseconds.inWholeMilliseconds)
}

/** A finger's tap at the middle of [node] at [time]; hands back the time after it. */
fun ImageComposeScene.tapOn(
    node: SemanticsNode,
    time: Long,
): Long = tapAt(node.boundsInRoot.middle(), time)

/** Two taps at the middle of [node] in a tenth of a second, whatever the first put there; hands back the time after. */
fun ImageComposeScene.doubleTapOn(
    node: SemanticsNode,
    time: Long,
): Long {
    val at = node.boundsInRoot.middle()
    return tapAt(at, settle(tapAt(at, time), frames = 6))
}

/** A finger's tap [at] a point of a scene at [density], 1 as [whileComposed] draws; hands back the time after it. */
fun ImageComposeScene.tapAt(
    at: DpOffset,
    time: Long,
    density: Density = Density(1f),
): Long = touch(with(density) { Offset(at.x.toPx(), at.y.toPx()) }, Offset.Zero, 0, time)

/** A finger's swipe in a phone's window to a pager's next page, let settle; hands back the time after. */
fun ImageComposeScene.swipeToNextPage(time: Long): Long =
    settle(touch(TestWindow.PHONE.middle, Offset(-30f, 0f), 8, time))

/** A finger's tap on the first text reading exactly [text] at [time], let settle; hands back the time after. */
fun ImageComposeScene.tapText(
    text: String,
    time: Long,
): Long = settle(tapOn(nodeShowing(text), time))

/** The same on the topmost layer that shows [text], such as a line of a dialog. */
fun ImageComposeScene.tapTopmost(
    text: String,
    time: Long,
): Long = settle(tapOn(topmost(text)!!, time))

/** Types [text] into the [field]th text field, counted from 0, after what [after] ends, or at its start. */
fun ImageComposeScene.type(
    field: Int,
    text: String,
    after: String = "",
) {
    val config = placedNodes().filter { SemanticsActions.SetText in it.config }[field].config
    val typed = config[SemanticsProperties.EditableText].text.replaceFirst(after, after + text)
    val _ = assertNotNull(config[SemanticsActions.SetText].action).invoke(AnnotatedString(typed))
}

/** Presses the one Back on this scene at [time] and lets it settle; hands back the time after. */
fun ImageComposeScene.pressBack(time: Long): Long {
    nodeNamed(string(Res.string.back)).perform(SemanticsActions.OnClick)
    return settle(time)
}

/** The first node of this scene that shows exactly [text], such as a row's word. */
fun ImageComposeScene.nodeShowing(text: String): SemanticsNode = placedNodes().first { textsOf(it) == listOf(text) }

/** The node showing [text] on the topmost layer of this scene that does, a sliding page's too; null when none does. */
fun ImageComposeScene.topmost(text: String): SemanticsNode? = placedNodes().lastOrNull { text in textsOf(it) }

/** The one node of this scene a screen reader calls exactly [description], such as an icon alone. */
fun ImageComposeScene.nodeNamed(description: String): SemanticsNode =
    placedNodes().single { descriptionsOf(it) == listOf(description) }

/** The nodes of this scene a screen reader can act on with [action], such as `SemanticsActions.Expand`. */
fun ImageComposeScene.nodesThatCan(action: SemanticsAction): List<SemanticsNode> =
    placedNodes().filter { action in it.config }

/** Does the action a screen reader calls [name], of this node or of the nearest one around it that has it. */
fun SemanticsNode.performNamed(name: String) {
    val _ =
        generateSequence(this) { it.parent }
            .firstNotNullOf { node ->
                node.config.getOrNull(SemanticsActions.CustomActions)?.firstOrNull { it.label == name }
            }.action()
}

/** Does [action] on this node, as a screen reader would. */
fun SemanticsNode.perform(action: SemanticsAction) {
    val _ = assertNotNull(config[action].action).invoke()
}

/** Whether the phone's screen stays on while this node shows. */
fun SemanticsNode.keepsScreenOn(): Boolean = layoutInfo.getModifierInfo().any { it.modifier == Modifier.keepScreenOn() }

/** Does [action] on the one node of this scene that can, as a screen reader would. */
fun ImageComposeScene.performOnly(action: SemanticsAction) = nodesThatCan(action).single().perform(action)

/** Taps the icon named [icon] in a page's pull-down, opening it by its [handle] if closed; hands back the time. */
fun ImageComposeScene.tapInPullDown(
    handle: String,
    icon: String,
    time: Long,
): Long {
    val closed = placedNodes().none { icon in descriptionsOf(it) }
    val open = if (closed) settle(tapOn(nodeNamed(handle), time)) else time
    return settle(tapOn(nodeNamed(icon), open))
}

/** A screen reader's action that takes nothing, such as a tap, expand or collapse. */
typealias SemanticsAction = SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>

/**
 * Draws up to [frames] from [time] on this scene's clock, by default until what the last step set going has settled;
 * hands back the time after all of them, drawn or not, for the next step.
 */
fun ImageComposeScene.settle(
    time: Long,
    frames: Int = SETTLING_FRAMES,
): Long {
    runOn(frames, render(time), time).close()
    return time + frames * FRAME_NANOS
}

/** Composes [content] once in a [width] by [height] px scene in the light theme; hands back the last value it kept. */
fun <T> composed(
    width: Int = 1,
    height: Int = 1,
    density: Density = Density(1f),
    content: @Composable (keep: (T) -> Unit) -> Unit,
): T {
    val kept = mutableListOf<T>()
    whileComposed(width, height, density, content = { content { kept += it } }) {}
    return kept.last()
}

/** What [content] gives, such as a text, read once off screen by [composed]. */
fun <T> read(content: @Composable () -> T): T = composed { keep -> keep(content()) }

/**
 * Composes [content] in a [width] by [height] px scene, a phone's by default, at [density] with [insets], light, right to
 * left if [rtl], [frames] frames on, its delays on [waits], then hands back what [then] makes of it while on screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> whileComposed(
    width: Int = TestWindow.PHONE.width,
    height: Int = TestWindow.PHONE.height,
    density: Density = Density(1f),
    rtl: Boolean = false,
    insets: TestInsets = TestInsets(),
    frames: Int = 0,
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    content: @Composable () -> Unit,
    then: (ImageComposeScene) -> T,
): T =
    onScene(width, height, density, rtl, insets, waits, { FortySeahTheme(false) { content() } }) {
        it.settle(0L, frames)
        then(it)
    }

/** Draws from [from] until [done], with [each] after every frame; hands back the time after. */
fun ImageComposeScene.playUntil(
    from: Long = 0L,
    each: () -> Unit = {},
    done: () -> Boolean,
): Long {
    var time = from
    repeat(LONGEST_PLAY) {
        if (done()) return time
        time += FRAME_NANOS
        render(time).close()
        each()
    }
    error("it played for $LONGEST_PLAY frames")
}

/** Fails unless the tour's picture called [name] plays for so long, until it offers [again], and then rests. */
fun ImageComposeScene.assertPlaysAndRests(
    name: String,
    forSoLong: ClosedRange<Duration>,
    again: StringResource,
    each: () -> Unit = {},
) {
    val end = playUntil(each = each) { offers(again) }
    assertTrue(end.nanoseconds in forSoLong, "$name plays for ${end.nanoseconds}")
    settle(end)
    assertFalse(hasInvalidations(), "$name is still moving")
}

/** Has the tour's picture called [name] settle with less motion, and fails if it has a button to play it. */
fun ImageComposeScene.assertStandsStill(name: String) {
    settle(0L)
    assertEquals(emptyList(), heard(), "$name has no button to play it")
}

/** The frame of the one showcase on this scene. */
fun ImageComposeScene.showcase(): SemanticsNode = placedNodes().single { it.tagged(SHOWCASE) }

/** Whether a screen reader finds what [key] says on this scene, such as a button. */
fun ImageComposeScene.offers(key: StringResource): Boolean = string(key) in heard()

/** Far more frames than anything plays before it ends. */
private const val LONGEST_PLAY = 1200

/** Moves the clock of a scene's delays on [by], ending every one that is over by then; none waits in real time. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestDispatcher.advance(by: Duration) {
    scheduler.advanceTimeBy(by)
    // The line above stops just before what is due at that very moment.
    scheduler.runCurrent()
}

/**
 * What [then] makes of a scene [width] by [height] px at [density] with [insets], right to left if [rtl], Hebrew on the
 * 24 hour clock; closes the scene and its pixels after.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
private fun <T> onScene(
    width: Int,
    height: Int,
    density: Density,
    rtl: Boolean,
    insets: TestInsets,
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    content: @Composable () -> Unit,
    then: (ImageComposeScene) -> T,
): T =
    onEventThread {
        val scene =
            ImageComposeScene(width, height, density, coroutineContext = waits) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    LocalUses24HourClock provides (Locale.getDefault().language == "he"),
                ) { WithInsets(insets, content) }
            }
        scene.pixels().use { scene.use(then) }
    }

/**
 * [block] on the thread the desktop app draws on. Compose tidies its list of positions there now and then, and a scene
 * drawn on another thread meanwhile fails at random, in its `RectList`.
 */
private fun <T> onEventThread(block: () -> T): T =
    if (EventQueue.isDispatchThread()) block() else runBlocking(MainUIDispatcher) { block() }

// The close() of Compose 1.13.0 leaves this open, and its megabytes wait outside the Java heap for a collection.
private val scenePixels = ImageComposeScene::class.java.getDeclaredField("surface").apply { isAccessible = true }

/** What this scene draws on, which Compose keeps private; closed once the scene is done with. */
fun ImageComposeScene.pixels(): Surface = scenePixels.get(this) as Surface

/**
 * What [read] finds in each placed node of [content]'s semantics, drawn in [window] or, [asPage], its page's room, in
 * the light theme at [fontScale], right to left if [rtl], and [frames] frames on, such as [SETTLING_FRAMES].
 */
fun <T> nodesDrawn(
    rtl: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
    window: TestWindow = TestWindow.PHONE,
    asPage: Boolean = false,
    frames: Int = 0,
    read: (SemanticsNode) -> List<T>,
): List<T> = whileInWindow(window, rtl, fontScale, asPage, frames, content = content) { it.placedNodes().flatMap(read) }

/** [whileComposed] in [window] or, [asPage], its page's room, one pixel per dp, at [fontScale]. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> whileInWindow(
    window: TestWindow,
    rtl: Boolean = false,
    fontScale: Float = 1f,
    asPage: Boolean = false,
    frames: Int = 0,
    waits: CoroutineContext = UnconfinedTestDispatcher(),
    content: @Composable () -> Unit,
    then: (ImageComposeScene) -> T,
): T {
    val (width, height, insets) = scene(window, asPage, fontScale)
    return whileComposed(width, height, Density(1f, fontScale), rtl, insets, frames, waits, content, then)
}

/** Every text this scene shows now, such as after a tap. */
fun ImageComposeScene.texts(): List<String> = placedNodes().flatMap(::textsOf)

/** Where [content] draws the one node [which] picks, right to left if [rtl], in px at a density of 1. */
fun boundsOf(
    rtl: Boolean = false,
    content: @Composable () -> Unit,
    which: (SemanticsNode) -> Boolean,
): Rect =
    nodesDrawn(rtl, content = content) { node ->
        listOfNotNull(
            node.boundsInRoot.takeIf {
                which(node)
            },
        )
    }.single()

/** The middle of the one node [which] picks where [content] draws it, right to left if [rtl], for a `tap`. */
fun middleOf(
    rtl: Boolean = false,
    content: @Composable () -> Unit,
    which: (SemanticsNode) -> Boolean,
): DpOffset = boundsOf(rtl, content, which).middle()

/** The middle of these bounds, found in px at a density of 1, for a `tap` or [tapAt]. */
fun Rect.middle(): DpOffset = DpOffset(center.x.dp, center.y.dp)

/** A point on the first word of a text drawn left to right in these bounds, such as a term it starts with. */
fun Rect.firstWord(): DpOffset = DpOffset((left + FIRST_WORD).dp, center.y.dp)

/** How far into a text its first word is tapped: inside any word of a few letters. */
private const val FIRST_WORD = 8

/**
 * Every node of this scene's semantics placed on screen, [merged] as a screen reader has them if asked. Not Compose's
 * ui-test: on the desktop its font scale, direction and window overrides throw, and it finds no text cut short.
 */
@OptIn(InternalComposeUiApi::class)
fun ImageComposeScene.placedNodes(merged: Boolean = false): List<SemanticsNode> =
    semanticsOwners
        .flatMap { owner -> owner.getAllSemanticsNodes(mergingEnabled = merged) }
        .filter { it.layoutInfo.isPlaced }

/** Every text and description a screen reader finds, without what a picture hides, which [placedNodes] has too. */
fun ImageComposeScene.heard(): List<String> = placedNodes(merged = true).flatMap { textsOf(it) + descriptionsOf(it) }

/**
 * The texts and descriptions this scene shows only in part: clipped by anything but a list the user can scroll,
 * squeezed to no size, outside [clearAcross] (the camera, side buttons), or a text cut short or broken inside a word.
 */
private fun ImageComposeScene.cutOff(clearAcross: ClosedFloatingPointRange<Float>): List<String> =
    placedNodes().flatMap { node ->
        val drawn = node.drawnBounds()
        // A list that scrolls up and down leaves a text a scroll away at its top and foot; any other cut is a cut.
        val lists = node.scrollers(SemanticsProperties.VerticalScrollAxisRange)
        val inView =
            lists.fold(drawn) { room, list ->
                val box = list.drawnBounds()
                Rect(room.left, max(room.top, box.top), room.right, min(room.bottom, box.bottom))
            }
        val shown = node.boundsInWindow
        val clear = shown.sameAs(inView) && shown.left >= clearAcross.start && shown.right <= clearAcross.endInclusive
        val whole =
            !drawn.isEmpty && (inView.isEmpty || clear) &&
                layoutsOf(node).none { it.cutShort() || breaksInsideAWord(it) }
        if (whole || node.onAPageAside() || node.inAShowcase()) emptyList() else textsOf(node) + descriptionsOf(node)
    }

/** Whether this node is in a `Showcase`'s screen, which its frame shows a part of at a time. */
private fun SemanticsNode.inAShowcase(): Boolean = generateSequence(parent) { it.parent }.any { it.tagged(SHOWCASE) }

/** Whether this node is on a page a pager keeps aside, wholly to one side of it; one a scroll down is not. */
private fun SemanticsNode.onAPageAside(): Boolean =
    scrollers(SemanticsProperties.HorizontalScrollAxisRange).any {
        val (node, pager) = drawnBounds() to it.drawnBounds()
        node.right <= pager.left || node.left >= pager.right
    }

/**
 * Where [content] draws, in [window], each node [first] picks and each [second] picks: two groups to compare, such as
 * a heading and the page beside it. Nodes on a page a pager keeps aside, out of view, are left out.
 */
fun whereDrawn(
    window: TestWindow,
    rtl: Boolean = false,
    fontScale: Float = 1f,
    asPage: Boolean = false,
    frames: Int = 0,
    content: @Composable () -> Unit,
    first: (SemanticsNode) -> Boolean,
    second: (SemanticsNode) -> Boolean,
): Pair<List<Rect>, List<Rect>> =
    whileInWindow(window, rtl, fontScale, asPage, frames, content = content) { it.whereDrawn(first, second) }

/** [whereDrawn] on a scene already on screen, such as in the `check` of `drawnWhole`. */
fun ImageComposeScene.whereDrawn(
    first: (SemanticsNode) -> Boolean,
    second: (SemanticsNode) -> Boolean,
): Pair<List<Rect>, List<Rect>> {
    val found =
        placedNodes().flatMap { node ->
            val at = node.drawnBounds()
            when {
                node.onAPageAside() -> emptyList()
                first(node) -> listOf(true to at)
                second(node) -> listOf(false to at)
                else -> emptyList()
            }
        }
    val (firsts, seconds) = found.partition { it.first }
    return firsts.map { it.second } to seconds.map { it.second }
}

/**
 * The texts [which] picks on the layer on top, such as a sheet, that no other stands before on their line, right to left
 * too, such as a value that fell to a line under its row's title. Those scrolled out of view count too.
 */
fun ImageComposeScene.startingALine(which: (String) -> Boolean): List<String> {
    val layers = placedNodes().filter { textsOf(it).isNotEmpty() && !it.onAPageAside() }.groupBy { it.layer() }
    val texts = layers.values.last().map { it to it.drawnBounds() }
    return texts
        .filter { (node, at) ->
            val isRtl = node.layoutInfo.layoutDirection == LayoutDirection.Rtl
            texts.none { (_, other) ->
                val isBefore = if (isRtl) other.left >= at.right else other.right <= at.left
                isBefore && other.top < at.bottom && at.top < other.bottom
            }
        }.flatMap { (node, _) -> textsOf(node).filter(which) }
}

/** The root of the layer this node is on: the page's, or a sheet's or a dialog's over it. */
private fun SemanticsNode.layer(): Int = generateSequence(this) { it.parent }.last().id

/** Whether this node carries the test tag [tag]. */
fun SemanticsNode.tagged(tag: String): Boolean = config.getOrNull(SemanticsProperties.TestTag) == tag

/** Whether this node scrolls up and down: what it holds is taller than its view. */
fun SemanticsNode.scrollsUpAndDown(): Boolean =
    (config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.maxValue?.invoke() ?: 0f) > 0f

/** The page on top: the largest node that scrolls up and down, or would with more in it. */
private fun ImageComposeScene.topPage(): SemanticsNode =
    placedNodes()
        .filter { SemanticsProperties.VerticalScrollAxisRange in it.config }
        .maxBy { it.size.width * it.size.height }

/** Scrolls the page on top by [px], as a finger would; draw frames after it to let it settle. */
fun ImageComposeScene.scrollPageBy(px: Float) = topPage().scrollDownBy(px)

/** The same of one list, such as a sheet's over a larger page. */
fun SemanticsNode.scrollDownBy(px: Float) {
    val _ = assertNotNull(config[SemanticsActions.ScrollBy].action).invoke(0f, px)
}

/** Scrolls the page on top to its foot; draw frames after it to let it settle. */
fun ImageComposeScene.scrollToFoot() = scrollPageBy(Float.MAX_VALUE)

/** How far the page on top is scrolled down, in px. */
fun ImageComposeScene.pageScroll(): Float = topPage().config[SemanticsProperties.VerticalScrollAxisRange].value()

/** The nodes around this one that scroll along [axis], such as a pager across or a page down, nearest first. */
fun SemanticsNode.scrollers(axis: SemanticsPropertyKey<ScrollAxisRange>): Sequence<SemanticsNode> =
    generateSequence(parent) { it.parent }.filter { axis in it.config }

/**
 * Where this node is drawn, unclipped by anything around it, at the scale it is drawn at, which [SemanticsNode.size]
 * leaves out: Compose's own unclippedBoundsInRoot is internal, and leaves it out too.
 */
private fun SemanticsNode.drawnBounds(): Rect {
    val laidOut = layoutInfo.coordinates
    val drawn = laidOut.findRootCoordinates().localBoundingBoxOf(laidOut, clipBounds = false)
    val scale = if (laidOut.size.width == 0) 1f else drawn.width / laidOut.size.width
    return Rect(positionInRoot, size.toSize() * scale)
}

/** Whether [other] lies within a pixel of this on every side. */
private fun Rect.sameAs(other: Rect) =
    abs(left - other.left) < 1 && abs(top - other.top) < 1 && abs(right - other.right) < 1 &&
        abs(bottom - other.bottom) < 1

/**
 * Whether a text ran out of lines, ended in an ellipsis or is a pixel wider than its box, or more than one taller. Not
 * `hasVisualOverflow`, which counts less: Material's time field is a pixel lower than its line, its digits whole.
 */
private fun TextLayoutResult.cutShort(): Boolean =
    multiParagraph.didExceedMaxLines || multiParagraph.height > size.height + 1 || isLineEllipsized(lineCount - 1) ||
        (0 until lineCount).any { getLineRight(it) - getLineLeft(it) >= size.width + 1 }

/** The layouts of the texts [node] draws, as drawn: a hidden passphrase's dots, a line's breaks. */
fun layoutsOf(node: SemanticsNode): List<TextLayoutResult> =
    mutableListOf<TextLayoutResult>().also { layouts ->
        val _ =
            node.config
                .getOrNull(SemanticsActions.GetTextLayoutResult)
                ?.action
                ?.invoke(layouts)
    }

/** What a screen reader says for [node] where it has no text, such as an icon's or a day square's name. */
fun descriptionsOf(node: SemanticsNode): List<String> =
    node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

/** Whether what a screen reader says for [node] starts with [start], as a day square's does with its date. */
fun isDescribedFrom(
    node: SemanticsNode,
    start: String,
): Boolean = descriptionsOf(node).any { it.startsWith(start) }

/** The digits of a time on either clock, as in "7:09 AM" and "16:32". */
val CLOCK_TIME = Regex("""\d+:\d\d""")

/** The texts [node] holds. */
fun textsOf(node: SemanticsNode): List<String> =
    node.config
        .getOrNull(SemanticsProperties.Text)
        .orEmpty()
        .map { it.text }

/** Every text [content] places in a phone-sized scene in the light theme, [frames] frames on, such as [SETTLING_FRAMES]. */
fun textsDrawn(
    frames: Int = 0,
    content: @Composable () -> Unit,
): List<String> = nodesDrawn(content = content, frames = frames, read = ::textsOf)

/** Every text of [content] that a screen reader takes for a heading. */
fun headingsDrawn(content: @Composable () -> Unit): List<String> =
    nodesDrawn(content = content) { if (SemanticsProperties.Heading in it.config) textsOf(it) else emptyList() }
