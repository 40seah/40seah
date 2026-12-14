package app.fortyseah.ui.parts

import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A page that pulls down to uncover a [strip] of quick settings above it, so the page itself stays clear. [content]
 * gets the toggle its [PullDownHandle] calls. With [hint] it dips once to show the strip, then calls [onHinted].
 */
@Composable
fun PullDown(
    strip: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    hint: Boolean = false,
    onHinted: () -> Unit = {},
    content: @Composable ColumnScope.(toggle: () -> Unit) -> Unit,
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
    val uncovered by remember(state) { derivedStateOf { state.offset > 0f } }
    val settling = if (still) snap() else AnchoredDraggableDefaults.SnapAnimationSpec
    if (hint) {
        LaunchedEffect(Unit) {
            if (!still) {
                delay(HINT_MILLIS)
                state.animateTo(true)
                delay(HINT_MILLIS * 2)
                state.animateTo(false)
            }
            onHinted()
        }
    }
    Column(
        modifier.fillMaxSize().anchoredDraggable(
            state,
            Orientation.Vertical,
            flingBehavior = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = settling),
        ),
    ) {
        if (uncovered) {
            Row(
                // As tall as the page is pulled down, its content riding down with the page's top edge.
                Modifier
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val shown = state.offset.roundToInt()
                        layout(placeable.width, shown) { placeable.place(0, shown - placeable.height) }
                    }.clipToBounds()
                    .graphicsLayer { alpha = state.offset / height }
                    .fillMaxWidth()
                    .height(Sizes.QuickStrip)
                    .padding(start = Space.Section, end = Space.Medium, top = Space.Small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.Medium),
                content = strip,
            )
        }
        content { scope.launch { state.animateTo(state.offset < height / 2, settling) } }
    }
}

/** The handle along the top of a [PullDown]'s page; tapping it opens or closes the strip. [description] is said aloud. */
@Composable
fun PullDownHandle(
    onClick: () -> Unit,
    description: String,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(Sizes.HandleArea)
            .press(onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(Sizes.Handle).background(color(LocalPalette.current.border), CircleShape))
    }
}

/** How long the strip's first-run hint waits, and then half as long as it stays open. */
private const val HINT_MILLIS = 600L
