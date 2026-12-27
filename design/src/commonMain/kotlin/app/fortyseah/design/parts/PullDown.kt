package app.fortyseah.design.parts

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A page that pulls down to uncover a [strip] of quick settings. [content] gets the toggle its [PullDownHandle] calls,
 * and how many pixels it is down, to read in layout. Given [onHinted], it dips once to show the strip, then calls it.
 */
@Composable
fun PullDown(
    strip: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    onHinted: (() -> Unit)? = null,
    content: @Composable ColumnScope.(toggle: () -> Unit, pulled: () -> Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val still = LocalReduceMotion.current
    val height = with(LocalDensity.current) { Sizes.QuickStrip.toPx() }
    // The page rests closed (false) or open (true), pulled down by the strip's height. Its offset is how far down it
    // is, in pixels. Let go, it goes the way of a flick, or else to the nearer of the two.
    val state =
        remember(height) {
            AnchoredDraggableState(
                false,
                DraggableAnchors {
                    false at 0f
                    true at height
                },
            )
        }
    // The spring that closes it goes a little past its end.
    val pulled = remember(state) { { state.offset.roundToInt().coerceAtLeast(0) } }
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
        remember(state, fling, height) {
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
                    if (state.offset == 0f || state.offset == height) return Velocity.Zero
                    state.anchoredDrag {
                        val drag =
                            object : ScrollScope {
                                override fun scrollBy(pixels: Float): Float {
                                    val from = state.offset
                                    dragTo((from + pixels).coerceIn(0f, height))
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
        if (uncovered) {
            Row(
                // As tall as the page is pulled down, its content riding down with the page's top edge.
                Modifier
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val shown = pulled()
                        layout(placeable.width, shown) { placeable.place(0, shown - placeable.height) }
                    }.clipToBounds()
                    .graphicsLayer { alpha = state.offset / height }
                    .fillMaxWidth()
                    .height(Sizes.QuickStrip)
                    .padding(start = Space.Medium, end = Space.Medium, top = Space.Small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Medium),
                content = strip,
            )
        }
        content({ scope.launch { state.animateTo(state.offset < height / 2, settling) } }, pulled)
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

/** How long the strip's first-run hint waits before it opens; it then stays open twice as long. */
private const val HINT_MILLIS = 600L
