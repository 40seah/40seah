package app.fortyseah.design.parts

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * A page of one scroll level: [top], then [above], [middle] and [below], centered under it. [middle] gets the height
 * the rest leave, but at least [floor], so the page scrolls only while [middle] is at its floor.
 */
@Composable
fun FillOrScroll(
    floor: Dp,
    above: @Composable () -> Unit,
    below: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    top: @Composable () -> Unit = {},
    middle: @Composable () -> Unit,
) = BoxWithConstraints(modifier) {
    val room = constraints.maxHeight
    // Not a scrolling Column: once the rest overflow, its weighted child gets no height, and a least height on that
    // child is clamped back to none.
    Layout(listOf(top, above, middle, below), Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        (tops, aboves, middles, belows),
        constraints,
        ->
        val loose = Constraints(maxWidth = constraints.maxWidth)
        val (head, over, under) = listOf(tops, aboves, belows).map { slot -> slot.map { it.measure(loose) } }
        val rest = listOf(head, over, under).sumOf { it.tall() }
        val given = maxOf(floor.roundToPx(), room - rest)
        val fill = middles.map { it.measure(loose.copy(maxHeight = given)) }
        val group = listOf(over, fill, under).sumOf { it.tall() }
        val height = maxOf(room, head.tall() + group)
        layout(constraints.maxWidth, height) {
            var y = 0
            val place = { slot: List<Placeable> ->
                slot.forEach {
                    it.place(Alignment.CenterHorizontally.align(it.width, constraints.maxWidth, layoutDirection), y)
                    y += it.height
                }
            }
            place(head)
            y += Alignment.CenterVertically.align(group, height - y)
            listOf(over, fill, under).forEach(place)
        }
    }
}

/** Scrolls the page to this once [shown], as what is above may leave it no room. */
@Composable
fun Modifier.inView(shown: Boolean = true): Modifier {
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(shown) {
        if (!shown) return@LaunchedEffect
        // It is placed by the second frame.
        repeat(2) { withFrameNanos {} }
        place.bringIntoView()
    }
    return bringIntoViewRequester(place)
}

private fun List<Placeable>.tall() = sumOf { it.height }
