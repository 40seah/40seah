package app.fortyseah.design

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.SaveFileButton
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.ok
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsOf
import kotlin.test.Test
import kotlin.test.assertEquals

/** Save tapped, with a platform that writes the file or one that does not, such as when the person cancels. */
class SaveFileButtonTest : ScreenshotTests() {
    @Test
    fun onlyASavedFileRunsTheStepAfterSaving() {
        val label = string(Res.string.ok)
        listOf(true, false).forEach { written ->
            var after = 0
            val button =
                @Composable {
                    SaveFileButton(label, { "synthetic" to ByteArray(0) }, { _, _, done -> done(written) }) { after++ }
                }
            val middle = middleOf(content = button) { textsOf(it) == listOf(label) }
            themed("save-file-$written", tap = middle, content = button)
            assertEquals(if (written) 1 else 0, after, "the step after saving, with the file written: $written")
        }
    }
}
