package app.fortyseah.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.screenkit.advance
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.TestClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The moment the screens are drawn by. No delay here waits in real time. */
@OptIn(ExperimentalCoroutinesApi::class)
class NowTest {
    private val clock = TestClock(Instant.parse("2026-12-01T12:00:20Z"))
    private val waits = UnconfinedTestDispatcher()
    private val start = clock.time
    private var inFront by mutableStateOf(true)
    private var revision by mutableIntStateOf(0)
    private var shown = start

    /** Draws by the clock, and hands [then] a way to let time pass and draw again. */
    private fun drawing(then: (pass: (Duration) -> Unit) -> Unit) =
        whileComposed(waits = waits, content = { shown = rememberNow(inFront, revision, clock::now) }) { scene ->
            var time = scene.settle(0)
            then { by ->
                clock.advance(by)
                waits.advance(by)
                time = scene.settle(time)
            }
        }

    @Test
    fun theClockIsReadAgainAsEachMinuteStarts() =
        drawing { pass ->
            pass(39.seconds)
            assertEquals(start, shown)
            pass(1.seconds)
            assertEquals(start + 40.seconds, shown)
            pass(1.minutes)
            assertEquals(start + 100.seconds, shown)
        }

    @Test
    fun inTheBackgroundTheClockStopsAndCatchesUpOnceBack() =
        drawing { pass ->
            inFront = false
            pass(Duration.ZERO)
            pass(5.minutes)
            assertEquals(start, shown)
            inFront = true
            pass(Duration.ZERO)
            assertEquals(start + 5.minutes, shown)
        }

    @Test
    fun aChangeIsShownFromItsOwnMomentAndNotFromTheLastMinute() =
        drawing { pass ->
            pass(30.seconds)
            assertEquals(start, shown)
            revision++
            pass(Duration.ZERO)
            assertEquals(start + 30.seconds, shown)
        }
}
