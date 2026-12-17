package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.parts.SaveFileButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.export_save
import kotlin.test.Test
import kotlin.test.assertEquals

/** Save tapped, with a platform that writes the file or one that does not, such as when the person cancels. */
class SaveFileButtonTest : ScreenshotTests() {
    @Test
    fun onlyASavedFileRunsTheStepAfterSaving() {
        val label = string(Res.string.export_save)
        listOf(true, false).forEach { written ->
            var after = 0
            val button =
                @Composable {
                    SaveFileButton(label, { "synthetic" to ByteArray(0) }, { _, _, done -> done(written) }) { after++ }
                }
            val center =
                nodesDrawn(content = button) { node ->
                    listOfNotNull(node.boundsInRoot.center.takeIf { textsOf(node) == listOf(label) })
                }.single()
            themed("save-file-$written", tap = DpOffset(center.x.dp, center.y.dp), content = button)
            assertEquals(if (written) 1 else 0, after, "the step after saving, with the file written: $written")
        }
    }
}
