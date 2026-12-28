package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A page that pulls down to uncover a [strip], its handle named [options] aloud and placed by [content], which gets the
 * pixels it is down, for layout. Given [onHinted], it opens once, unless touched first, and calls it once she saw it.
 */
@Composable
fun PullDown(
    options: String,
    strip: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    onHinted: (() -> Unit)? = null,
    content: @Composable ColumnScope.(handle: @Composable () -> Unit, pulled: () -> Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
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
    val settling = motion(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())
    val fling = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = settling)
    var touched by remember { mutableStateOf(false) }
    if (onHinted != null) {
        // A touch ends it: an open strip stays, and one she has not seen waits for her to open it, or another visit.
        LaunchedEffect(touched) {
            if (touched) {
                // Outside this effect, which ends, and its animations with it, as soon as an app hears onHinted.
                scope.launch { state.animateTo(state.targetValue, settling) }
                snapshotFlow { state.currentValue }.first { it }
            } else {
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
            .pointerInput(Unit) {
                awaitPointerEventScope { awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial) }
                touched = true
            }.nestedScroll(handOver)
            .anchoredDraggable(
                state,
                Orientation.Vertical,
                flingBehavior = fling,
            ),
    ) {
        Row(
            // As tall as the page is pulled down, its content riding down with the page's top edge. Closed, it is only
            // not placed, out of all reach, so that a window opened from it, such as a date picker, stays.
            Modifier
                .focusProperties { canFocus = pulled() > 0 }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val shown = pulled()
                    layout(placeable.width, shown) { if (shown > 0) placeable.place(0, shown - placeable.height) }
                }.clipToBounds()
                .graphicsLayer { alpha = state.offset / height }
                .fillMaxWidth()
                .height(Sizes.QuickStrip)
                .padding(start = Space.Medium, end = Space.Medium, top = Space.Small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Medium),
            content = strip,
        )
        content(
            {
                // Nearer open than closed, for a screen reader or a key as it moves; a finger only catches it then.
                val open = state.currentValue
                PullDownHandle(options, open) {
                    touched = true
                    scope.launch { state.animateTo(!open, settling) }
                }
            },
            pulled,
        )
    }
}

/**
 * The handle along the top of a [PullDown]'s page. Not Material's `DragHandle`, whose own margins are taller than
 * [Sizes.HandleArea], and whose own words a screen reader would say beside [description].
 */
@Composable
private fun PullDownHandle(
    description: String,
    open: Boolean,
    onClick: () -> Unit,
) = Box(
    Modifier
        .fillMaxWidth()
        .height(Sizes.HandleArea)
        .folds(Fold(open, onClick))
        .press(onClick, description = description),
    contentAlignment = Alignment.Center,
) {
    Box(Modifier.size(Sizes.Handle).background(color(LocalPalette.current.textMuted), CircleShape))
}

/** How long the strip's first-run hint waits before it opens; it then stays open twice as long. */
private const val HINT_MILLIS = 600L
