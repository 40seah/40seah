package app.fortyseah.design.parts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion

/** Where a held tile is let go. */
sealed interface Drop {
    /** In the place where the tile with this [key] stood when it was lifted. */
    data class On(
        val key: String,
    ) : Drop

    data object Pin : Drop

    data object Remove : Drop
}

/**
 * The tile held, if any, and where it would land: the others make way for it at once, in the order the drop gives.
 * Compose has no grid whose items are dragged (ADR 0149).
 */
@Stable
class TileDrag internal constructor(
    private val feel: HapticFeedback,
    /**
     * How far the finger goes, in pixels, before the page scrolls and the pin and the bin, which rise under it, count.
     */
    private val reach: Float,
    private val onDrop: (String, Drop) -> Unit,
) {
    /** The pin and the bin, where they are drawn. */
    private val targets = mutableMapOf<Drop, LayoutCoordinates>()

    /** Each tile where it is drawn, which for the one held is under the finger and not in its place. */
    private val drawn = mutableMapOf<String, LayoutCoordinates>()

    /** The grid as it is drawn, and as it will stand once its tiles have glided. */
    internal var grid: LayoutCoordinates? = null
    internal var gridAhead: LayoutCoordinates? = null

    /** The place of each tile in [gridAhead]. */
    internal val places = mutableMapOf<String, LayoutCoordinates>()

    /** The keys of the tiles as they stand now, and as they stood when one was lifted. */
    internal var order = emptyList<String>()
    private var stood = emptyList<String>()

    /** The key of the tile held. */
    var held: String? by mutableStateOf(null)
        private set

    /** What the tile held would be dropped on; null while it would go back to where it was lifted from. */
    var over: Drop? by mutableStateOf(null)
        private set

    /** Where the finger is in the window, and where on the tile it took hold. */
    private var finger by mutableStateOf(Offset.Zero)
    private var grip = Offset.Zero

    /** Where on the grid the finger was at the last [look]. */
    private var lookedAt: Offset? = null

    /** How many fingers are on the page. */
    internal var fingers = 0

    private var liftedAt = Offset.Zero
    private var hasMoved = false

    internal fun placed(
        drop: Drop,
        at: LayoutCoordinates,
    ) {
        targets[drop] = at
    }

    internal fun drawn(
        key: String,
        at: LayoutCoordinates,
    ) {
        drawn[key] = at
    }

    /**
     * Sees what the finger is over. A tile makes way once the finger comes onto it from elsewhere, and not when it
     * glides under one that rests, or the two would change places without end.
     */
    internal fun look() {
        val key = held ?: return
        val target = targets.entries.firstOrNull { (_, at) -> at.isAttached && finger in at.boundsInRoot() }?.key
        if (hasMoved && target != null) {
            over = target
            lookedAt = null
            return
        }
        val at = grid?.takeIf { it.isAttached }?.let { finger - it.positionInRoot() }
        val tile = at?.let(::tileAt)
        val isNew = tile != null && tile != key && tile != lookedAt?.let(::tileAt)
        over =
            if (isNew) {
                stood.getOrNull(order.indexOf(tile))?.takeIf { it != key }?.let(Drop::On)
            } else {
                over as? Drop.On
            }
        lookedAt = at
    }

    /** The tile whose place is [at] a point of the grid, wherever it is on its way there. */
    private fun tileAt(at: Offset): String? =
        gridAhead?.let { grid ->
            order.firstOrNull { key ->
                places[key]?.takeIf { it.isAttached }?.let {
                    Rect(grid.localPositionOf(it, Offset.Zero), it.size.toSize()).contains(at)
                } == true
            }
        }

    /** Only by the one finger on the page: another that rests on it could still open something. */
    internal fun lift(
        key: String,
        at: Offset,
    ) {
        if (held != null || fingers > 1) return
        held = key
        stood = order
        lookedAt = null
        grip = at
        drawn[key]?.let { liftedAt = it.localToRoot(at) }
        hasMoved = false
        moveTo(key, at)
        feel.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** The finger is [at] a point of the tile [key] as it is drawn. */
    internal fun moveTo(
        key: String,
        at: Offset,
    ) {
        if (key != held) return
        drawn[key]?.let { finger = it.localToRoot(at) }
        if ((finger - liftedAt).getDistance() > reach) hasMoved = true
    }

    /** How far the tile held is drawn from its [place] on the page. */
    internal fun offset(place: LayoutCoordinates): IntOffset = (finger - place.positionInRoot() - grip).round()

    internal fun drop(key: String) {
        if (key != held) return
        // The finger may have moved since the last frame looked.
        look()
        val on = over
        letGo(key)
        if (on != null) onDrop(key, on)
    }

    internal fun letGo(key: String) {
        if (key != held) return
        held = null
        over = null
    }

    /** How far the page scrolls for a finger at the edge of [page]: less than nothing at its top. */
    internal fun pull(
        page: Rect,
        edge: Float,
    ): Float =
        when {
            !hasMoved || over == Drop.Pin || over == Drop.Remove -> 0f
            finger.y < page.top + edge -> -(page.top + edge - finger.y).coerceAtMost(edge) / edge
            finger.y > page.bottom - edge -> (finger.y - page.bottom + edge).coerceAtMost(edge) / edge
            else -> 0f
        }
}

@Composable
fun rememberTileDrag(onDrop: (key: String, on: Drop) -> Unit): TileDrag {
    val feel = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onDrop)
    val reach = with(LocalDensity.current) { Sizes.DropTarget.toPx() / 2 }
    return remember(feel, reach) { TileDrag(feel, reach) { key, on -> latest(key, on) } }
}

/**
 * Lets the tile [key] of this [shape] be held and dragged by [drag], and tapped where [onTap] has a name and an act. A
 * screen reader hears it as one.
 */
fun Modifier.heldBy(
    drag: TileDrag,
    key: String,
    shape: Shape,
    onTap: Pair<String, () -> Unit>?,
): Modifier =
    zIndex(if (drag.held == key) 1f else 0f)
        .layout { measurable, constraints ->
            val tile = measurable.measure(constraints)
            layout(tile.width, tile.height) {
                // Placed again whenever its place moves, so it keeps to the finger as that glides or the page scrolls.
                val place = coordinates.takeIf { drag.held == key && !isLookingAhead }
                tile.place(place?.let(drag::offset) ?: IntOffset.Zero)
            }
        }.graphicsLayer {
            this.shape = shape
            clip = true
            if (drag.held == key) {
                scaleX = LIFTED
                scaleY = LIFTED
            }
        }.onPlaced { drag.drawn(key, it) }
        // A hold is no tap, and does not stay pressed.
        .press(onTap?.second, label = onTap?.first, enabled = drag.held != key)
        .semantics(mergeDescendants = true) {}
        // Inside the tap, so that a hold takes the finger from it.
        .pointerInput(drag, key) {
            detectDragGesturesAfterLongPress(
                onDragStart = { drag.lift(key, it) },
                onDragEnd = { drag.drop(key) },
                onDragCancel = { drag.letGo(key) },
            ) { change, _ ->
                change.consume()
                drag.moveTo(key, change.position)
            }
        }

/**
 * Makes [page] the one whose tiles are held: it scrolls while one is at the top or the foot of what shows of it, and
 * no other finger does anything on it meanwhile.
 */
fun Modifier.scrollsFor(
    drag: TileDrag,
    page: ScrollState,
): Modifier =
    composed {
        var bounds by remember { mutableStateOf(Rect.Zero) }
        val edge = with(LocalDensity.current) { Sizes.ScrollEdge.toPx() }
        LaunchedEffect(drag.held) {
            while (drag.held != null) {
                // Within the frame and before it is laid out, so that the tiles stand in the order it goes by.
                withFrameNanos { drag.look() }
                val pull = drag.pull(bounds, edge)
                if (pull != 0f) page.scrollBy(pull * edge * PULL_A_FRAME)
            }
        }
        onGloballyPositioned { bounds = it.boundsInRoot() }.pointerInput(drag) {
            awaitPointerEventScope {
                while (true) {
                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                    drag.fingers = changes.count { it.pressed }
                    if (drag.held != null) changes.filter { it.changedToDown() }.forEach { it.consume() }
                }
            }
        }
    }

/**
 * The two places that rise at the foot of the page while a tile is held: one that pins it, or lets one that [isPinned]
 * go, and one that removes it.
 */
@Composable
fun DropTargets(
    drag: TileDrag,
    isPinned: Boolean,
    pin: String,
    remove: String,
    modifier: Modifier = Modifier,
) {
    val rising = motion(MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>())
    val fading = motion(MaterialTheme.motionScheme.defaultEffectsSpec<Float>())
    AnimatedVisibility(
        drag.held != null,
        modifier,
        enter = slideInVertically(rising) { it } + fadeIn(fading),
        exit = slideOutVertically(rising) { it } + fadeOut(fading),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = Space.Large),
            Arrangement.spacedBy(Space.End, Alignment.CenterHorizontally),
        ) {
            DropTarget(drag, Drop.Pin, if (isPinned) LineIcon.CLOCK else LineIcon.TACK, pin)
            DropTarget(drag, Drop.Remove, LineIcon.TRASH, remove)
        }
    }
}

@Composable
private fun DropTarget(
    drag: TileDrag,
    drop: Drop,
    icon: LineIcon,
    label: String,
) {
    val p = LocalPalette.current
    val isOver = drag.over == drop
    val ink = color(if (isOver) p.onAccent else p.text)
    Column(
        Modifier
            .size(Sizes.DropTarget)
            .onPlaced { drag.placed(drop, it) }
            .raised(CircleShape)
            .background(color(if (isOver) p.accent else p.surface))
            .border(Sizes.Outline, color(if (isOver) p.accent else p.border), CircleShape)
            .padding(horizontal = Space.Small),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        LineIconView(icon, ink, size = Sizes.ToolbarIcon)
        // The circle does not grow with the text.
        CapFontScale(1f) { WholeWords(label, MaterialTheme.typography.labelSmall, ink) }
    }
}

/** How much larger a held tile is. */
private const val LIFTED = 1.06f

/** The share of [Sizes.ScrollEdge] the page scrolls in a frame, with the finger at its very edge. */
private const val PULL_A_FRAME = 0.12f
