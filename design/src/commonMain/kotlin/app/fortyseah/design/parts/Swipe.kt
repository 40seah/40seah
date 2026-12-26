package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import kotlinx.coroutines.launch

/** One way a [SwipeRow] answers: its [name], the [fill] and [ink] it shows under the row, and what it does. */
class SwipeAction(
    val name: String,
    val fill: Int,
    val ink: Int,
    val onSwipe: () -> Unit,
)

/**
 * A row that answers when swiped: toward the end of the line (right in English, left in Hebrew and Yiddish) it does
 * [toEnd], toward the start [toStart]. [row] gets the modifier that sets it on the card and names both aloud.
 */
@Composable
fun SwipeRow(
    toEnd: SwipeAction,
    toStart: SwipeAction,
    row: @Composable (Modifier) -> Unit,
) {
    // Material's own swipe, as people know it from the phone's other apps, with its own settings: a flick answers,
    // and so does a row let go past half its width, or past 56 dp while still moving.
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            // The answer's color and name show where the row has moved away from: the start of the line for [toEnd].
            val towardEnd = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val action = if (towardEnd) toEnd else toStart
            if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(Modifier.fillMaxSize().background(color(action.fill))) {
                    Text(
                        action.name,
                        color = color(action.ink),
                        style = MaterialTheme.typography.labelLarge,
                        modifier =
                            Modifier
                                .align(if (towardEnd) Alignment.CenterStart else Alignment.CenterEnd)
                                .padding(horizontal = Space.Page),
                    )
                }
            }
        },
        onDismiss = { direction ->
            (if (direction == SwipeToDismissBoxValue.StartToEnd) toEnd else toStart).onSwipe()
            // The row never stays swiped away: an answer takes it off the list, or waits to be confirmed.
            scope.launch { state.reset() }
        },
    ) {
        // The row on the card's own white, sliding over the color of the answer it would give.
        row(
            Modifier.background(color(LocalPalette.current.surface)).semantics {
                customActions =
                    listOf(toEnd, toStart).map {
                        CustomAccessibilityAction(it.name) {
                            it.onSwipe()
                            true
                        }
                    }
            },
        )
    }
}
