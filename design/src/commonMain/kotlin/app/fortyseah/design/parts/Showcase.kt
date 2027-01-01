package app.fortyseah.design.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.node.requireLayoutDirection
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import app.fortyseah.design.theme.movingSpec
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

/** The showcase a piece is drawn in, or null in the app itself. */
internal val LocalShowcase = staticCompositionLocalOf<ShowcaseState?> { null }

/** The sheet over a picture's page that a piece is on, or null for one on the page itself. */
private val LocalShowcasedSheet = staticCompositionLocalOf<Any?> { null }

/** A [sheet] over the page of a picture: while it is up the finger finds only what is on it, as the user would. */
@Composable
internal fun ShowcasedSheet(sheet: @Composable () -> Unit) {
    val showcase = LocalShowcase.current ?: return sheet()
    val own = remember { Any() }
    DisposableEffect(showcase) {
        showcase.sheets += own
        onDispose { showcase.sheets -= own }
    }
    CompositionLocalProvider(LocalShowcasedSheet provides own, content = sheet)
}

/**
 * Plays a [Showcase]: its finger, its waits and how close it looks. A wait counts drawn frames, only while [playing],
 * and nothing is begun while it is paused. When [still], for less motion, there is no wait and no finger.
 */
@Stable
class ShowcaseState internal constructor(
    val still: Boolean,
    private val moving: AnimationSpec<Float>,
    private val pointing: AnimationSpec<Offset>,
    private val dragging: AnimationSpec<Offset>,
    private val fading: AnimationSpec<Float>,
) {
    var playing by mutableStateOf(true)

    internal val pieces = mutableStateListOf<ShowcasedNode>()

    /** The sheets that are up, the top one last. */
    internal val sheets = mutableStateListOf<Any>()

    /** The whole screen, before it is made smaller. */
    internal var screen: LayoutCoordinates? by mutableStateOf(null)
    internal var frame by mutableStateOf(Size.Zero)

    private val closeness = Animatable(0f)
    private val middle = Animatable(0f)
    private val hand = Animatable(Offset.Zero, Offset.VectorConverter)
    private val handSeen = Animatable(0f)
    private val handDown = Animatable(0f)

    internal val finger: Offset get() = hand.value
    internal val fingerSeen: Float get() = handSeen.value
    internal val fingerDown: Float get() = handDown.value
    internal val fingerShows: Boolean get() = handSeen.value > 0f

    private val screenSize: Size get() = screen?.size?.toSize() ?: frame

    internal val scale: Float get() = lerp(frame.height / screenSize.height, 1f, closeness.value)

    /** Where the screen's top corner is drawn in the frame. From close, [middle] is in the frame's own middle. */
    internal val corner: Offset
        get() {
            val close = (frame.height / 2 - middle.value).coerceIn(frame.height - screenSize.height, 0f)
            return Offset((frame.width - screenSize.width * scale) / 2, close * closeness.value)
        }

    /** Waits [time] of play. */
    suspend fun rest(time: Duration) {
        if (still) return
        var left = time
        var last: Long? = null
        while (left > Duration.ZERO) {
            if (!playing) {
                untilPlaying()
                last = null
            }
            val frame = withFrameNanos { it }
            last?.let { left -= (frame - it).nanoseconds }
            last = frame
        }
        untilPlaying()
    }

    /** Moves to [target], beginning only while it plays: a pause lets a movement under way end, and holds the next. */
    private suspend fun <T, V : AnimationVector> Animatable<T, V>.moveTo(
        target: T,
        by: AnimationSpec<T>,
    ) {
        untilPlaying()
        animateTo(target, by)
    }

    private suspend fun untilPlaying() {
        snapshotFlow { playing }.first { it }
    }

    /**
     * Taps the piece a screen reader calls [name], or the word that opens the term [name], once it is there, at rest:
     * the [nth] of them from the top. The piece's own action runs.
     */
    suspend fun tap(
        name: String,
        nth: Int = 0,
    ) {
        val piece = find(name, nth)
        if (!still) {
            piece.bringIntoView()
            press(piece)
            // Paused while the finger moved: nothing new begins.
            untilPlaying()
        }
        piece.onTap()
        if (!still) handSeen.moveTo(0f, fading)
        untilPlaying()
    }

    /** Swipes on, to the next of what the piece called [name] shows. */
    suspend fun swipe(name: String) =
        drag(name) { place ->
            val ahead = if (requireLayoutDirection() == LayoutDirection.Rtl) place.width / 4 else -place.width / 4
            place.center - Offset(ahead, 0f) to place.center + Offset(ahead, 0f)
        }

    /** Pulls a page down by its handle, called [name]. */
    suspend fun pull(name: String) =
        drag(name) { it.center to it.center + Offset(0f, with(requireDensity()) { Sizes.QuickStrip.toPx() }) }

    /** Moves the finger the [way] that the piece called [name] goes, as its own action runs. */
    private suspend fun drag(
        name: String,
        way: ShowcasedNode.(Rect) -> Pair<Offset, Offset>,
    ) {
        val piece = find(name, 0)
        if (still) return piece.onTap()
        val (from, to) = piece.way(settled(piece))
        pointAt(from)
        handDown.moveTo(1f, fading)
        untilPlaying()
        piece.onTap()
        hand.animateTo(corner + to * scale, dragging)
        handDown.moveTo(0f, fading)
        handSeen.moveTo(0f, fading)
        untilPlaying()
    }

    /** Brings the finger to [place] on the screen. */
    private suspend fun pointAt(place: Offset) {
        if (!fingerShows) hand.snapTo(Offset(frame.width / 2, frame.height))
        handSeen.moveTo(1f, fading)
        hand.moveTo(corner + place * scale, pointing)
        rest(BEFORE_TAP)
    }

    private suspend fun press(piece: ShowcasedNode) {
        val place = settled(piece)
        pointAt(place.center)
        val press = PressInteraction.Press(place.center - place.topLeft)
        piece.source?.emit(press)
        handDown.moveTo(1f, fading)
        piece.source?.emit(PressInteraction.Release(press))
        handDown.moveTo(0f, fading)
    }

    /** Looks at the piece called [name] from close, at the size it has in the app: the [nth] from the top. */
    suspend fun closeOn(
        name: String,
        nth: Int = 0,
    ) {
        val piece = find(name, nth)
        piece.bringIntoView()
        val at = settled(piece).center.y
        if (closeness.value > 0f) middle.moveTo(at, moving) else middle.snapTo(at)
        closeness.moveTo(1f, moving)
        untilPlaying()
    }

    /** Looks at the whole screen. */
    suspend fun wide() {
        closeness.moveTo(0f, moving)
        untilPlaying()
    }

    /** Waits for the piece, and to play, without drawing a frame, so one that never comes costs nothing. */
    private suspend fun find(
        name: String,
        nth: Int,
    ): ShowcasedNode {
        // With no waits between the taps, what the last one opened takes a frame to be made and one to be laid out.
        if (still) repeat(2) { withFrameNanos {} }
        return snapshotFlow { named(name).getOrNull(nth).takeIf { playing } }.filterNotNull().first()
    }

    /** The place of [piece] on the screen, once it plays and no longer moves, such as on a sheet that rises. */
    private suspend fun settled(piece: ShowcasedNode): Rect {
        var last: Rect? = null
        while (true) {
            val now = screen?.let(piece::placeIn) ?: awaitCancellation()
            if (now == last && playing) return now
            untilPlaying()
            last = now
            withFrameNanos {}
        }
    }

    /** The pieces called [name], from the top, on the sheet that is up if one is. */
    internal fun named(name: String): List<ShowcasedNode> {
        val on = screen ?: return emptyList()
        return pieces
            .filter { it.name == name && it.sheet == sheets.lastOrNull() }
            .mapNotNull { piece -> piece.placeIn(on)?.let { piece to it.top } }
            .sortedBy { it.second }
            .map { it.first }
    }

    private companion object {
        /** The finger rests on a piece this long, so the eye is on it before anything changes. */
        val BEFORE_TAP = 200.milliseconds
    }
}

@Composable
fun rememberShowcase(): ShowcaseState {
    val scheme = MaterialTheme.motionScheme
    val still = LocalReduceMotion.current
    val moving = movingSpec()
    val pointing = motion(scheme.slowSpatialSpec<Offset>())
    // As a page that is pulled or swiped moves, so the finger stays on it.
    val dragging = motion(scheme.defaultSpatialSpec<Offset>())
    val fading = motion(scheme.fastEffectsSpec<Float>())
    return remember { ShowcaseState(still, moving, pointing, dragging, fading) }
}

/** Marks a [Showcase]'s frame, so a test of the page round it can leave out what the frame cuts off on purpose. */
const val SHOWCASE = "showcase"

/**
 * The app's own screen, [content], in a frame [state] plays it in. It takes no touch, so a swipe over it reaches the
 * page it is on; a screen reader and the keyboard pass it by; its sheets open inside. A [phoneTall] one is never low.
 */
@Composable
fun Showcase(
    state: ShowcaseState,
    phoneTall: Boolean = false,
    content: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(Corner.Card)
    Box(
        Modifier
            .widthIn(max = Sizes.Showcase)
            .fillMaxSize()
            .onPlaced { state.frame = it.size.toSize() }
            .sunken(shape, p.picture)
            .border(Sizes.Line, color(p.border), shape)
            .clearAndSetSemantics { testTag = SHOWCASE },
    ) {
        // Nothing is kept of what it did, so it begins afresh each time it is drawn.
        CompositionLocalProvider(LocalShowcase provides state, LocalSaveableStateRegistry provides null) {
            Box(
                Modifier
                    .screenOf(state, shape, phoneTall)
                    .then(KeepInFrame)
                    .consumeWindowInsets(WindowInsets.safeDrawing)
                    .focusProperties { onEnter = { cancelFocusChange() } }
                    .focusGroup(),
            ) { content() }
        }
        // Over the screen: it takes every touch from it and uses none, and shows the finger.
        Box(Modifier.matchParentSize().pointerInput(Unit) {}.fingerOf(state))
    }
}

/** Lays the screen out as in the app, then draws it as small and as far down as [state] looks at it. */
private fun Modifier.screenOf(
    state: ShowcaseState,
    shape: Shape,
    phoneTall: Boolean,
) = layout { screen, frame ->
    val width = frame.maxWidth
    val least = if (phoneTall) maxOf(frame.maxHeight, Sizes.ShowcasedScreen.roundToPx()) else frame.maxHeight
    val height = minOf(width * SCREEN_TALL, (frame.maxHeight / LEAST_SCALE).roundToInt()).coerceAtLeast(least)
    val placed = screen.measure(Constraints.fixed(width, height))
    layout(width, frame.maxHeight) {
        placed.placeWithLayer(0, 0) {
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = state.scale
            scaleY = state.scale
            translationX = state.corner.x
            translationY = state.corner.y
        }
    }
}.onPlaced { state.screen = it }.clip(shape)

@Composable
private fun Modifier.fingerOf(state: ShowcaseState): Modifier {
    val p = LocalPalette.current
    return drawBehind {
        if (!state.fingerShows) return@drawBehind
        val radius = Sizes.Finger.toPx() / 2 * lerp(1f, PRESSED, state.fingerDown)
        drawCircle(
            color(p.onPicture),
            radius,
            state.finger,
            lerp(LIFTED_INK, PRESSED_INK, state.fingerDown) * state.fingerSeen,
        )
        drawCircle(color(p.surface), radius, state.finger, state.fingerSeen, Stroke(Sizes.Mark.toPx()))
    }
}

/** A piece asks to be scrolled into view: the lists inside the picture answer, and the page it is on never does. */
private data object KeepInFrame : ModifierNodeElement<KeepInFrame.Node>() {
    class Node :
        Modifier.Node(),
        BringIntoViewModifierNode {
        override suspend fun bringIntoView(
            childCoordinates: LayoutCoordinates,
            boundsProvider: () -> Rect?,
        ) = Unit
    }

    override fun create() = Node()

    override fun update(node: Node) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "keepInFrame"
    }
}

/**
 * In a [Showcase], a piece its finger finds by [name] and taps by [onTap], in [area] of what this modifies, or in all
 * of it; in the app itself, nothing.
 */
internal fun Modifier.showcased(
    name: String?,
    source: MutableInteractionSource? = null,
    area: () -> Rect? = { null },
    onTap: () -> Unit,
): Modifier = if (name == null) this else this then ShowcasedElement(name, source, area, onTap)

private data class ShowcasedElement(
    val name: String,
    val source: MutableInteractionSource?,
    val area: () -> Rect?,
    val onTap: () -> Unit,
) : ModifierNodeElement<ShowcasedNode>() {
    override fun create() = ShowcasedNode(name, source, area, onTap)

    override fun update(node: ShowcasedNode) {
        node.name = name
        node.source = source
        node.area = area
        node.onTap = onTap
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "showcased"
    }
}

internal class ShowcasedNode(
    name: String,
    var source: MutableInteractionSource?,
    var area: () -> Rect?,
    var onTap: () -> Unit,
) : Modifier.Node(),
    CompositionLocalConsumerModifierNode,
    LayoutAwareModifierNode {
    var name by mutableStateOf(name)

    /** Read by who waits for it to be somewhere, as where that is is no state. */
    private var placed by mutableStateOf(false)
    private var showcase: ShowcaseState? = null

    /** The sheet it is on, if any. */
    var sheet: Any? = null
        private set

    override fun onPlaced(coordinates: LayoutCoordinates) {
        placed = true
    }

    // A picture gives its own state to all inside it once, so it never changes while this is attached.
    @Suppress("SuspiciousCompositionLocalModifierRead")
    override fun onAttach() {
        sheet = currentValueOf(LocalShowcasedSheet)
        showcase = currentValueOf(LocalShowcase)?.also { it.pieces += this }
    }

    override fun onDetach() {
        showcase?.pieces?.remove(this)
        showcase = null
        placed = false
    }

    /** Where it is on [screen] now, or null while it is not laid out. */
    fun placeIn(screen: LayoutCoordinates): Rect? {
        if (!placed || !isAttached || !screen.isAttached) return null
        val own = requireLayoutCoordinates()
        val part = area() ?: Rect(Offset.Zero, own.size.toSize())
        return part.translate(screen.localBoundingBoxOf(own, clipBounds = false).topLeft)
    }
}

/** How tall the screen in the picture is for its width, about as a phone's; in a taller frame it fills the frame. */
private const val SCREEN_TALL = 2

/** The smallest the whole screen is drawn; in a lower frame it is laid out lower, unless it has to be phone tall. */
private const val LEAST_SCALE = 0.6f

/** The finger while it is down: a little smaller, and darker. */
private const val PRESSED = 0.8f
private const val LIFTED_INK = 0.45f
private const val PRESSED_INK = 0.75f
