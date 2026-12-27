package app.fortyseah.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.Note
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.cancel
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestInsets
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.nodeNamed
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapOn
import app.fortyseah.screenkit.touch
import app.fortyseah.screenkit.whileComposed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The shared bottom sheet on a phone with a status bar. */
class BottomSheetTest : ScreenshotTests() {
    @Test
    fun aSheetPulledToTheTopStopsBelowTheStatusBarAndStillTakesTaps() {
        // Under the bar Material pads the sheet by it, so the sheet grows as it settles there; Material 1.5 then never
        // ends the settle and takes every tap in the sheet as the start of a drag.
        val phone = TestWindow.PHONE
        val density = Density(1f)
        val bar = 40.dp
        val tall = "A line of a card taller than the phone. ".repeat(60)
        var closed = false
        whileComposed(
            density = density,
            insets = TestInsets(statusBar = bar),
            content = { BottomSheet({ closed = true }, "Title") { Note(tall) } },
        ) { scene ->
            val from = Offset(phone.width / 2f, phone.height - 150f)
            var time = scene.settle(scene.touch(from, Offset(0f, -60f), 10, scene.settle(0)))
            val sheet = scene.placedNodes().single { SemanticsProperties.PaneTitle in it.config }
            assertEquals(with(density) { bar.toPx() }, sheet.boundsInRoot.top)
            val close = scene.nodeNamed(string(Res.string.cancel))
            time = scene.tapOn(close, time)
            scene.settle(time)
        }
        assertTrue(closed, "Close lowers the sheet")
    }
}
