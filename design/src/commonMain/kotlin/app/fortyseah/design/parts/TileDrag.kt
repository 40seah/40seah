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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion

/** Where a held tile is let go. */
sealed interface Drop {
    /** On the tile with this [key], to take its place. */
    data class On(
        val key: String,
    ) : Drop

    data object Pin : Drop

    data object Remove : Drop
}

/** The tile he holds, if any, and what is under his finger. Compose has no grid whose items are dragged (ADR 0139). */
@Stable
class TileDrag internal constructor(
    private val feel: HapticFeedback,
    private val onDrop: (String, Drop) -> Unit,
) {
    private val places = mutableMapOf<Drop, LayoutCoordinates>()

    /** The key of the tile held. */
    var held: String? by mutableStateOf(null)
        private set

    /** Where the finger is in the window, and where on the tile it took hold. */
    private var finger by mutableStateOf(Offset.Zero)
    private var grip = Offset.Zero

    /** What the tile held would be dropped on. */
    val over: Drop? by derivedStateOf {
        val at = finger
        held?.let { key ->
            // The places to drop on lie over the page, so they come first.
            places.entries
                .filter { (drop, place) -> drop != Drop.On(key) && place.isAttached && at in place.boundsInRoot() }
                .minByOrNull { it.key is Drop.On }
                ?.key
        }
    }

    internal fun placed(
        drop: Drop,
        at: LayoutCoordinates,
    ) {
        places[drop] = at
    }

    internal fun lift(
        key: String,
        at: Offset,
    ) {
        grip = at
        moveTo(key, at)
        held = key
        feel.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** The finger is [at] a point of the tile [key], where the page has it. */
    internal fun moveTo(
        key: String,
        at: Offset,
    ) {
        places[Drop.On(key)]?.let { finger = it.positionInRoot() + at }
    }

    /** How far the tile held is from its place on the page. */
    internal fun offset(): Offset =
        held?.let { places[Drop.On(it)] }?.takeIf { it.isAttached }?.let { finger - it.positionInRoot() - grip }
            ?: Offset.Zero

    internal fun drop() {
        val key = held ?: return
        val on = over
        held = null
        if (on != null) onDrop(key, on)
    }

    internal fun letGo() {
        held = null
    }

    /** How far the page scrolls for a finger at the edge of [page]: less than nothing at its top. */
    internal fun pull(
        page: Rect,
        edge: Float,
    ): Float =
        when {
            over is Drop.Pin || over is Drop.Remove -> 0f
            finger.y < page.top + edge -> -(page.top + edge - finger.y).coerceAtMost(edge) / edge
            finger.y > page.bottom - edge -> (finger.y - page.bottom + edge).coerceAtMost(edge) / edge
            else -> 0f
        }
}

@Composable
fun rememberTileDrag(onDrop: (key: String, on: Drop) -> Unit): TileDrag {
    val feel = LocalHapticFeedback.current
    val latest by rememberUpdatedState(onDrop)
    return remember(feel) { TileDrag(feel) { key, on -> latest(key, on) } }
}

/** Lets the tile [key] be held and dragged by [drag], in its color while it is over something to drop on. */
fun Modifier.heldBy(
    drag: TileDrag,
    key: String,
): Modifier =
    onPlaced { drag.placed(Drop.On(key), it) }
        .zIndex(if (drag.held == key) 1f else 0f)
        .pointerInput(drag, key) {
            detectDragGesturesAfterLongPress(
                onDragStart = { drag.lift(key, it) },
                onDragEnd = drag::drop,
                onDragCancel = drag::letGo,
            ) { change, _ ->
                change.consume()
                drag.moveTo(key, change.position)
            }
        }.graphicsLayer {
            if (drag.held == key) {
                val offset = drag.offset()
                translationX = offset.x
                translationY = offset.y
                scaleX = LIFTED
                scaleY = LIFTED
            }
        }

/** Scrolls [page] while a tile is held at the top or the foot of what shows of it. */
fun Modifier.scrollsFor(
    drag: TileDrag,
    page: ScrollState,
): Modifier =
    composed {
        var bounds by remember { mutableStateOf(Rect.Zero) }
        val edge = with(LocalDensity.current) { Sizes.ScrollEdge.toPx() }
        LaunchedEffect(drag.held) {
            while (drag.held != null) {
                withFrameNanos {}
                val pull = drag.pull(bounds, edge)
                if (pull != 0f) page.scrollBy(pull * edge * PULL_A_FRAME)
            }
        }
        onGloballyPositioned { bounds = it.boundsInRoot() }
    }

/** The two places that rise at the foot of the page while a tile is held: one keeps it at the top, one removes it. */
@Composable
fun DropTargets(
    drag: TileDrag,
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
            DropTarget(drag, Drop.Pin, LineIcon.TACK, pin)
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
        OneLine(label, MaterialTheme.typography.labelSmall, ink)
    }
}

/** How much larger a held tile is. */
private const val LIFTED = 1.06f

/** The share of [Sizes.ScrollEdge] the page scrolls in a frame, with the finger at its very edge. */
private const val PULL_A_FRAME = 0.12f
