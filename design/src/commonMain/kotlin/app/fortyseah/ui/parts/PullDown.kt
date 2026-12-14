package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Velocity
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.LocalReduceMotion
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.theme.motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A page that pulls down to uncover a [strip] of quick settings, which wraps onto more lines at any width or text
 * size. [content] gets its [PullDownHandle]'s toggle. Given [onHinted], it dips once to show the strip, then calls it.
 */
@Composable
fun PullDown(
    strip: @Composable FlowRowScope.() -> Unit,
    modifier: Modifier = Modifier,
    onHinted: (() -> Unit)? = null,
    content: @Composable ColumnScope.(toggle: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val still = LocalReduceMotion.current
    val oneLine = with(LocalDensity.current) { Sizes.QuickStrip.toPx() }
    // The page rests closed (false) or open (true), pulled down by the strip's measured height (one line's until it is
    // measured). Its offset is how far down it is, in pixels.
    val state = remember { AnchoredDraggableState(false, anchorsAt(oneLine)) }
    val open by remember(state) { derivedStateOf { state.anchors.positionOf(true) } }
    val uncovered by remember(state) { derivedStateOf { state.offset > 0f } }
    val settling = motion(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())
    val fling = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = settling)
    if (onHinted != null) {
        LaunchedEffect(Unit) {
            if (!still) {
                delay(HINT_MILLIS)
                state.animateTo(true, settling)
                delay(HINT_MILLIS * 2)
                state.animateTo(false, settling)
            }
            onHinted()
        }
    }
    // Foundation's anchoredDraggable takes no part in nested scrolling (Material adds it inside its own sheets), so a
    // page that scrolls hands over what it does not use: up closes the strip first, down past the top opens it.
    val handOver =
        remember(state, fling) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ) = if (available.y < 0f && source == NestedScrollSource.UserInput) pull(available) else Offset.Zero

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ) = if (available.y > 0f && source == NestedScrollSource.UserInput) pull(available) else Offset.Zero

                // Only a release mid-pull is the strip's, settled as a direct drag is; at rest the fling is the page's.
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (state.offset == 0f || state.offset == open) return Velocity.Zero
                    state.anchoredDrag {
                        val drag =
                            object : ScrollScope {
                                override fun scrollBy(pixels: Float): Float {
                                    val from = state.offset
                                    dragTo((from + pixels).coerceIn(0f, open))
                                    return state.offset - from
                                }
                            }
                        with(fling) { drag.performFling(available.y) }
                    }
                    return Velocity(0f, available.y)
                }

                private fun pull(available: Offset) = Offset(0f, state.dispatchRawDelta(available.y))
            }
        }
    Column(
        modifier
            .fillMaxSize()
            .nestedScroll(handOver)
            .anchoredDraggable(
                state,
                Orientation.Vertical,
                flingBehavior = fling,
            ),
    ) {
        // Laid out even while closed, so the page knows how far down to come; hidden, it is neither read nor focused.
        FlowRow(
            // As tall as the page is pulled down, its content riding down with the page's top edge.
            Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val shown = state.offset.roundToInt()
                    layout(placeable.width, shown) { placeable.place(0, shown - placeable.height) }
                }.clipToBounds()
                .then(if (uncovered) Modifier else Modifier.clearAndSetSemantics {})
                .focusProperties { onEnter = { if (!uncovered) cancelFocusChange() } }
                .focusGroup()
                .graphicsLayer { alpha = (state.offset / open).coerceAtMost(1f) }
                .onSizeChanged { state.updateAnchors(anchorsAt(it.height.toFloat()), state.targetValue) }
                .fillMaxWidth()
                .heightIn(min = Sizes.QuickStrip)
                .padding(start = Space.Section, end = Space.Medium, top = Space.Small),
            horizontalArrangement = Arrangement.spacedBy(Space.Medium),
            verticalArrangement = Arrangement.spacedBy(Space.Small, Alignment.CenterVertically),
            itemVerticalAlignment = Alignment.CenterVertically,
            content = strip,
        )
        content { scope.launch { state.animateTo(state.offset < open / 2, settling) } }
    }
}

/** The handle along the top of a [PullDown]'s page, which opens or closes the strip; [description] is said aloud. */
@Composable
fun PullDownHandle(
    onClick: () -> Unit,
    description: String,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(Sizes.HandleArea)
            .press(onClick, description = description),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(Sizes.Handle).background(color(LocalPalette.current.border), CircleShape))
    }
}

/** Closed at the top, open [open] pixels down. */
private fun anchorsAt(open: Float) =
    DraggableAnchors {
        false at 0f
        true at open
    }

/** How long the strip's first-run hint waits before it opens; it then stays open twice as long. */
private const val HINT_MILLIS = 600L
