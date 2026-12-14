package app.fortyseah.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.ui.model.AutoSave
import kotlin.test.Test
import kotlin.test.assertEquals

/** The auto-save countdown runs on frame time, so the test clock, like the phone's, moves it. */
@OptIn(ExperimentalTestApi::class)
class EntryCountdownTest {
    @Test
    fun anEntrySavesItselfWhenItsCountdownEnds() =
        runDesktopComposeUiTest {
            val clock = TestClock(afterTheCycle)
            val store = freshStore(clock).apply { add(sampleCycle()) }
            val model = modelInBrooklyn(store, clock)
            val before = store.entries.active().size
            mainClock.autoAdvance = false
            setContent { App(model, dark = false) }
            onNode(recordButton(EntryType.SIGHTING)).performClick()
            mainClock.advanceTimeBy(AutoSave.DEFAULT.inWholeMilliseconds - SECOND)
            assertEquals(before, store.entries.active().size)
            mainClock.advanceTimeBy(2 * SECOND)
            assertEquals(before + 1, store.entries.active().size)
        }

    private companion object {
        const val SECOND = 1000L
    }
}
