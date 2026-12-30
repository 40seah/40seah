package app.fortyseah.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.pulsing
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.whileComposed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What swells a few times to be looked at. */
class PulsingTest {
    /** How wide a square of 100 is drawn in each frame before it pulses, and then in each after. */
    private fun widths(still: Boolean): Pair<List<Float>, List<Float>> {
        var on by mutableStateOf(false)
        return whileComposed(
            content = {
                FortySeahTheme(dark = false) {
                    CompositionLocalProvider(LocalReduceMotion provides still) {
                        // With room to swell: what is outside the scene is cut from its bounds.
                        Box(Modifier.padding(50.dp)) {
                            Box(Modifier.pulsing(on).semantics { contentDescription = SQUARE }.size(100.dp))
                        }
                    }
                }
            },
        ) { scene ->
            var time = 0L

            fun drawn() =
                List(SETTLING_FRAMES) {
                    time = scene.settle(time, frames = 1)
                    scene.nodeNamed(SQUARE).boundsInWindow.width
                }
            val before = drawn()
            on = true
            before to drawn()
        }
    }

    @Test
    fun itSwellsThreeTimesOnceItIsOnAndRests() {
        val (before, after) = widths(still = false)
        assertEquals(listOf(100f), before.distinct())
        assertEquals(3, after.zipWithNext().count { (one, next) -> one <= 104f && next > 104f }, "$after")
        assertEquals(100f, after.last(), 0.1f)
        assertTrue(after.max() < 110f, "$after")
    }

    @Test
    fun withLessMotionItStandsStill() = assertEquals(listOf(100f), widths(still = true).second.distinct())

    private companion object {
        const val SQUARE = "Square"
    }
}
